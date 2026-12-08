package dev.lumenmc.ownership;

import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ItemLore;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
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

    /** Whether the stack is a tool, weapon, armor piece or shulker box (see {@link Eligibility}). */
    public static boolean eligible(ItemStack stack) {
        if (stack.isEmpty()) return false;
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).toString();
        return Eligibility.eligible(id,
                t -> stack.is(TagKey.create(Registries.ITEM, Identifier.parse(t))),
                c -> {
                    DataComponentType<?> type = BuiltInRegistries.DATA_COMPONENT_TYPE.getValue(Identifier.parse(c));
                    return type != null && stack.has(type);
                });
    }

    /** Whether the stack's owner is this player: by UUID (so a renamed account still owns its items), by name only for marks without a UUID. */
    public static boolean isOwner(ServerPlayer player, ItemStack stack) {
        String owner = owner(stack);
        if (owner == null) return false;
        UUID id = ownerId(stack);
        return id != null ? id.equals(player.getUUID()) : owner.equals(player.getGameProfile().name());
    }

    /** Whether this player may remove the mark: the owner, or an op. */
    public static boolean mayClear(ServerPlayer player, ItemStack stack) {
        if (owner(stack) == null) return false;
        return isOwner(player, stack)
                || player.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER);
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
}
