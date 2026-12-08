package dev.lumenmc.ownership.gametest;

import dev.lumenmc.ownership.Config;
import dev.lumenmc.ownership.Ownership;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;
import java.util.UUID;

/** Headless server test (gradle runServerTest): marking, stacking, containers, real pickup and craft hooks. */
public class ServerTest implements ModInitializer {
    private int ticks;
    private boolean failed;

    @Override
    public void onInitialize() {
        if (!Boolean.getBoolean("lumenownership.servertest")) return;
        ServerTickEvents.END_SERVER_TICK.register(this::tick);
    }

    private void check(boolean ok, String what) {
        System.out.println("[ServerTest] " + (ok ? "PASS " : "FAIL ") + what);
        if (!ok) failed = true;
    }

    private void tick(MinecraftServer server) {
        if (++ticks < 40) return;
        try {
            run(server);
        } catch (Throwable t) {
            t.printStackTrace();
            failed = true;
        }
        System.out.println("[ServerTest] " + (failed ? "FAILED" : "ALL OK"));
        server.halt(false);
        Runtime.getRuntime().halt(failed ? 1 : 0);
    }

    private void run(MinecraftServer server) {
        ServerLevel level = server.overworld();
        ServerPlayer p = FakePlayer.get(level);
        p.setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
        String me = p.getGameProfile().name();
        Config c = Config.INSTANCE;
        c.enabled = true; c.markOnPickup = true; c.markOnCraft = true; c.addLore = true; c.scope = "valuable";

        // 1) manual mark: owner, lore, no override, clear
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        check(Ownership.owner(sword) == null, "fresh item has no owner");
        check(Ownership.mark(sword, p, true), "mark returns true");
        check(me.equals(Ownership.owner(sword)), "owner is the player");
        check(sword.get(DataComponents.LORE).lines().size() == 1, "one lore line added");
        check(!Ownership.mark(sword, "Other", UUID.randomUUID(), null), "existing owner is never overridden");
        ItemStack copy = sword.copy();
        check(ItemStack.isSameItemSameComponents(sword, copy), "copies stay identical");
        check(Ownership.clear(sword) && Ownership.owner(sword) == null, "clear removes the owner");
        check(sword.get(DataComponents.LORE) == null && sword.get(DataComponents.CUSTOM_DATA) == null, "clear removes lore and custom data");

        // 2) stacking: same owner stacks, different owner or none does not
        ItemStack a = new ItemStack(Items.COBBLESTONE, 10);
        ItemStack b = new ItemStack(Items.COBBLESTONE, 10);
        UUID u1 = UUID.randomUUID();
        Ownership.mark(a, "A", u1, "Owner: A");
        Ownership.mark(b, "A", u1, "Owner: A");
        check(ItemStack.isSameItemSameComponents(a, b), "same owner, same lore: stacks together");
        ItemStack d = new ItemStack(Items.COBBLESTONE, 10);
        Ownership.mark(d, "B", UUID.randomUUID(), "Owner: B");
        check(!ItemStack.isSameItemSameComponents(a, d), "different owner does not stack");
        check(!ItemStack.isSameItemSameComponents(a, new ItemStack(Items.COBBLESTONE)), "unmarked does not stack with marked");

        // 3) survives a shulker box and a save/load round trip of the container
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE);
        Ownership.mark(pick, p, true);
        ItemStack box = new ItemStack(Items.SHULKER_BOX);
        box.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(pick.copy())));
        ItemStack inside = box.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().findFirst().orElseThrow();
        check(me.equals(Ownership.owner(inside)), "owner survives inside a shulker box");
        var nbt = ItemStack.CODEC.encodeStart(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), pick).getOrThrow();
        ItemStack loaded = ItemStack.CODEC.parse(level.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE), nbt).getOrThrow();
        check(me.equals(Ownership.owner(loaded)) && ItemStack.isSameItemSameComponents(loaded, pick), "owner survives save/load");

        // 4) real pickup: unstackable gets marked, cobblestone does not (valuable scope), "all" marks it
        p.getInventory().clearContent();
        p.setPos(0.5, 100, 0.5);
        ItemEntity e1 = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.IRON_AXE));
        e1.setPickUpDelay(0);
        e1.playerTouch(p);
        check(e1.isRemoved() || e1.getItem().isEmpty(), "the axe was picked up");
        check(p.getInventory().contains(s -> s.is(Items.IRON_AXE) && me.equals(Ownership.owner(s))), "picked-up axe is marked");
        ItemEntity e2 = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.COBBLESTONE, 5));
        e2.setPickUpDelay(0);
        e2.playerTouch(p);
        check(p.getInventory().contains(s -> s.is(Items.COBBLESTONE) && Ownership.owner(s) == null), "cobblestone stays unmarked in valuable scope");
        c.scope = "all";
        ItemEntity e3 = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.DIRT, 5));
        e3.setPickUpDelay(0);
        e3.playerTouch(p);
        check(p.getInventory().contains(s -> s.is(Items.DIRT) && me.equals(Ownership.owner(s))), "scope=all marks dirt");
        c.scope = "valuable";
        ItemEntity e4 = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.GOLDEN_AXE));
        e4.setPickUpDelay(20);
        e4.playerTouch(p);
        check(Ownership.owner(e4.getItem()) == null, "item still in pickup delay is not marked");
        c.markOnPickup = false;
        ItemEntity e5 = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.GOLDEN_AXE));
        e5.setPickUpDelay(0);
        e5.playerTouch(p);
        check(p.getInventory().contains(s -> s.is(Items.GOLDEN_AXE) && Ownership.owner(s) == null), "markOnPickup=false leaves it alone");
        c.markOnPickup = true;

        // 5) craft hooks (normal click via ResultSlot.onTake, shift-click via Item.onCraftedBy)
        ItemStack crafted = new ItemStack(Items.IRON_SWORD);
        var inv = new net.minecraft.world.inventory.ResultContainer();
        ResultSlot slot = new ResultSlot(p, new TransientCraftingContainer(new net.minecraft.world.inventory.AbstractContainerMenu(null, 0) {
            @Override public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player pl, int i) { return ItemStack.EMPTY; }
            @Override public boolean stillValid(net.minecraft.world.entity.player.Player pl) { return true; }
        }, 3, 3), inv, 0, 0, 0);
        slot.onTake(p, crafted);
        check(me.equals(Ownership.owner(crafted)), "craft click marks the result");
        ItemStack crafted2 = new ItemStack(Items.IRON_SWORD);
        crafted2.getItem().onCraftedBy(crafted2, p);
        check(me.equals(Ownership.owner(crafted2)), "shift-craft hook marks the result");
        c.markOnCraft = false;
        ItemStack crafted3 = new ItemStack(Items.IRON_SWORD);
        crafted3.getItem().onCraftedBy(crafted3, p);
        check(Ownership.owner(crafted3) == null, "markOnCraft=false leaves it alone");

        // 6) master switch
        c.enabled = false; c.markOnCraft = true;
        ItemStack off = new ItemStack(Items.IRON_SWORD);
        off.getItem().onCraftedBy(off, p);
        check(Ownership.owner(off) == null, "enabled=false: no automatic marking");
        c.enabled = true;
    }
}
