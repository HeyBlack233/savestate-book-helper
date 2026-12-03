package heyblack.savestatebookhelper.task;

import heyblack.savestatebookhelper.book.BookContentGenerator;
import heyblack.savestatebookhelper.book.BookProtocolValidator;
import heyblack.savestatebookhelper.book.CharsetPreset;
import heyblack.savestatebookhelper.book.ValidationResult;
import heyblack.savestatebookhelper.compat.McCompat;
import heyblack.savestatebookhelper.config.ConfigManager;
import heyblack.savestatebookhelper.config.ModConfig;
import heyblack.savestatebookhelper.ui.ChatFeedback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;

import java.util.List;
import java.util.function.IntConsumer;
import java.util.function.IntSupplier;
import java.util.function.Supplier;

/**
 * Coordinates single-book writes and the singleton batch polling task lifecycle.
 */
public final class BookTaskManager {
    private static final BookTaskManager INSTANCE = new BookTaskManager(
            () -> ConfigManager.getInstance().getConfig(),
            () -> ChatFeedback.clientSink(MinecraftClient.getInstance()),
            () -> BookSlotFinder.findBlankBookSlot(MinecraftClient.getInstance().player),
            (slot, pages, sign, title) -> {
                MinecraftClient client = MinecraftClient.getInstance();
                if (client.player != null) {
                    ItemStack stack = McCompat.getInventoryStack(client.player, slot);
                    McCompat.sendBookUpdate(client, slot, stack, pages, sign, title);
                }
            },
            slot -> McCompat.dropBookFromSlot(MinecraftClient.getInstance(), slot)
    );

    private final Supplier<ModConfig> configSupplier;
    private final Supplier<ChatFeedback.Sink> feedbackSupplier;
    private final IntSupplier slotFinder;
    private final BookWriter bookWriter;
    private final IntConsumer bookDropper;

    private BatchBookTask activeTask;

    public BookTaskManager(
            Supplier<ModConfig> configSupplier,
            Supplier<ChatFeedback.Sink> feedbackSupplier,
            IntSupplier slotFinder,
            BookWriter bookWriter
    ) {
        this(configSupplier, feedbackSupplier, slotFinder, bookWriter, slot -> { });
    }

    public BookTaskManager(
            Supplier<ModConfig> configSupplier,
            Supplier<ChatFeedback.Sink> feedbackSupplier,
            IntSupplier slotFinder,
            BookWriter bookWriter,
            IntConsumer bookDropper
    ) {
        this.configSupplier = configSupplier;
        this.feedbackSupplier = feedbackSupplier;
        this.slotFinder = slotFinder;
        this.bookWriter = bookWriter;
        this.bookDropper = bookDropper;
    }

    public static BookTaskManager getInstance() {
        return INSTANCE;
    }

    public boolean hasActiveTask() {
        return this.activeTask != null;
    }

    public BatchBookTask getActiveTask() {
        return this.activeTask;
    }

    public void runSingle(String seed) {
        ChatFeedback.Sink feedback = this.feedbackSupplier.get();
        if (this.activeTask != null) {
            feedback.sendError("message.savestate-book-helper.error.task_already_running");
            return;
        }

        ModConfig config = this.configSupplier.get();
        List<String> pages = validateAndGenerate(seed, config, feedback);
        if (pages == null) {
            return;
        }

        int slot = this.slotFinder.getAsInt();
        if (slot == BookSlotFinder.NO_SLOT) {
            feedback.sendError("message.savestate-book-helper.error.no_blank_book");
            return;
        }

        writeAndMaybeDrop(slot, pages, config.autoSign, seed, config.dropAfterWrite);
        long estimatedSizeBytes = BookProtocolValidator.estimateBookSizeBytes(seed, pages, config.autoSign);
        String formattedSize = BookProtocolValidator.formatSize(estimatedSizeBytes);
        String successKey = config.autoSign
                ? "message.savestate-book-helper.single_success_signed"
                : "message.savestate-book-helper.single_success_unsigned";
        feedback.sendSuccess(successKey, seed, formattedSize);
    }

    public void startBatch(String seed, int count) {
        ChatFeedback.Sink feedback = this.feedbackSupplier.get();
        if (this.activeTask != null) {
            feedback.sendError("message.savestate-book-helper.error.task_already_running");
            return;
        }
        if (count < 1) {
            feedback.sendError("message.savestate-book-helper.error.invalid_count", count);
            return;
        }

        ModConfig config = this.configSupplier.get();
        List<String> pages = validateAndGenerate(seed, config, feedback);
        if (pages == null) {
            return;
        }

        long estimatedSizeBytes = BookProtocolValidator.estimateBookSizeBytes(seed, pages, config.autoSign);
        int interval = Math.max(1, config.pollIntervalTicks);
        this.activeTask = new BatchBookTask(seed, pages, config.autoSign, count, 1, estimatedSizeBytes);
        feedback.sendInfo("message.savestate-book-helper.batch_started", seed, count, interval);
    }

    public void cancel() {
        ChatFeedback.Sink feedback = this.feedbackSupplier.get();
        if (this.activeTask == null) {
            feedback.sendInfo("message.savestate-book-helper.cancel_none");
            return;
        }
        BatchBookTask cancelled = this.activeTask;
        this.activeTask = null;
        feedback.sendInfo(
                "message.savestate-book-helper.batch_cancelled",
                cancelled.getCompletedCount(),
                cancelled.getTargetCount(),
                cancelled.getSeed()
        );
    }

    public void status() {
        ChatFeedback.Sink feedback = this.feedbackSupplier.get();
        if (this.activeTask == null) {
            feedback.sendInfo("message.savestate-book-helper.status_idle");
            return;
        }
        feedback.sendInfo(
                "message.savestate-book-helper.status_running",
                this.activeTask.getSeed(),
                this.activeTask.getCompletedCount(),
                this.activeTask.getTargetCount(),
                this.activeTask.getRemainingCount()
        );
    }

    public void onClientTick(MinecraftClient client) {
        boolean ready = client != null && client.player != null && client.getNetworkHandler() != null;
        boolean hasOpenScreen = client != null && client.currentScreen != null;
        onClientTick(ready, hasOpenScreen);
    }

    public void onClientTick(boolean hasPlayerAndNetwork, boolean hasOpenScreen) {
        if (this.activeTask == null) {
            return;
        }
        if (!hasPlayerAndNetwork) {
            this.activeTask = null;
            return;
        }

        ModConfig config = this.configSupplier.get();
        if (!this.activeTask.tickPollTimer(config.pollIntervalTicks)) {
            return;
        }
        if (config.pauseWhenScreenOpen && hasOpenScreen) {
            return;
        }

        int slot = this.slotFinder.getAsInt();
        if (slot == BookSlotFinder.NO_SLOT) {
            // Silent skip while waiting for player to restock hotbar or offhand.
            return;
        }

        writeAndMaybeDrop(
                slot,
                this.activeTask.getPages(),
                this.activeTask.isAutoSign(),
                this.activeTask.getSeed(),
                config.dropAfterWrite
        );
        this.activeTask.incrementCompleted();

        ChatFeedback.Sink feedback = this.feedbackSupplier.get();
        if (this.activeTask.getCompletedCount() == 1) {
            feedback.sendInfo(
                    "message.savestate-book-helper.batch_progress_first",
                    this.activeTask.getCompletedCount(),
                    this.activeTask.getTargetCount(),
                    this.activeTask.getSeed(),
                    BookProtocolValidator.formatSize(this.activeTask.getEstimatedSizeBytes())
            );
        } else {
            feedback.sendInfo(
                    "message.savestate-book-helper.batch_progress",
                    this.activeTask.getCompletedCount(),
                    this.activeTask.getTargetCount(),
                    this.activeTask.getSeed()
            );
        }

        if (this.activeTask.isComplete()) {
            int total = this.activeTask.getTargetCount();
            String seed = this.activeTask.getSeed();
            this.activeTask = null;
            feedback.sendSuccess("message.savestate-book-helper.batch_completed", total, seed);
        }
    }

    public void onDisconnect() {
        this.activeTask = null;
    }

    private void writeAndMaybeDrop(int slot, List<String> pages, boolean sign, String title, boolean dropAfterWrite) {
        this.bookWriter.writeBook(slot, pages, sign, title);
        if (dropAfterWrite) {
            this.bookDropper.accept(slot);
        }
    }

    private List<String> validateAndGenerate(String seed, ModConfig config, ChatFeedback.Sink feedback) {
        ValidationResult seedResult = BookProtocolValidator.validateSeed(seed);
        if (!seedResult.isValid()) {
            feedback.sendError(seedResult.getErrorKey(), seedResult.getErrorArgs());
            return null;
        }

        ValidationResult configResult = BookProtocolValidator.validateConfig(config);
        if (!configResult.isValid()) {
            feedback.sendError(configResult.getErrorKey(), configResult.getErrorArgs());
            return null;
        }

        CharsetPreset preset = config.charsetPreset != null ? config.charsetPreset : CharsetPreset.HIGH_DENSITY_3BYTE;
        char[] pool = preset.resolvePool(config.customCharset);
        List<String> pages = BookContentGenerator.generatePages(seed, pool, config.pageCount, config.charsPerPage);

        ValidationResult bookResult = BookProtocolValidator.validateGeneratedBook(seed, pages, config.autoSign);
        if (!bookResult.isValid()) {
            feedback.sendError(bookResult.getErrorKey(), bookResult.getErrorArgs());
            return null;
        }

        return pages;
    }
}
