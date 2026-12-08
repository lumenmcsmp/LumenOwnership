package dev.lumenmc.ownership.gametest;

import dev.lumenmc.ownership.Config;
import dev.lumenmc.ownership.OwnService;
import dev.lumenmc.ownership.Ownership;
import dev.lumenmc.ownership.net.OwnRequest;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;

import java.util.List;
import java.util.UUID;

/** Headless server test (gradle runServerTest): marking, stacking, containers, eligibility, the request handler. */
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
        c.enabled = true; c.addLore = true;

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

        // 4) eligibility on real items
        check(Ownership.eligible(new ItemStack(Items.DIAMOND_PICKAXE)), "pickaxe eligible");
        check(Ownership.eligible(new ItemStack(Items.NETHERITE_SWORD)), "sword eligible");
        check(Ownership.eligible(new ItemStack(Items.BOW)) && Ownership.eligible(new ItemStack(Items.CROSSBOW)), "bow and crossbow eligible");
        check(Ownership.eligible(new ItemStack(Items.TRIDENT)) && Ownership.eligible(new ItemStack(Items.MACE)), "trident and mace eligible");
        check(Ownership.eligible(new ItemStack(Items.FISHING_ROD)) && Ownership.eligible(new ItemStack(Items.SHEARS)), "rod and shears eligible");
        check(Ownership.eligible(new ItemStack(Items.SHIELD)) && Ownership.eligible(new ItemStack(Items.FLINT_AND_STEEL)), "shield and flint eligible");
        check(Ownership.eligible(new ItemStack(Items.IRON_CHESTPLATE)) && Ownership.eligible(new ItemStack(Items.DIAMOND_BOOTS)), "armor eligible");
        check(Ownership.eligible(new ItemStack(Items.ELYTRA)), "elytra eligible");
        check(Ownership.eligible(new ItemStack(Items.SHULKER_BOX)), "shulker boxes eligible");
        check(!Ownership.eligible(new ItemStack(Items.COBBLESTONE)) && !Ownership.eligible(new ItemStack(Items.CARVED_PUMPKIN))
                && !Ownership.eligible(new ItemStack(Items.TOTEM_OF_UNDYING)) && !Ownership.eligible(new ItemStack(Items.DIAMOND))
                && !Ownership.eligible(ItemStack.EMPTY), "other items not eligible");

        // 5) no automatic marking: pickups and crafts leave items alone
        p.getInventory().clearContent();
        p.setPos(0.5, 100, 0.5);
        ItemEntity e1 = new ItemEntity(level, 0.5, 100, 0.5, new ItemStack(Items.IRON_AXE));
        e1.setPickUpDelay(0);
        e1.playerTouch(p);
        check(p.getInventory().contains(s -> s.is(Items.IRON_AXE) && Ownership.owner(s) == null), "picked-up axe stays unmarked");
        ItemStack crafted = new ItemStack(Items.IRON_SWORD);
        crafted.getItem().onCraftedBy(crafted, p);
        check(Ownership.owner(crafted) == null, "crafted sword stays unmarked");

        // 6) the request handler: mark / clear / rejections
        var inv = p.getInventory();
        inv.clearContent();
        inv.setItem(3, new ItemStack(Items.DIAMOND_PICKAXE));
        inv.setItem(4, new ItemStack(Items.COBBLESTONE, 64));
        inv.setItem(36, new ItemStack(Items.IRON_HELMET));
        inv.setItem(5, new ItemStack(Items.DIAMOND_AXE));
        Ownership.mark(inv.getItem(5), "Someone", UUID.randomUUID(), "Owner: Someone");
        c.enabled = true;
        check(OwnService.handle(p, OwnRequest.MARK, 3) == OwnService.Result.MARKED && me.equals(Ownership.owner(inv.getItem(3))), "payload marks an eligible item");
        check(inv.getItem(3).get(DataComponents.LORE) != null, "marked item has the lore line");
        check(OwnService.handle(p, OwnRequest.MARK, 3) == OwnService.Result.ALREADY_YOURS, "marking twice is a no-op");
        check(OwnService.handle(p, OwnRequest.MARK, 36) == OwnService.Result.MARKED, "armor slot can be marked");
        check(OwnService.handle(p, OwnRequest.MARK, 4) == OwnService.Result.NOT_ELIGIBLE && Ownership.owner(inv.getItem(4)) == null, "ineligible item rejected");
        check(OwnService.handle(p, OwnRequest.MARK, 5) == OwnService.Result.OWNED_BY_OTHER && "Someone".equals(Ownership.owner(inv.getItem(5))), "never overrides another owner");
        check(OwnService.handle(p, OwnRequest.CLEAR, 5) == OwnService.Result.NOT_YOURS && "Someone".equals(Ownership.owner(inv.getItem(5))), "non-op cannot clear another owner");
        check(OwnService.handle(p, OwnRequest.MARK, 20) == OwnService.Result.EMPTY, "empty slot rejected");
        check(OwnService.handle(p, OwnRequest.MARK, 41) == OwnService.Result.BAD_REQUEST && OwnService.handle(p, OwnRequest.MARK, -1) == OwnService.Result.BAD_REQUEST, "slot out of range rejected");
        check(OwnService.handle(p, 7, 3) == OwnService.Result.BAD_REQUEST, "unknown action rejected");
        check(OwnService.handle(p, OwnRequest.CLEAR, 4) == OwnService.Result.NO_OWNER, "clearing an unowned item says so");
        check(OwnService.handle(p, OwnRequest.CLEAR, 3) == OwnService.Result.CLEARED && Ownership.owner(inv.getItem(3)) == null, "owner can clear");
        check(inv.getItem(3).get(DataComponents.LORE) == null, "clear removes the lore line");
        var nid = new net.minecraft.server.players.NameAndId(p.getGameProfile());
        server.getPlayerList().op(nid);
        check(OwnService.handle(p, OwnRequest.CLEAR, 5) == OwnService.Result.CLEARED, "an op can clear another owner's mark");
        server.getPlayerList().deop(nid);
        c.enabled = false;
        check(OwnService.handle(p, OwnRequest.MARK, 3) == OwnService.Result.DISABLED && Ownership.owner(inv.getItem(3)) == null, "enabled=false: payload ignored");
        c.enabled = true;
        check(!c.allowCommand, "command is off by default");
    }
}
