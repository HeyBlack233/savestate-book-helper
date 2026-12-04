package heyblack.savestatebookhelper;

import heyblack.savestatebookhelper.book.BookProtocolValidator;
import heyblack.savestatebookhelper.book.CharsetPreset;
import heyblack.savestatebookhelper.config.ModConfig;
import heyblack.savestatebookhelper.task.BookSlotFinder;
import heyblack.savestatebookhelper.task.BookTaskManager;
import heyblack.savestatebookhelper.ui.ChatFeedback;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BookTaskManagerTest {
    private static final class RecordedMessage {
        final String key;
        final Object[] args;

        RecordedMessage(String key, Object[] args) {
            this.key = key;
            this.args = args;
        }
    }

    private static final class RecordingFeedback implements ChatFeedback.Sink {
        final List<String> keys = new ArrayList<String>();
        final List<String> errors = new ArrayList<String>();
        final List<RecordedMessage> messages = new ArrayList<RecordedMessage>();

        @Override
        public void sendInfo(String translationKey, Object... args) {
            this.keys.add(translationKey);
            this.messages.add(new RecordedMessage(translationKey, args));
        }

        @Override
        public void sendSuccess(String translationKey, Object... args) {
            this.keys.add(translationKey);
            this.messages.add(new RecordedMessage(translationKey, args));
        }

        @Override
        public void sendError(String translationKey, Object... args) {
            this.keys.add(translationKey);
            this.errors.add(translationKey);
            this.messages.add(new RecordedMessage(translationKey, args));
        }
    }

    private static ModConfig testConfig() {
        ModConfig config = new ModConfig();
        config.charsetPreset = CharsetPreset.ASCII;
        config.pageCount = 2;
        config.charsPerPage = 10;
        config.pollIntervalTicks = 2;
        config.autoSign = true;
        config.dropAfterWrite = false;
        config.pauseWhenScreenOpen = true;
        return config;
    }

    @Test
    void singleRunWritesAndRejectsWhenBatchActive() {
        ModConfig config = testConfig();
        RecordingFeedback feedback = new RecordingFeedback();
        AtomicInteger slot = new AtomicInteger(0);
        List<Integer> writtenSlots = new ArrayList<Integer>();

        BookTaskManager manager = new BookTaskManager(
                () -> config,
                () -> feedback,
                slot::get,
                (s, pages, sign, title) -> writtenSlots.add(s)
        );

        manager.runSingle("seed-1");
        assertEquals(1, writtenSlots.size());
        assertTrue(feedback.keys.contains("message.savestate-book-helper.single_success_signed"));

        manager.startBatch("seed-2", 2);
        assertTrue(manager.hasActiveTask());

        // Both single and batch must be rejected while a batch is active
        manager.runSingle("seed-3");
        manager.startBatch("seed-4", 1);
        assertEquals(2, feedback.errors.size());
        assertEquals("message.savestate-book-helper.error.task_already_running", feedback.errors.get(0));
        assertEquals("message.savestate-book-helper.error.task_already_running", feedback.errors.get(1));
    }

    @Test
    void batchSkipsSilentlyOnEmptyHandAndGuiThenCompletes() {
        ModConfig config = testConfig();
        RecordingFeedback feedback = new RecordingFeedback();
        AtomicInteger slot = new AtomicInteger(BookSlotFinder.NO_SLOT);
        List<List<String>> writtenBooks = new ArrayList<List<String>>();
        AtomicBoolean screenOpen = new AtomicBoolean(false);

        BookTaskManager manager = new BookTaskManager(
                () -> config,
                () -> feedback,
                slot::get,
                (s, pages, sign, title) -> writtenBooks.add(pages)
        );

        manager.startBatch("batch-seed", 2);
        int messagesAfterStart = feedback.keys.size();

        // Tick 1: initial poll triggers with no blank book -> silent skip
        manager.onClientTick(true, screenOpen.get());
        assertEquals(0, writtenBooks.size());
        assertEquals(messagesAfterStart, feedback.keys.size());

        // Tick 2: waiting for interval (2 ticks)
        slot.set(1);
        screenOpen.set(true);
        manager.onClientTick(true, screenOpen.get());
        assertEquals(0, writtenBooks.size());

        // Tick 3: poll triggers while screen is open -> skipped silently
        manager.onClientTick(true, screenOpen.get());
        assertEquals(0, writtenBooks.size());
        assertEquals(messagesAfterStart, feedback.keys.size());

        // Tick 4: waiting; Tick 5: screen closed -> writes 1st book
        screenOpen.set(false);
        manager.onClientTick(true, screenOpen.get());
        manager.onClientTick(true, screenOpen.get());
        assertEquals(1, writtenBooks.size());

        // Mutate config mid-batch: 2nd book must still match 1st book's snapshot
        config.charsetPreset = CharsetPreset.HIGH_DENSITY_3BYTE;
        config.pageCount = 5;

        manager.onClientTick(true, screenOpen.get());
        manager.onClientTick(true, screenOpen.get());
        assertEquals(2, writtenBooks.size());
        assertEquals(writtenBooks.get(0), writtenBooks.get(1));
        assertFalse(manager.hasActiveTask());
        assertTrue(feedback.keys.contains("message.savestate-book-helper.batch_completed"));
    }

    @Test
    void cancelAndDisconnectClearTask() {
        ModConfig config = testConfig();
        RecordingFeedback feedback = new RecordingFeedback();
        BookTaskManager manager = new BookTaskManager(
                () -> config,
                () -> feedback,
                () -> 0,
                (s, pages, sign, title) -> { }
        );

        manager.cancel();
        assertTrue(feedback.keys.contains("message.savestate-book-helper.cancel_none"));

        manager.startBatch("s1", 3);
        manager.onClientTick(true, false);
        manager.cancel();
        assertFalse(manager.hasActiveTask());
        assertTrue(feedback.keys.contains("message.savestate-book-helper.batch_cancelled"));

        manager.startBatch("s2", 3);
        assertTrue(manager.hasActiveTask());
        int countBeforeDisconnect = feedback.keys.size();
        manager.onDisconnect();
        assertFalse(manager.hasActiveTask());
        assertEquals(countBeforeDisconnect, feedback.keys.size());
    }

    @Test
    void dropsWrittenBookImmediatelyOnlyWhenDropAfterWriteEnabled() {
        ModConfig config = testConfig();
        RecordingFeedback feedback = new RecordingFeedback();
        AtomicInteger slot = new AtomicInteger(3);
        List<String> events = new ArrayList<String>();

        BookTaskManager manager = new BookTaskManager(
                () -> config,
                () -> feedback,
                slot::get,
                (s, pages, sign, title) -> events.add("write:" + s),
                s -> events.add("drop:" + s)
        );

        // Disabled by default: single and batch writes must not drop.
        assertFalse(config.dropAfterWrite);
        manager.runSingle("seed-no-drop");
        assertEquals(1, events.size());
        assertEquals("write:3", events.get(0));

        // Enabled: single run drops immediately after writing.
        config.dropAfterWrite = true;
        slot.set(BookSlotFinder.OFFHAND_SLOT);
        manager.runSingle("seed-drop");
        assertEquals(3, events.size());
        assertEquals("write:40", events.get(1));
        assertEquals("drop:40", events.get(2));

        // Enabled: batch mode drops each book immediately after writing.
        events.clear();
        slot.set(5);
        manager.startBatch("batch-drop", 2);
        manager.onClientTick(true, false);
        assertEquals(2, events.size());
        assertEquals("write:5", events.get(0));
        assertEquals("drop:5", events.get(1));

        slot.set(0);
        manager.onClientTick(true, false);
        manager.onClientTick(true, false);
        assertEquals(4, events.size());
        assertEquals("write:0", events.get(2));
        assertEquals("drop:0", events.get(3));
        assertFalse(manager.hasActiveTask());
    }

    @Test
    void includesEstimatedSizeOnSingleWriteAndFirstBatchWriteOnly() {
        ModConfig config = testConfig();
        RecordingFeedback feedback = new RecordingFeedback();
        List<List<String>> writtenPages = new ArrayList<List<String>>();

        BookTaskManager manager = new BookTaskManager(
                () -> config,
                () -> feedback,
                () -> 0,
                (s, pages, sign, title) -> writtenPages.add(pages)
        );

        // Single signed write includes estimated size
        manager.runSingle("seed-signed");
        String expectedSignedSize = BookProtocolValidator.formatSize(
                BookProtocolValidator.estimateBookSizeBytes("seed-signed", writtenPages.get(0), true)
        );
        RecordedMessage singleSignedMsg = feedback.messages.get(feedback.messages.size() - 1);
        assertEquals("message.savestate-book-helper.single_success_signed", singleSignedMsg.key);
        assertEquals(2, singleSignedMsg.args.length);
        assertEquals("seed-signed", singleSignedMsg.args[0]);
        assertEquals(expectedSignedSize, singleSignedMsg.args[1]);

        // Single unsigned write includes estimated size
        config.autoSign = false;
        manager.runSingle("seed-unsigned");
        String expectedUnsignedSize = BookProtocolValidator.formatSize(
                BookProtocolValidator.estimateBookSizeBytes("seed-unsigned", writtenPages.get(1), false)
        );
        RecordedMessage singleUnsignedMsg = feedback.messages.get(feedback.messages.size() - 1);
        assertEquals("message.savestate-book-helper.single_success_unsigned", singleUnsignedMsg.key);
        assertEquals(2, singleUnsignedMsg.args.length);
        assertEquals("seed-unsigned", singleUnsignedMsg.args[0]);
        assertEquals(expectedUnsignedSize, singleUnsignedMsg.args[1]);

        // Batch task: 1st write uses batch_progress_first with estimated size, 2nd uses batch_progress without size
        feedback.messages.clear();
        writtenPages.clear();
        config.autoSign = true;
        manager.startBatch("batch-size", 2);

        // 1st book written on initial poll tick
        manager.onClientTick(true, false);
        String expectedBatchSize = BookProtocolValidator.formatSize(
                BookProtocolValidator.estimateBookSizeBytes("batch-size", writtenPages.get(0), true)
        );
        RecordedMessage firstProgressMsg = feedback.messages.get(feedback.messages.size() - 1);
        assertEquals("message.savestate-book-helper.batch_progress_first", firstProgressMsg.key);
        assertEquals(4, firstProgressMsg.args.length);
        assertEquals(1, firstProgressMsg.args[0]);
        assertEquals(2, firstProgressMsg.args[1]);
        assertEquals("batch-size", firstProgressMsg.args[2]);
        assertEquals(expectedBatchSize, firstProgressMsg.args[3]);

        // 2nd book written after poll interval
        manager.onClientTick(true, false);
        manager.onClientTick(true, false);
        RecordedMessage secondProgressMsg = feedback.messages.get(feedback.messages.size() - 2);
        assertEquals("message.savestate-book-helper.batch_progress", secondProgressMsg.key);
        assertEquals(3, secondProgressMsg.args.length);
        assertEquals(2, secondProgressMsg.args[0]);
        assertEquals(2, secondProgressMsg.args[1]);
        assertEquals("batch-size", secondProgressMsg.args[2]);
    }
}
