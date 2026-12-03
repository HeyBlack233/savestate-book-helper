package heyblack.savestatebookhelper.book;

import heyblack.savestatebookhelper.config.ModConfig;

import java.util.List;
import java.util.Locale;

/**
 * Validates seeds, generation settings, and generated book payloads against
 * Minecraft 1.16.5 vanilla server protocol and NBT storage limits.
 */
public final class BookProtocolValidator {
    public static final int MAX_TITLE_LENGTH = 16;
    public static final int MIN_PAGES = 1;
    public static final int MAX_PAGES = 100;
    public static final int MAX_CHARS_PER_PAGE = 32767;
    public static final int MAX_MODIFIED_UTF8_BYTES = 65535;
    public static final int SIGNED_PAGE_JSON_OVERHEAD_BYTES = 11; // {"text":""}
    public static final int MAX_PACKET_WIRE_BYTES = 2_000_000;
    public static final long MAX_NBT_TRACKER_BYTES = 2_097_152L;

    // Approximate fixed NBT overhead for an ItemStack (Slot, id, Count, tag, pages list header, TAG_End).
    private static final long UNSIGNED_BOOK_NBT_OVERHEAD_BYTES = 68L;
    // Signed books also include title, author, and resolved tags in addition to the base item NBT.
    private static final long SIGNED_BOOK_NBT_OVERHEAD_BYTES = 109L;

    private BookProtocolValidator() {
    }

    /**
     * Computes the exact byte length written by {@link java.io.DataOutput#writeUTF(String)}.
     */
    public static int modifiedUtf8Length(String s) {
        int utfLen = 0;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c >= 0x0001 && c <= 0x007F) {
                utfLen += 1;
            } else if (c > 0x07FF) {
                utfLen += 3;
            } else {
                utfLen += 2;
            }
        }
        return utfLen;
    }

    /**
     * Computes the exact modified UTF-8 byte length of a page after Minecraft 1.16.5
     * wraps it as {@code Text.Serializer.toJson(new LiteralText(rawPage))}.
     */
    public static int signedJsonModifiedUtf8Length(String rawPage) {
        int len = SIGNED_PAGE_JSON_OVERHEAD_BYTES;
        for (int i = 0; i < rawPage.length(); i++) {
            char c = rawPage.charAt(i);
            if (c == '"' || c == '\\' || c == '\b' || c == '\f' || c == '\n' || c == '\r' || c == '\t') {
                len += 2;
            } else if (c < 0x0020) {
                len += 6; // 6-char hex escape (\\u00XX)
            } else if (c >= 0x0001 && c <= 0x007F) {
                len += 1;
            } else if (c > 0x07FF) {
                len += 3;
            } else {
                len += 2;
            }
        }
        return len;
    }

    /**
     * Estimates the uncompressed serialized NBT size (in bytes) of a generated book
     * under Minecraft 1.16.5 NBT encoding.
     */
    public static long estimateBookSizeBytes(String seed, List<String> pages, boolean autoSign) {
        long estimatedBytes = autoSign
                ? SIGNED_BOOK_NBT_OVERHEAD_BYTES + (seed != null ? modifiedUtf8Length(seed) : 0L)
                : UNSIGNED_BOOK_NBT_OVERHEAD_BYTES;
        if (pages != null) {
            for (int i = 0; i < pages.size(); i++) {
                String page = pages.get(i);
                int pageUtfBytes = autoSign
                        ? signedJsonModifiedUtf8Length(page)
                        : modifiedUtf8Length(page);
                estimatedBytes += 2L + pageUtfBytes;
            }
        }
        return estimatedBytes;
    }

    /**
     * Formats a byte count into a human-readable B / KB / MB string.
     */
    public static String formatSize(long bytes) {
        long safeBytes = Math.max(0L, bytes);
        if (safeBytes < 1024L) {
            return safeBytes + " B";
        }
        if (safeBytes < 1024L * 1024L) {
            return String.format(Locale.ROOT, "%.2f KB", safeBytes / 1024.0);
        }
        return String.format(Locale.ROOT, "%.2f MB", safeBytes / (1024.0 * 1024.0));
    }

    /**
     * Validates a book seed (which also serves as the signed book title).
     * Rejects seeds exceeding 16 characters without silent truncation.
     */
    public static ValidationResult validateSeed(String seed) {
        if (seed == null || seed.trim().isEmpty()) {
            return ValidationResult.error("message.savestate-book-helper.error.seed_empty");
        }
        if (seed.length() > MAX_TITLE_LENGTH) {
            return ValidationResult.error(
                    "message.savestate-book-helper.error.seed_too_long",
                    seed.length(),
                    MAX_TITLE_LENGTH
            );
        }
        for (int i = 0; i < seed.length(); i++) {
            if (!CharsetPreset.isSafeBookChar(seed.charAt(i))) {
                return ValidationResult.error("message.savestate-book-helper.error.seed_invalid_char");
            }
        }
        return ValidationResult.ok();
    }

    /**
     * Validates configuration bounds and ensures the resolved character pool is non-empty.
     */
    public static ValidationResult validateConfig(ModConfig config) {
        if (config == null) {
            return ValidationResult.error("message.savestate-book-helper.error.config_null");
        }
        if (config.pageCount < MIN_PAGES || config.pageCount > MAX_PAGES) {
            return ValidationResult.error(
                    "message.savestate-book-helper.error.invalid_page_count",
                    config.pageCount,
                    MIN_PAGES,
                    MAX_PAGES
            );
        }
        if (config.charsPerPage < 1 || config.charsPerPage > MAX_CHARS_PER_PAGE) {
            return ValidationResult.error(
                    "message.savestate-book-helper.error.invalid_chars_per_page",
                    config.charsPerPage,
                    MAX_CHARS_PER_PAGE
            );
        }
        CharsetPreset preset = config.charsetPreset != null ? config.charsetPreset : CharsetPreset.HIGH_DENSITY_3BYTE;
        char[] pool = preset.resolvePool(config.customCharset);
        if (pool.length == 0) {
            return ValidationResult.error("message.savestate-book-helper.error.empty_custom_charset");
        }
        return ValidationResult.ok();
    }

    /**
     * Validates generated pages against 1.16.5 {@code writeUTF}, packet wire size,
     * and {@code NbtTagSizeTracker} limits.
     */
    public static ValidationResult validateGeneratedBook(String seed, List<String> pages, boolean autoSign) {
        long estimatedWireBytes = 64L + modifiedUtf8Length(seed);
        // Root NbtCompound + "pages" NbtList header + per-element list overhead
        long estimatedTrackerBytes = 128L + 37L + (4L * pages.size());
        if (autoSign) {
            // "title" and "author" NbtString entries
            estimatedTrackerBytes += 128L + (2L * seed.length()) + 64L;
        }

        for (int i = 0; i < pages.size(); i++) {
            String page = pages.get(i);
            int rawUtfBytes = modifiedUtf8Length(page);
            if (rawUtfBytes > MAX_MODIFIED_UTF8_BYTES) {
                return ValidationResult.error(
                        "message.savestate-book-helper.error.page_utf_limit",
                        i + 1,
                        rawUtfBytes,
                        MAX_MODIFIED_UTF8_BYTES
                );
            }
            if (autoSign) {
                int signedUtfBytes = signedJsonModifiedUtf8Length(page);
                if (signedUtfBytes > MAX_MODIFIED_UTF8_BYTES) {
                    return ValidationResult.error(
                            "message.savestate-book-helper.error.page_utf_limit",
                            i + 1,
                            signedUtfBytes,
                            MAX_MODIFIED_UTF8_BYTES
                    );
                }
            }
            estimatedWireBytes += 2L + rawUtfBytes;
            estimatedTrackerBytes += 36L + (2L * page.length());
        }

        if (estimatedWireBytes > MAX_PACKET_WIRE_BYTES) {
            return ValidationResult.error(
                    "message.savestate-book-helper.error.packet_too_large",
                    estimatedWireBytes,
                    MAX_PACKET_WIRE_BYTES
            );
        }
        if (estimatedTrackerBytes > MAX_NBT_TRACKER_BYTES) {
            return ValidationResult.error(
                    "message.savestate-book-helper.error.nbt_too_large",
                    estimatedTrackerBytes,
                    MAX_NBT_TRACKER_BYTES
            );
        }
        return ValidationResult.ok();
    }
}
