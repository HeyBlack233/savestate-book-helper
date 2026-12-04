package heyblack.savestatebookhelper;

import heyblack.savestatebookhelper.book.BookProtocolValidator;
import heyblack.savestatebookhelper.book.CharsetPreset;
import heyblack.savestatebookhelper.config.ModConfig;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookProtocolValidatorTest {
    @Test
    void seedValidationEnforcesSixteenCharLimitAndValidChars() {
        assertFalse(BookProtocolValidator.validateSeed(null).isValid());
        assertFalse(BookProtocolValidator.validateSeed("").isValid());
        assertFalse(BookProtocolValidator.validateSeed("   ").isValid());
        assertTrue(BookProtocolValidator.validateSeed("1234567890123456").isValid());
        assertFalse(BookProtocolValidator.validateSeed("12345678901234567").isValid());
        assertFalse(BookProtocolValidator.validateSeed("bad§seed").isValid());
        assertFalse(BookProtocolValidator.validateSeed("bad\nseed").isValid());
    }

    @Test
    void configValidationChecksPageBoundsAndCustomPool() {
        ModConfig config = new ModConfig();
        assertTrue(BookProtocolValidator.validateConfig(config).isValid());

        config.pageCount = 0;
        assertFalse(BookProtocolValidator.validateConfig(config).isValid());
        config.pageCount = 101;
        assertFalse(BookProtocolValidator.validateConfig(config).isValid());

        config.pageCount = 100;
        config.charsetPreset = CharsetPreset.CUSTOM;
        config.customCharset = "\u0000\n§";
        assertFalse(BookProtocolValidator.validateConfig(config).isValid());

        config.customCharset = "XYZ";
        assertTrue(BookProtocolValidator.validateConfig(config).isValid());
    }

    @Test
    void writeUtfBoundaryAccountsForSignedJsonEscaping() {
        // 21841 * 3 = 65523 bytes + 11 bytes {"text":""} = 65534 <= 65535
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 21841; i++) {
            sb.append('あ');
        }
        String safePage = sb.toString();
        assertEquals(65534, BookProtocolValidator.signedJsonModifiedUtf8Length(safePage));
        assertTrue(BookProtocolValidator.validateGeneratedBook("seed", Collections.singletonList(safePage), true).isValid());

        // Adding one more 3-byte char pushes signed JSON to 65537 > 65535
        String tooLongSigned = safePage + 'あ';
        assertEquals(65537, BookProtocolValidator.signedJsonModifiedUtf8Length(tooLongSigned));
        assertFalse(BookProtocolValidator.validateGeneratedBook("seed", Collections.singletonList(tooLongSigned), true).isValid());

        // Unsigned still fits raw writeUTF (65526 <= 65535)
        assertTrue(BookProtocolValidator.validateGeneratedBook("seed", Collections.singletonList(tooLongSigned), false).isValid());

        // Escaped quotes/backslashes count as 2 bytes each in JSON
        assertEquals(11 + 4, BookProtocolValidator.signedJsonModifiedUtf8Length("\"\\"));
    }

    @Test
    void packetAndNbtTrackerLimitsRejectOversizedBooks() {
        // 100 pages * 7000 3-byte chars = ~2.1 MB > 2_000_000 wire limit
        StringBuilder page = new StringBuilder();
        for (int i = 0; i < 7000; i++) {
            page.append('漢');
        }
        List<String> pages = new ArrayList<String>(100);
        for (int i = 0; i < 100; i++) {
            pages.add(page.toString());
        }
        assertFalse(BookProtocolValidator.validateGeneratedBook("seed", pages, true).isValid());
    }

    @Test
    void estimatesAndFormatsBookSize() {
        List<String> pages = new ArrayList<String>();
        pages.add("0123456789");
        pages.add("abcdefghij");

        // Unsigned: 68 + 2 * (2 + 10) = 92 B
        long unsignedBytes = BookProtocolValidator.estimateBookSizeBytes("seed-1", pages, false);
        assertEquals(92L, unsignedBytes);

        // Signed: 109 + 6 ("seed-1") + 2 * (2 + 11 + 10) = 161 B
        long signedBytes = BookProtocolValidator.estimateBookSizeBytes("seed-1", pages, true);
        assertEquals(161L, signedBytes);
        assertTrue(signedBytes > unsignedBytes);

        assertEquals("0 B", BookProtocolValidator.formatSize(-5L));
        assertEquals("161 B", BookProtocolValidator.formatSize(161L));
        assertEquals("1.00 KB", BookProtocolValidator.formatSize(1024L));
        assertEquals("1.50 KB", BookProtocolValidator.formatSize(1536L));
        assertEquals("1.00 MB", BookProtocolValidator.formatSize(1024L * 1024L));
    }
}
