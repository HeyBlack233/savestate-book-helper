package heyblack.savestatebookhelper.config;

import heyblack.savestatebookhelper.book.BookProtocolValidator;
import heyblack.savestatebookhelper.book.CharsetPreset;

/**
 * Persistent client configuration for Savestate Book Helper.
 */
public final class ModConfig {
    public CharsetPreset charsetPreset = CharsetPreset.HIGH_DENSITY_3BYTE;
    public String customCharset = "";
    public int pageCount = 100;
    public int charsPerPage = 1024;
    public int pollIntervalTicks = 20;
    public boolean autoSign = true;
    public boolean dropAfterWrite = false;
    public boolean pauseWhenScreenOpen = true;

    public ModConfig() {
    }

    public ModConfig(ModConfig other) {
        this.charsetPreset = other.charsetPreset;
        this.customCharset = other.customCharset;
        this.pageCount = other.pageCount;
        this.charsPerPage = other.charsPerPage;
        this.pollIntervalTicks = other.pollIntervalTicks;
        this.autoSign = other.autoSign;
        this.dropAfterWrite = other.dropAfterWrite;
        this.pauseWhenScreenOpen = other.pauseWhenScreenOpen;
    }

    public void sanitize() {
        if (this.charsetPreset == null) {
            this.charsetPreset = CharsetPreset.HIGH_DENSITY_3BYTE;
        }
        if (this.customCharset == null) {
            this.customCharset = "";
        }
        if (this.pageCount < BookProtocolValidator.MIN_PAGES) {
            this.pageCount = BookProtocolValidator.MIN_PAGES;
        } else if (this.pageCount > BookProtocolValidator.MAX_PAGES) {
            this.pageCount = BookProtocolValidator.MAX_PAGES;
        }
        if (this.charsPerPage < 1) {
            this.charsPerPage = 1;
        } else if (this.charsPerPage > BookProtocolValidator.MAX_CHARS_PER_PAGE) {
            this.charsPerPage = BookProtocolValidator.MAX_CHARS_PER_PAGE;
        }
        if (this.pollIntervalTicks < 1) {
            this.pollIntervalTicks = 1;
        }
    }
}
