package dev.lumenmc.ownership;

import java.util.Set;
import java.util.function.Predicate;

/**
 * Which items can carry an owner mark: tools and weapons, armor and shulker boxes, nothing else. Pure: the caller says which
 * tags, components and item id apply, so the rule is unit-testable without a running game.
 */
public final class Eligibility {
    private Eligibility() {}

    public static final Set<String> TOOL_TAGS = Set.of(
            "minecraft:swords", "minecraft:axes", "minecraft:pickaxes", "minecraft:shovels", "minecraft:hoes", "minecraft:spears",
            "minecraft:enchantable/bow", "minecraft:enchantable/crossbow", "minecraft:enchantable/trident",
            "minecraft:enchantable/fishing", "minecraft:enchantable/mace");
    /** Any item with one of these components counts as a tool/weapon (shears, mace, shield, modded tools...). */
    public static final Set<String> TOOL_COMPONENTS = Set.of("minecraft:tool", "minecraft:weapon", "minecraft:blocks_attacks");
    public static final Set<String> TOOL_ITEMS = Set.of("minecraft:flint_and_steel", "minecraft:fishing_rod");
    public static final Set<String> ARMOR_TAGS = Set.of(
            "minecraft:head_armor", "minecraft:chest_armor", "minecraft:leg_armor", "minecraft:foot_armor");
    /** Armor-like items without an armor tag. The elytra sits in the chestplate slot, so it counts. */
    public static final Set<String> ARMOR_ITEMS = Set.of("minecraft:elytra");
    public static final Set<String> SHULKER_TAGS = Set.of("minecraft:shulker_boxes");

    public static boolean eligible(String itemId, Predicate<String> hasTag, Predicate<String> hasComponent) {
        if (TOOL_ITEMS.contains(itemId) || ARMOR_ITEMS.contains(itemId)) return true;
        for (String t : TOOL_TAGS) if (hasTag.test(t)) return true;
        for (String t : ARMOR_TAGS) if (hasTag.test(t)) return true;
        for (String t : SHULKER_TAGS) if (hasTag.test(t)) return true;
        for (String c : TOOL_COMPONENTS) if (hasComponent.test(c)) return true;
        return false;
    }
}
