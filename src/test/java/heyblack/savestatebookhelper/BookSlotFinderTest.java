package heyblack.savestatebookhelper;

import heyblack.savestatebookhelper.task.BookSlotFinder;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class BookSlotFinderTest {
    @Test
    void prioritizesMainHandThenOffhandThenHotbarAscending() {
        Set<Integer> blankSlots = new HashSet<Integer>();
        blankSlots.add(0);
        blankSlots.add(3);
        blankSlots.add(5);
        blankSlots.add(40);
        blankSlots.add(15); // Main inventory: must be ignored

        assertEquals(3, BookSlotFinder.findBlankBookSlot(3, blankSlots::contains));

        blankSlots.remove(3);
        assertEquals(40, BookSlotFinder.findBlankBookSlot(3, blankSlots::contains));

        blankSlots.remove(40);
        assertEquals(0, BookSlotFinder.findBlankBookSlot(3, blankSlots::contains));

        blankSlots.remove(0);
        assertEquals(5, BookSlotFinder.findBlankBookSlot(3, blankSlots::contains));

        blankSlots.remove(5);
        // Only slot 15 remains (main inventory) -> must return NO_SLOT
        assertEquals(BookSlotFinder.NO_SLOT, BookSlotFinder.findBlankBookSlot(3, blankSlots::contains));
    }
}
