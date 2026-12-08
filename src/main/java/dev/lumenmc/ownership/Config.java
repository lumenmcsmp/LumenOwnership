package dev.lumenmc.ownership;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/** config/lumenownership.json. Read when the server starts. */
public final class Config {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("lumenownership.json");
    public static final Config INSTANCE = load();

    /** Master switch for automatic marking (the command keeps working). */
    public boolean enabled = true;
    /** Mark items when the player picks them up from the ground. */
    public boolean markOnPickup = true;
    /** Mark items when the player takes a crafting result. */
    public boolean markOnCraft = true;
    /** "valuable" = items that do not stack (tools, armor, ...) and shulker boxes; "all" = every item. */
    public String scope = "valuable";
    /** Add a "Owner: name" lore line so the owner shows in the tooltip of any client. */
    public boolean addLore = true;
    /** Allow players to use /lumenownership (alias /own) to mark or unmark the item in their hand. */
    public boolean allowCommand = true;

    public boolean markAll() {
        return scope != null && scope.toLowerCase(Locale.ROOT).equals("all");
    }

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
