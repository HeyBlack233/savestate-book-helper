package heyblack.savestatebookhelper.book;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Generates deterministic book pages from a seed, character pool, page count, and page length.
 */
public final class BookContentGenerator {
    private BookContentGenerator() {
    }

    /**
     * Generates {@code pageCount} pages, each containing {@code charsPerPage} characters
     * drawn sequentially from {@link DeterministicRng} initialized with {@code seed}.
     */
    public static List<String> generatePages(String seed, char[] pool, int pageCount, int charsPerPage) {
        if (seed == null || seed.isEmpty()) {
            throw new IllegalArgumentException("Seed must not be empty");
        }
        if (pool == null || pool.length == 0) {
            throw new IllegalArgumentException("Character pool must not be empty");
        }
        if (pageCount <= 0) {
            throw new IllegalArgumentException("Page count must be positive: " + pageCount);
        }
        if (charsPerPage <= 0) {
            throw new IllegalArgumentException("Chars per page must be positive: " + charsPerPage);
        }

        DeterministicRng rng = new DeterministicRng(seed);
        List<String> pages = new ArrayList<String>(pageCount);
        char[] buffer = new char[charsPerPage];
        for (int page = 0; page < pageCount; page++) {
            for (int i = 0; i < charsPerPage; i++) {
                buffer[i] = pool[rng.nextInt(pool.length)];
            }
            pages.add(new String(buffer));
        }
        return Collections.unmodifiableList(pages);
    }
}
