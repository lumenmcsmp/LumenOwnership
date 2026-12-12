package dev.lumenmc.ownership;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;

/** config/lumenownership.json. Read when the server starts. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("lumenownership.json");
    public static final Config INSTANCE = load();

    /** Master switch: when false nobody can mark or unmark. */
    public boolean enabled = true;
    /** Add a "Owner: name" lore line so the owner shows in the tooltip of any client. */
    public boolean addLore = true;
    /** Allow /lumen ownership (alias /lumen ownership) to mark or unmark the item in hand. Off by default: marking is done from the inventory screen. */
    public boolean allowCommand = false;

    private static Config load() {
        return loadFrom(PATH);
    }

    /**
     * Reads the file; a missing file gets the defaults written. A file that does not parse, or that still has keys from 0.1.0
     * (markOnPickup, markOnCraft, scope), is copied to "<name>.bak" first so nothing the user wrote is lost, and a broken
     * file is left untouched (defaults are used in memory only).
     */
    public static Config loadFrom(Path path) {
        Config c = null;
        boolean broken = false;
        try {
            if (Files.exists(path)) {
                String text = Files.readString(path);
                c = GSON.fromJson(text, Config.class);
                if (text.contains("markOnPickup") || text.contains("markOnCraft") || text.contains("\"scope\"")) backup(path);
            }
        } catch (Exception e) {
            broken = true;
            System.err.println("[LumenOwnership] bad config " + path + ", using defaults (the file is left as it is): " + e);
        }
        if (c == null) c = new Config();
        if (!broken) c.saveTo(path);
        return c;
    }

    private static void backup(Path path) {
        try {
            Files.copy(path, path.resolveSibling(path.getFileName() + ".bak"), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception e) {
            System.err.println("[LumenOwnership] could not back up " + path + ": " + e);
        }
    }

    public void save() {
        saveTo(PATH);
    }

    void saveTo(Path path) {
        try {
            Files.createDirectories(path.getParent());
            Files.writeString(path, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[LumenOwnership] could not save config: " + e);
        }
    }
}
