package dev.lumenmc.ownership;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Set;
import org.junit.jupiter.api.Test;

class EligibilityTest {
    private static boolean e(String item, Set<String> tags, Set<String> comps) {
        return Eligibility.eligible(item, tags::contains, comps::contains);
    }

    @Test
    void toolsWeaponsArmorAndShulkersQualify() {
        assertTrue(e("minecraft:diamond_pickaxe", Set.of("minecraft:pickaxes"), Set.of()));
        assertTrue(e("minecraft:iron_sword", Set.of("minecraft:swords"), Set.of()));
        assertTrue(e("minecraft:bow", Set.of("minecraft:enchantable/bow"), Set.of()));
        assertTrue(e("minecraft:shears", Set.of(), Set.of("minecraft:tool")));
        assertTrue(e("minecraft:shield", Set.of(), Set.of("minecraft:blocks_attacks")));
        assertTrue(e("minecraft:flint_and_steel", Set.of(), Set.of()));
        assertTrue(e("minecraft:netherite_helmet", Set.of("minecraft:head_armor"), Set.of()));
        assertTrue(e("minecraft:elytra", Set.of(), Set.of()));
        assertTrue(e("minecraft:red_shulker_box", Set.of("minecraft:shulker_boxes"), Set.of()));
    }

    @Test
    void everythingElseDoesNot() {
        assertFalse(e("minecraft:cobblestone", Set.of(), Set.of()));
        assertFalse(e("minecraft:carved_pumpkin", Set.of(), Set.of()));
        assertFalse(e("minecraft:diamond", Set.of(), Set.of()));
        assertFalse(e("minecraft:totem_of_undying", Set.of(), Set.of()));
        assertFalse(e("minecraft:ender_chest", Set.of(), Set.of()));
    }
}
