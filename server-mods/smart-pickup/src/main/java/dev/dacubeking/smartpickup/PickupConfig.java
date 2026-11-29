package dev.dacubeking.smartpickup;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Server-wide settings, in config/smart-pickup.json. Edit and restart to change. */
public final class PickupConfig {
    /** Whether players who never used /pickup have the filter on. */
    public boolean enabledByDefault = false;

    /**
     * The junk list every player starts with. Item ids ("minecraft:dirt") or item tags
     * ("#minecraft:saplings"). Players add to and remove from it with /pickup junk.
     */
    public List<String> defaultJunk = List.of(
            // Common stone and dirt from mining and digging
            "minecraft:dirt", "minecraft:coarse_dirt", "minecraft:rooted_dirt",
            "minecraft:cobblestone", "minecraft:cobbled_deepslate",
            "minecraft:gravel", "minecraft:sand", "minecraft:red_sand",
            "minecraft:andesite", "minecraft:diorite", "minecraft:granite",
            "minecraft:tuff", "minecraft:calcite",
            "minecraft:dripstone_block", "minecraft:pointed_dripstone",
            // Nether filler
            "minecraft:netherrack", "minecraft:blackstone", "minecraft:basalt",
            "minecraft:smooth_basalt", "minecraft:soul_soil",
            // Mob and plant leftovers
            "minecraft:rotten_flesh", "minecraft:poisonous_potato",
            "minecraft:wheat_seeds", "minecraft:beetroot_seeds",
            "minecraft:stick", "#minecraft:saplings"
    );

    /** Show "sneak to pick up" in the action bar when junk is left behind. */
    public boolean hintsByDefault = true;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public static PickupConfig load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve("smart-pickup.json");
        PickupConfig config = new PickupConfig();
        try {
            if (Files.exists(path)) {
                PickupConfig read = GSON.fromJson(Files.readString(path), PickupConfig.class);
                if (read != null) config = read;
                if (config.defaultJunk == null) config.defaultJunk = List.of();
            }
            Files.writeString(path, GSON.toJson(config)); // fills in any new fields
        } catch (IOException | RuntimeException e) {
            SmartPickup.LOGGER.error("Couldn't read {}, using defaults", path, e);
        }
        return config;
    }
}
