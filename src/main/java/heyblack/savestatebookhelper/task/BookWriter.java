package heyblack.savestatebookhelper.task;

import java.util.List;

/**
 * Abstraction for writing generated pages (and optionally signing) into a specific inventory slot.
 */
public interface BookWriter {
    void writeBook(int slot, List<String> pages, boolean sign, String title);
}
