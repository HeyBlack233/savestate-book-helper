package heyblack.savestatebookhelper.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import net.fabricmc.loader.api.FabricLoader;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Loads and persists {@link ModConfig} as JSON in the Fabric config directory.
 */
public final class ConfigManager {
    private static final Logger LOGGER = LogManager.getLogger("savestate-book-helper");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final String CONFIG_FILE_NAME = "savestate-book-helper.json";

    private static ConfigManager instance;

    private final Path configPath;
    private ModConfig config;

    public ConfigManager(Path configPath) {
        this.configPath = configPath;
        this.config = new ModConfig();
    }

    public static synchronized ConfigManager getInstance() {
        if (instance == null) {
            Path dir = FabricLoader.getInstance().getConfigDir();
            instance = new ConfigManager(dir.resolve(CONFIG_FILE_NAME));
            instance.load();
        }
        return instance;
    }

    public synchronized ModConfig getConfig() {
        return this.config;
    }

    public synchronized void load() {
        if (!Files.exists(this.configPath)) {
            this.config = new ModConfig();
            save();
            return;
        }
        try (Reader reader = Files.newBufferedReader(this.configPath, StandardCharsets.UTF_8)) {
            ModConfig loaded = GSON.fromJson(reader, ModConfig.class);
            this.config = loaded != null ? loaded : new ModConfig();
            this.config.sanitize();
        } catch (IOException | JsonParseException e) {
            LOGGER.warn("Failed to read config from {}, using defaults", this.configPath, e);
            this.config = new ModConfig();
        }
    }

    public synchronized void save() {
        this.config.sanitize();
        try {
            Path parent = this.configPath.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(this.configPath, StandardCharsets.UTF_8)) {
                GSON.toJson(this.config, writer);
            }
        } catch (IOException e) {
            LOGGER.error("Failed to save config to {}", this.configPath, e);
        }
    }
}
