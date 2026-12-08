package dev.lumenmc.ownership;

import com.mojang.brigadier.CommandDispatcher;
import dev.lumenmc.ownership.net.OwnRequest;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class LumenOwnership implements ModInitializer {
    public static final String MODID = "lumenownership";

    @Override
    public void onInitialize() {
        PayloadTypeRegistry.serverboundPlay().register(OwnRequest.TYPE, OwnRequest.CODEC);
        ServerPlayNetworking.registerGlobalReceiver(OwnRequest.TYPE, (payload, context) -> {
            ServerPlayer p = context.player();
            context.server().execute(() -> respond(p, OwnService.handle(p, payload.action(), payload.slot()),
                    payload.slot() >= 0 && payload.slot() < OwnService.SLOTS ? Ownership.owner(p.getInventory().getItem(payload.slot())) : null));
        });
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("lumenownership")
                .then(Commands.literal("mark").executes(ctx -> run(ctx.getSource().getPlayerOrException(), OwnRequest.MARK)))
                .then(Commands.literal("clear").executes(ctx -> run(ctx.getSource().getPlayerOrException(), OwnRequest.CLEAR)));
        var node = d.register(root);
        d.register(Commands.literal("own").redirect(node));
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
