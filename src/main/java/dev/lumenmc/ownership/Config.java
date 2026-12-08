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
    /** Allow /lumenownership (alias /own) to mark or unmark the item in hand. Off by default: marking is done from the inventory screen. */
    public boolean allowCommand = false;

    private static Config load() {
        Config c = null;
        try {
            if (Files.exists(PATH)) c = GSON.fromJson(Files.readString(PATH), Config.class);
        } catch (Exception e) {
            System.err.println("[LumenOwnership] bad config, using defaults: " + e);
        }
        if (c == null) c = new Config();
        c.save();
        return c;
    }

    public void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(this));
        } catch (Exception e) {
            System.err.println("[LumenOwnership] could not save config: " + e);
        }
    }
}
