package heyblack.savestatebookhelper.config;

import heyblack.savestatebookhelper.book.BookProtocolValidator;
import heyblack.savestatebookhelper.book.CharsetPreset;
import heyblack.savestatebookhelper.compat.McCompat;
import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screen.Screen;

/**
 * Cloth Config GUI definition exposed via Mod Menu.
 */
public final class ConfigScreen {
    private ConfigScreen() {
    }

    public static Screen create(Screen parent) {
        ConfigManager manager = ConfigManager.getInstance();
        ModConfig config = manager.getConfig();
        ModConfig defaults = new ModConfig();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(McCompat.translatable("config.savestate-book-helper.title"))
                .setSavingRunnable(manager::save);

        ConfigEntryBuilder entryBuilder = builder.entryBuilder();

        ConfigCategory generation = builder.getOrCreateCategory(
                McCompat.translatable("config.savestate-book-helper.category.generation")
        );

        generation.addEntry(entryBuilder.startEnumSelector(
                        McCompat.translatable("config.savestate-book-helper.option.charset_preset"),
                        CharsetPreset.class,
                        config.charsetPreset
                )
                .setDefaultValue(defaults.charsetPreset)
                .setEnumNameProvider(value -> McCompat.translatable(((CharsetPreset) value).getTranslationKey()))
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.charset_preset"))
                .setSaveConsumer(value -> config.charsetPreset = value)
                .build());

        generation.addEntry(entryBuilder.startStrField(
                        McCompat.translatable("config.savestate-book-helper.option.custom_charset"),
                        config.customCharset
                )
                .setDefaultValue(defaults.customCharset)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.custom_charset"))
                .setSaveConsumer(value -> config.customCharset = value)
                .build());

        generation.addEntry(entryBuilder.startIntField(
                        McCompat.translatable("config.savestate-book-helper.option.page_count"),
                        config.pageCount
                )
                .setDefaultValue(defaults.pageCount)
                .setMin(BookProtocolValidator.MIN_PAGES)
                .setMax(BookProtocolValidator.MAX_PAGES)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.page_count"))
                .setSaveConsumer(value -> config.pageCount = value)
                .build());

        generation.addEntry(entryBuilder.startIntField(
                        McCompat.translatable("config.savestate-book-helper.option.chars_per_page"),
                        config.charsPerPage
                )
                .setDefaultValue(defaults.charsPerPage)
                .setMin(1)
                .setMax(BookProtocolValidator.MAX_CHARS_PER_PAGE)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.chars_per_page"))
                .setSaveConsumer(value -> config.charsPerPage = value)
                .build());

        ConfigCategory polling = builder.getOrCreateCategory(
                McCompat.translatable("config.savestate-book-helper.category.polling")
        );

        polling.addEntry(entryBuilder.startIntField(
                        McCompat.translatable("config.savestate-book-helper.option.poll_interval_ticks"),
                        config.pollIntervalTicks
                )
                .setDefaultValue(defaults.pollIntervalTicks)
                .setMin(1)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.poll_interval_ticks"))
                .setSaveConsumer(value -> config.pollIntervalTicks = value)
                .build());

        polling.addEntry(entryBuilder.startBooleanToggle(
                        McCompat.translatable("config.savestate-book-helper.option.auto_sign"),
                        config.autoSign
                )
                .setDefaultValue(defaults.autoSign)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.auto_sign"))
                .setSaveConsumer(value -> config.autoSign = value)
                .build());

        polling.addEntry(entryBuilder.startBooleanToggle(
                        McCompat.translatable("config.savestate-book-helper.option.drop_after_write"),
                        config.dropAfterWrite
                )
                .setDefaultValue(defaults.dropAfterWrite)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.drop_after_write"))
                .setSaveConsumer(value -> config.dropAfterWrite = value)
                .build());

        polling.addEntry(entryBuilder.startBooleanToggle(
                        McCompat.translatable("config.savestate-book-helper.option.pause_when_screen_open"),
                        config.pauseWhenScreenOpen
                )
                .setDefaultValue(defaults.pauseWhenScreenOpen)
                .setTooltip(McCompat.translatable("config.savestate-book-helper.tooltip.pause_when_screen_open"))
                .setSaveConsumer(value -> config.pauseWhenScreenOpen = value)
                .build());

        return builder.build();
    }
}
