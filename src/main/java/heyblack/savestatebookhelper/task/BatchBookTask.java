package heyblack.savestatebookhelper.task;

import heyblack.savestatebookhelper.book.BookProtocolValidator;

import java.util.List;

/**
 * Holds the immutable generation snapshot and mutable progress for an active batch job.
 */
public final class BatchBookTask {
    private final String seed;
    private final List<String> pages;
    private final boolean autoSign;
    private final int targetCount;
    private final long estimatedSizeBytes;
    private int completedCount;
    private int ticksUntilNextPoll;

    public BatchBookTask(String seed, List<String> pages, boolean autoSign, int targetCount, int initialDelayTicks) {
        this(
                seed,
                pages,
                autoSign,
                targetCount,
                initialDelayTicks,
                BookProtocolValidator.estimateBookSizeBytes(seed, pages, autoSign)
        );
    }

    public BatchBookTask(
            String seed,
            List<String> pages,
            boolean autoSign,
            int targetCount,
            int initialDelayTicks,
            long estimatedSizeBytes
    ) {
        this.seed = seed;
        this.pages = pages;
        this.autoSign = autoSign;
        this.targetCount = targetCount;
        this.estimatedSizeBytes = estimatedSizeBytes;
        this.completedCount = 0;
        this.ticksUntilNextPoll = Math.max(1, initialDelayTicks);
    }

    public String getSeed() {
        return this.seed;
    }

    public List<String> getPages() {
        return this.pages;
    }

    public boolean isAutoSign() {
        return this.autoSign;
    }

    public int getTargetCount() {
        return this.targetCount;
    }

    public long getEstimatedSizeBytes() {
        return this.estimatedSizeBytes;
    }

    public int getCompletedCount() {
        return this.completedCount;
    }

    public int getRemainingCount() {
        return Math.max(0, this.targetCount - this.completedCount);
    }

    public boolean isComplete() {
        return this.completedCount >= this.targetCount;
    }

    public void incrementCompleted() {
        this.completedCount++;
    }

    public boolean tickPollTimer(int resetIntervalTicks) {
        this.ticksUntilNextPoll--;
        if (this.ticksUntilNextPoll <= 0) {
            this.ticksUntilNextPoll = Math.max(1, resetIntervalTicks);
            return true;
        }
        return false;
    }
}
