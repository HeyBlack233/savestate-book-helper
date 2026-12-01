package heyblack.savestatebookhelper.book;

import java.util.LinkedHashSet;
import java.util.Set;

/**
 * Character pool presets for deterministic book content generation.
 * Built-in pools use fixed, JVM-independent BMP ranges so output is identical
 * across Java 8, 17, 21, and 25.
 */
public enum CharsetPreset {
    HIGH_DENSITY_3BYTE("option.savestate-book-helper.charset_preset.high_density_3byte"),
    COMMON_CJK("option.savestate-book-helper.charset_preset.common_cjk"),
    FULL_BMP_SAFE("option.savestate-book-helper.charset_preset.full_bmp_safe"),
    ASCII("option.savestate-book-helper.charset_preset.ascii"),
    CUSTOM("option.savestate-book-helper.charset_preset.custom");

    private static final char[] HIGH_DENSITY_3BYTE_POOL = buildRanges(new int[][]{
            {0x3041, 0x3096}, // Hiragana
            {0x30A1, 0x30FA}, // Katakana
            {0x4E00, 0x9FCC}, // CJK Unified Ideographs
            {0xAC00, 0xD7A3}  // Hangul Syllables
    });

    private static final char[] COMMON_CJK_POOL = buildRanges(new int[][]{
            {0x4E00, 0x9FA5}
    });

    private static final char[] FULL_BMP_SAFE_POOL = buildRanges(new int[][]{
            {0x0020, 0x007E}, // Printable ASCII
            {0x00A0, 0x00FF}, // Latin-1 Supplement (excluding C1 & soft hyphen via filter)
            {0x0100, 0x024F}, // Latin Extended-A/B
            {0x0391, 0x03A1}, // Greek Uppercase part 1
            {0x03A3, 0x03CE}, // Greek Uppercase part 2 & Lowercase
            {0x0400, 0x045F}, // Cyrillic
            {0x2010, 0x2027}, // General Punctuation
            {0x2030, 0x205E}, // General Punctuation cont.
            {0x2190, 0x21FF}, // Arrows
            {0x2200, 0x22FF}, // Mathematical Operators
            {0x2500, 0x257F}, // Box Drawing
            {0x25A0, 0x25FF}, // Geometric Shapes
            {0x3041, 0x3096}, // Hiragana
            {0x30A1, 0x30FA}, // Katakana
            {0x4E00, 0x9FCC}, // CJK Unified Ideographs
            {0xAC00, 0xD7A3}, // Hangul Syllables
            {0xFF01, 0xFF5E}  // Fullwidth ASCII variants
    });

    private static final char[] ASCII_POOL = buildRanges(new int[][]{
            {0x0020, 0x007E}
    });

    private final String translationKey;

    CharsetPreset(String translationKey) {
        this.translationKey = translationKey;
    }

    public String getTranslationKey() {
        return this.translationKey;
    }

    /**
     * Checks whether a BMP character is safe for Minecraft 1.16.5 book pages and titles.
     * Matches vanilla {@code SharedConstants.isValidChar} and additionally excludes C1 controls,
     * surrogates, private-use characters, non-characters, and invisible/bidi format characters.
     */
    public static boolean isSafeBookChar(char c) {
        if (c < 0x0020 || c == 0x007F || c == '\u00A7') {
            return false;
        }
        if (c >= 0x0080 && c <= 0x009F) {
            return false;
        }
        if (c == 0x00AD) {
            return false;
        }
        if (c >= 0x200B && c <= 0x200F) {
            return false;
        }
        if (c == 0x2028 || c == 0x2029) {
            return false;
        }
        if (c >= 0x202A && c <= 0x202E) {
            return false;
        }
        if (c >= 0x2060 && c <= 0x206F) {
            return false;
        }
        if (c >= 0xD800 && c <= 0xDFFF) {
            return false;
        }
        if (c >= 0xE000 && c <= 0xF8FF) {
            return false;
        }
        if (c >= 0xFDD0 && c <= 0xFDEF) {
            return false;
        }
        return c != 0xFEFF && c != 0xFFFE && c != 0xFFFF;
    }

    /**
     * Resolves the character pool for this preset. For {@link #CUSTOM}, filters out unsafe
     * characters and deduplicates while preserving order.
     */
    public char[] resolvePool(String customCharset) {
        switch (this) {
            case HIGH_DENSITY_3BYTE:
                return HIGH_DENSITY_3BYTE_POOL;
            case COMMON_CJK:
                return COMMON_CJK_POOL;
            case FULL_BMP_SAFE:
                return FULL_BMP_SAFE_POOL;
            case ASCII:
                return ASCII_POOL;
            case CUSTOM:
                return filterCustomPool(customCharset);
            default:
                throw new IllegalStateException("Unhandled preset: " + this);
        }
    }

    public static char[] filterCustomPool(String customCharset) {
        if (customCharset == null || customCharset.isEmpty()) {
            return new char[0];
        }
        Set<Character> seen = new LinkedHashSet<Character>();
        for (int i = 0; i < customCharset.length(); i++) {
            char c = customCharset.charAt(i);
            if (isSafeBookChar(c)) {
                seen.add(c);
            }
        }
        char[] result = new char[seen.size()];
        int idx = 0;
        for (Character c : seen) {
            result[idx++] = c;
        }
        return result;
    }

    private static char[] buildRanges(int[][] ranges) {
        int count = 0;
        for (int[] range : ranges) {
            for (int cp = range[0]; cp <= range[1]; cp++) {
                if (isSafeBookChar((char) cp)) {
                    count++;
                }
            }
        }
        char[] pool = new char[count];
        int idx = 0;
        for (int[] range : ranges) {
            for (int cp = range[0]; cp <= range[1]; cp++) {
                char c = (char) cp;
                if (isSafeBookChar(c)) {
                    pool[idx++] = c;
                }
            }
        }
        return pool;
    }
}
