package dev.lumenmc.ownership;

import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * The owner lives in the stack's CUSTOM_DATA under "lumenownership" ({name, uuid, lore}). It is a plain vanilla component, so it
 * is saved everywhere (chests, shulker boxes, backpacks) and two stacks stack only when they have the same owner.
 */
public final class Ownership {
    public static final String KEY = "lumenownership";

    private Ownership() {}

    /** Name of the owner, or null when the stack has none. */
    public static @Nullable String owner(ItemStack stack) {
        CompoundTag tag = tag(stack);
        return tag == null ? null : tag.getString("name").orElse(null);
    }

    public static @Nullable UUID ownerId(ItemStack stack) {
        CompoundTag tag = tag(stack);
        if (tag == null) return null;
        try {
            return tag.getString("uuid").map(UUID::fromString).orElse(null);
        } catch (IllegalArgumentException e) {
            return null;
        }
    }

    private static @Nullable CompoundTag tag(ItemStack stack) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return null;
        return data.copyTag().getCompound(KEY).orElse(null);
    }

    /** Whether automatic marking applies to this stack under the given scope. */
    public static boolean eligible(ItemStack stack, boolean markAll) {
        if (stack.isEmpty()) return false;
        if (markAll) return true;
        return stack.getMaxStackSize() == 1 || (stack.getItem() instanceof BlockItem bi && bi.getBlock() instanceof ShulkerBoxBlock);
    }

    /** Marks the stack with the player as owner. Never overrides an existing owner. Returns true when it changed the stack. */
    public static boolean mark(ItemStack stack, ServerPlayer player, boolean addLore) {
        return mark(stack, player.getGameProfile().name(), player.getUUID(), addLore ? loreText(player) : null);
    }

    public static boolean mark(ItemStack stack, String name, UUID id, @Nullable String lore) {
        if (stack.isEmpty() || owner(stack) != null) return false;
        CompoundTag t = new CompoundTag();
        t.putString("name", name);
        t.putString("uuid", id.toString());
        if (lore != null) t.putString("lore", lore);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.put(KEY, t));
        if (lore != null) {
            ItemLore old = stack.getOrDefault(DataComponents.LORE, ItemLore.EMPTY);
            stack.set(DataComponents.LORE, old.withLineAdded(loreLine(lore)));
        }
        return true;
    }

    /** Removes the owner mark (and its lore line). Returns true when there was one. */
    public static boolean clear(ItemStack stack) {
        CompoundTag t = tag(stack);
        if (t == null) return false;
        String lore = t.getString("lore").orElse(null);
        CustomData.update(DataComponents.CUSTOM_DATA, stack, root -> root.remove(KEY));
        CustomData left = stack.get(DataComponents.CUSTOM_DATA);
        if (left != null && left.isEmpty()) stack.remove(DataComponents.CUSTOM_DATA);
        if (lore != null) {
            ItemLore old = stack.get(DataComponents.LORE);
            if (old != null) {
                List<Component> lines = new ArrayList<>(old.lines());
                Component mine = loreLine(lore);
                for (int i = lines.size() - 1; i >= 0; i--) {
                    if (lines.get(i).getString().equals(mine.getString())) {
                        lines.remove(i);
                        break;
                    }
                }
                if (lines.isEmpty()) stack.remove(DataComponents.LORE);
                else stack.set(DataComponents.LORE, new ItemLore(lines));
            }
        }
        return true;
    }

    private static String loreText(ServerPlayer player) {
        return Lang.tr(player.clientInformation().language(), "lumenownership.lore", player.getGameProfile().name());
    }

    private static Component loreLine(String text) {
        return Component.literal(text).withStyle(s -> s.withItalic(false).withColor(0xAAAAAA));
    }

    /** Auto-mark entry point used by the mixins. */
    public static void autoMark(ItemStack stack, ServerPlayer player, boolean allowed) {
        Config c = Config.INSTANCE;
        if (!c.enabled || !allowed || !eligible(stack, c.markAll())) return;
        mark(stack, player, c.addLore);
    }
}
