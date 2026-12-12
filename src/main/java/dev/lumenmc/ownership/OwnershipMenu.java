package dev.lumenmc.ownership;

import dev.lumenmc.ownership.net.OwnRequest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.List;

/**
 * Vanilla chest window (works without the client mod) with every markable item of your inventory; a click marks it as yours or removes
 * the mark. The window only shows copies, so nothing can be taken out. Every click is cancelled and handled on the server.
 */
public final class OwnershipMenu extends ChestMenu {
    private final ServerPlayer owner;
    /** Inventory slot behind each window slot. */
    private final List<Integer> slots = new ArrayList<>();

    private OwnershipMenu(int id, Inventory inv, Container c, ServerPlayer owner) {
        super(MenuType.GENERIC_9x5, id, inv, c, 5);
        this.owner = owner;
        fill();
    }

    /** The menu without opening it (tests drive clicks on it directly). */
    public static OwnershipMenu create(int id, Inventory inv, ServerPlayer p) {
        return new OwnershipMenu(id, inv, new SimpleContainer(45), p);
    }

    public static int open(ServerPlayer p) {
        SimpleContainer c = new SimpleContainer(45);
        p.openMenu(new SimpleMenuProvider((id, inv, pl) -> new OwnershipMenu(id, inv, c, p),
                Component.literal(Lang.tr(p.clientInformation().language(), "lumenownership.menu.title"))));
        return 1;
    }

    private static Component plain(String text) {
        return Component.literal(text).withStyle(s -> s.withItalic(false));
    }

    private void fill() {
        String lang = owner.clientInformation().language();
        Container c = getContainer();
        c.clearContent();
        slots.clear();
        var inv = owner.getInventory();
        for (int i = 0; i < OwnService.SLOTS && slots.size() < 45; i++) {
            ItemStack real = inv.getItem(i);
            if (!Ownership.eligible(real)) continue;
            ItemStack shown = real.copy();
            String who = Ownership.owner(real);
            List<Component> lore = new ArrayList<>(shown.getOrDefault(DataComponents.LORE, ItemLore.EMPTY).lines());
            lore.add(plain(who == null ? "§7" + Lang.tr(lang, "lumenownership.menu.unowned") : "§e" + Lang.tr(lang, "lumenownership.menu.owned_by", who)));
            lore.add(plain("§a" + Lang.tr(lang, who == null ? "lumenownership.menu.click_mark" : "lumenownership.menu.click_clear")));
            shown.set(DataComponents.LORE, new ItemLore(lore));
            c.setItem(slots.size(), shown);
            slots.add(i);
        }
    }

    @Override
    public void clicked(int slot, int button, ContainerInput input, Player player) {
        if (player == owner && slot >= 0 && slot < slots.size() && input == ContainerInput.PICKUP) {
            ItemStack real = owner.getInventory().getItem(slots.get(slot));
            int action = Ownership.owner(real) == null ? OwnRequest.MARK : OwnRequest.CLEAR;
            OwnService.tell(owner, OwnService.apply(owner, real, action), Ownership.owner(real));
            fill();
        }
        broadcastFullState();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }

    @Override
    public boolean canTakeItemForPickAll(ItemStack carried, net.minecraft.world.inventory.Slot slot) {
        return false;
    }
}
