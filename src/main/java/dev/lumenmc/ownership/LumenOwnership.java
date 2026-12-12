package dev.lumenmc.ownership;

import com.mojang.brigadier.CommandDispatcher;
import dev.lumenmc.ownership.net.OwnRequest;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.loot.v3.LootTableEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.storage.loot.functions.CopyComponentsFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class LumenOwnership implements ModInitializer {
    public static final String MODID = "lumenownership";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(OwnRequest.TYPE, OwnRequest.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OwnRequest.TYPE, (payload, context) -> {
            ServerPlayer p = context.player();
            context.server().execute(() -> { if (!p.hasDisconnected()) respond(p, OwnService.handle(p, payload.action(), payload.slot()),
                    payload.slot() >= 0 && payload.slot() < OwnService.SLOTS ? Ownership.owner(p.getInventory().getItem(payload.slot())) : null); });
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
        // Vanilla's shulker box loot table only copies name/contents/lock, so a placed and broken box would lose its owner mark.
        LootTableEvents.MODIFY.register((key, table, source, registries) -> {
            String path = key.identifier().getPath();
            if (key.identifier().getNamespace().equals("minecraft") && path.startsWith("blocks/") && path.endsWith("shulker_box")) {
                table.modifyPools(pool -> pool.apply(CopyComponentsFunction.copyComponentsFromBlockEntity(LootContextParams.BLOCK_ENTITY)
                        .include(DataComponents.CUSTOM_DATA).include(DataComponents.LORE)));
            }
        });
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("ownership")
                .executes(ctx -> openMenu(ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("mark").executes(ctx -> run(ctx.getSource().getPlayerOrException(), OwnRequest.MARK)))
                .then(Commands.literal("clear").executes(ctx -> run(ctx.getSource().getPlayerOrException(), OwnRequest.CLEAR)));
        d.register(Commands.literal("lumen").then(root));
    }

    /** Opens the chest menu; same switches as the command. */
    static int openMenu(ServerPlayer p) {
        if (!Config.INSTANCE.allowCommand || !Config.INSTANCE.enabled) {
            OwnService.tell(p, OwnService.Result.DISABLED, null);
            return 0;
        }
        return OwnershipMenu.open(p);
    }

    /** The optional command, off unless config allowCommand is true. Acts on the main-hand item. */
    static int run(ServerPlayer p, int action) {
        if (!Config.INSTANCE.allowCommand) {
            OwnService.tell(p, OwnService.Result.DISABLED, null);
            return 0;
        }
        if (!Config.INSTANCE.enabled) {
            OwnService.tell(p, OwnService.Result.DISABLED, null);
            return 0;
        }
        ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND);
        OwnService.Result r = OwnService.apply(p, held, action);
        respond(p, r, Ownership.owner(held));
        return r.ok() ? 1 : 0;
    }

    private static void respond(ServerPlayer p, OwnService.Result r, String owner) {
        OwnService.tell(p, r, owner);
    }
}
