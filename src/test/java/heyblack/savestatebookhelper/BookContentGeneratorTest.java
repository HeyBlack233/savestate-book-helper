package heyblack.savestatebookhelper;

import heyblack.savestatebookhelper.book.BookContentGenerator;
import heyblack.savestatebookhelper.book.BookProtocolValidator;
import heyblack.savestatebookhelper.book.CharsetPreset;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookContentGeneratorTest {
    @Test
    void builtInPresetsContainOnlySafeCharacters() {
        for (CharsetPreset preset : CharsetPreset.values()) {
            if (preset == CharsetPreset.CUSTOM) {
                continue;
            }
            char[] pool = preset.resolvePool("");
            assertTrue(pool.length > 0, "Preset pool should not be empty: " + preset);
            for (char c : pool) {
                assertTrue(CharsetPreset.isSafeBookChar(c), "Unsafe char in " + preset + ": U+" + Integer.toHexString(c));
            }
        }
    }

    @Test
    void highDensityAndCommonCjkUseStrictlyThreeByteChars() {
        for (char c : CharsetPreset.HIGH_DENSITY_3BYTE.resolvePool("")) {
            assertEquals(3, BookProtocolValidator.modifiedUtf8Length(String.valueOf(c)));
        }
        for (char c : CharsetPreset.COMMON_CJK.resolvePool("")) {
            assertEquals(3, BookProtocolValidator.modifiedUtf8Length(String.valueOf(c)));
        }
    }

    @Test
    void customPoolFiltersUnsafeCharsAndDeduplicates() {
        char[] pool = CharsetPreset.filterCustomPool("A\u0000B\nC§A\uD800\u007FD");
        assertEquals("ABCD", new String(pool));
    }

    @Test
    void generationIsDeterministicAcrossCallsAndPresets() {
        List<String> first = BookContentGenerator.generatePages(
                "savestate-1",
                CharsetPreset.ASCII.resolvePool(""),
                3,
                16
        );
        List<String> second = BookContentGenerator.generatePages(
                "savestate-1",
                CharsetPreset.ASCII.resolvePool(""),
                3,
                16
        );
        assertEquals(first, second);
        assertEquals(3, first.size());
        assertEquals(16, first.get(0).length());

        // Golden check for cross-JVM / cross-Minecraft-version consistency
        assertEquals("``!i|Cf}f~kkp5rx", first.get(0));

        List<String> highDensity = BookContentGenerator.generatePages(
                "savestate-1",
                CharsetPreset.HIGH_DENSITY_3BYTE.resolvePool(""),
                2,
                8
        );
        assertEquals(2, highDensity.size());
        assertEquals(8, highDensity.get(0).length());
        assertEquals(highDensity, BookContentGenerator.generatePages(
                "savestate-1",
                CharsetPreset.HIGH_DENSITY_3BYTE.resolvePool(""),
                2,
                8
        ));
        assertFalse(highDensity.get(0).equals(highDensity.get(1)));
    }
}
