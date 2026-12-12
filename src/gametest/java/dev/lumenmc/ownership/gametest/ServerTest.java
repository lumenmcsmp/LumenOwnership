package dev.lumenmc.ownership.gametest;

import dev.lumenmc.ownership.Config;
import dev.lumenmc.ownership.OwnService;
import dev.lumenmc.ownership.OwnershipMenu;
import dev.lumenmc.ownership.Ownership;
import dev.lumenmc.ownership.net.OwnRequest;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.CraftingMenu;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.CrafterBlockEntity;
import net.minecraft.world.phys.AABB;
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

    private static ItemStack worn(boolean marked, String owner) {
        ItemStack s = new ItemStack(Items.DIAMOND_PICKAXE);
        s.setDamageValue(1000);
        if (marked) Ownership.mark(s, owner, UUID.randomUUID(), "Owner: " + owner);
        return s;
    }

    /** The input is still there, unchanged. */
    private static boolean kept(ItemStack in, ItemStack was) {
        return in.getCount() == 1 && ItemStack.isSameItemSameComponents(in, was);
    }

    private void gridRepair(ServerPlayer p, AbstractContainerMenu menu, String where) {
        for (int variant = 0; variant < 4; variant++) {
            ItemStack x = worn((variant & 1) != 0, "A");
            ItemStack y = worn((variant & 2) != 0, "B");
            p.getInventory().clearContent();
            menu.getSlot(1).set(x.copy());
            menu.getSlot(2).set(y.copy());
            ItemStack result = menu.getSlot(0).getItem();
            if (variant == 0) {
                check(result.is(Items.DIAMOND_PICKAXE) && result.getDamageValue() < 1000, where + ": unmarked items still repair");
            } else {
                check(result.isEmpty(), where + ": no repair result with marked input, variant " + variant);
                menu.quickMoveStack(p, 0);
                check(kept(menu.getSlot(1).getItem(), x) && kept(menu.getSlot(2).getItem(), y) && p.getInventory().isEmpty(),
                        where + ": nothing consumed or produced, variant " + variant);
            }
            menu.getSlot(1).set(ItemStack.EMPTY);
            menu.getSlot(2).set(ItemStack.EMPTY);
        }
    }

    private void repairs(ServerLevel level, ServerPlayer p) {
        System.out.println("[ServerTest] with lumenbackpacks=" + FabricLoader.getInstance().isModLoaded("lumenbackpacks")
                + " lumenmirror=" + FabricLoader.getInstance().isModLoaded("lumenmirror"));
        BlockPos at = new BlockPos(8, 100, 8);
        gridRepair(p, new CraftingMenu(1, p.getInventory(), ContainerLevelAccess.create(level, at)), "crafting table");
        gridRepair(p, p.inventoryMenu, "2x2 grid");

        for (boolean marked : new boolean[] {false, true}) {
            level.setBlock(at, Blocks.CRAFTER.defaultBlockState(), 3);
            CrafterBlockEntity crafter = (CrafterBlockEntity) level.getBlockEntity(at);
            ItemStack x = worn(false, "A");
            ItemStack y = worn(marked, "B");
            crafter.setItem(0, x.copy());
            crafter.setItem(1, y.copy());
            level.getBlockState(at).tick(level, at, level.getRandom());
            if (marked) check(kept(crafter.getItem(0), x) && kept(crafter.getItem(1), y), "crafter: marked input is not repaired or consumed");
            else check(crafter.getItem(0).isEmpty() && crafter.getItem(1).isEmpty(), "crafter: unmarked items still repair");
            crafter.clearContent();
            level.setBlock(at, Blocks.AIR.defaultBlockState(), 3);
            level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(5)).forEach(ItemEntity::discard);
        }

        GrindstoneMenu stone = new GrindstoneMenu(2, p.getInventory(), ContainerLevelAccess.create(level, at));
        for (int variant = 0; variant < 4; variant++) {
            ItemStack x = worn((variant & 1) != 0, "A");
            ItemStack y = worn((variant & 2) != 0, "B");
            p.getInventory().clearContent();
            stone.getSlot(0).set(x.copy());
            stone.getSlot(1).set(y.copy());
            if (variant == 0) {
                check(stone.getSlot(2).getItem().is(Items.DIAMOND_PICKAXE), "grindstone: unmarked items still combine");
            } else {
                check(stone.getSlot(2).getItem().isEmpty(), "grindstone: no result with marked input, variant " + variant);
                stone.quickMoveStack(p, 2);
                check(kept(stone.getSlot(0).getItem(), x) && kept(stone.getSlot(1).getItem(), y) && p.getInventory().isEmpty(),
                        "grindstone: nothing consumed or produced, variant " + variant);
            }
            stone.getSlot(0).set(ItemStack.EMPTY);
            stone.getSlot(1).set(ItemStack.EMPTY);
        }
        ItemStack enchanted = worn(true, "A");
        enchanted.enchant(level.registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.EFFICIENCY), 3);
        stone.getSlot(0).set(enchanted);
        ItemStack clean = stone.getSlot(2).getItem();
        check("A".equals(Ownership.owner(clean)) && !clean.isEnchanted(), "grindstone: disenchanting one marked item still works and keeps the mark");
        stone.getSlot(0).set(ItemStack.EMPTY);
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

        // 7) marks survive on armor/offhand slots, renamed owners, placed-and-broken shulker boxes, config files
        inv.clearContent();
        inv.setItem(36, new ItemStack(Items.IRON_HELMET));
        inv.setItem(40, new ItemStack(Items.SHIELD));
        check(OwnService.handle(p, OwnRequest.MARK, 36) == OwnService.Result.MARKED && me.equals(Ownership.owner(inv.getItem(36))), "armor slot stack really carries the mark");
        check(OwnService.handle(p, OwnRequest.MARK, 40) == OwnService.Result.MARKED && me.equals(Ownership.owner(inv.getItem(40))), "offhand stack really carries the mark");
        inv.setItem(6, new ItemStack(Items.IRON_PICKAXE));
        Ownership.mark(inv.getItem(6), "OldName", p.getUUID(), "Owner: OldName");
        check(OwnService.handle(p, OwnRequest.MARK, 6) == OwnService.Result.ALREADY_YOURS, "owner with a changed name still recognises their item");
        check(OwnService.handle(p, OwnRequest.CLEAR, 6) == OwnService.Result.CLEARED, "owner with a changed name can unmark");

        ItemStack ownedBox = new ItemStack(Items.SHULKER_BOX);
        Ownership.mark(ownedBox, p, true);
        ownedBox.set(DataComponents.CONTAINER, ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND, 3))));
        BlockPos pos = new BlockPos(4, 100, 4);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.SHULKER_BOX.defaultBlockState(), 3);
        var be = level.getBlockEntity(pos);
        be.applyComponentsFromItemStack(ownedBox);
        var drops = net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos), level, pos, be);
        ItemStack dropped = drops.stream().filter(x -> x.is(Items.SHULKER_BOX)).findFirst().orElseThrow();
        check(me.equals(Ownership.owner(dropped)) && dropped.get(DataComponents.LORE) != null, "placed and broken shulker box keeps its owner mark");
        check(dropped.get(DataComponents.CONTAINER) != null && dropped.get(DataComponents.CONTAINER).nonEmptyItemCopyStream().count() == 1, "shulker contents still drop with it");
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);
        ItemStack plainBox = new ItemStack(Items.SHULKER_BOX);
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.SHULKER_BOX.defaultBlockState(), 3);
        var be2 = level.getBlockEntity(pos);
        be2.applyComponentsFromItemStack(plainBox);
        check(net.minecraft.world.level.block.Block.getDrops(level.getBlockState(pos), level, pos, be2).stream().noneMatch(x -> Ownership.owner(x) != null), "unmarked shulker box drops unmarked");
        level.setBlock(pos, net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 3);

        // the chest menu: a click marks, a second click clears, nothing can be taken out
        {
            p.getInventory().clearContent();
            ItemStack menuPick = new ItemStack(net.minecraft.world.item.Items.DIAMOND_PICKAXE);
            p.getInventory().setItem(3, menuPick);
            p.getInventory().setItem(4, new ItemStack(net.minecraft.world.item.Items.DIRT));
            OwnershipMenu menu = OwnershipMenu.create(1, p.getInventory(), p);
            check(!menu.getContainer().getItem(0).isEmpty() && menu.getContainer().getItem(1).isEmpty(), "menu: only the markable item is listed");
            menu.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, p);
            check(Ownership.isOwner(p, p.getInventory().getItem(3)), "menu: a click marks the real item");
            menu.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.PICKUP, p);
            check(Ownership.owner(p.getInventory().getItem(3)) == null, "menu: a second click clears it");
            menu.clicked(0, 0, net.minecraft.world.inventory.ContainerInput.QUICK_MOVE, p);
            check(menu.getCarried().isEmpty() && Ownership.owner(p.getInventory().getItem(3)) == null, "menu: shift click does nothing");
            p.getInventory().clearContent();
        }

        repairs(level, p);

        try {
            java.nio.file.Path dir = java.nio.file.Files.createTempDirectory("lumenown");
            java.nio.file.Path bad = dir.resolve("bad.json");
            java.nio.file.Files.writeString(bad, "{ not json");
            Config cb = Config.loadFrom(bad);
            check(cb.enabled && !cb.allowCommand && "{ not json".equals(java.nio.file.Files.readString(bad)), "broken config: defaults in memory, user's file untouched");
            java.nio.file.Path old = dir.resolve("old.json");
            java.nio.file.Files.writeString(old, "{\"enabled\":false,\"markOnPickup\":true,\"scope\":\"all\"}");
            Config co = Config.loadFrom(old);
            check(!co.enabled && java.nio.file.Files.readString(dir.resolve("old.json.bak")).contains("markOnPickup"), "0.1.0 config is backed up and its values kept");
            java.nio.file.Path none = dir.resolve("none.json");
            check(Config.loadFrom(none).enabled && java.nio.file.Files.exists(none), "missing config is created with defaults");
        } catch (java.io.IOException e) {
            throw new RuntimeException(e);
        }
    }
}
