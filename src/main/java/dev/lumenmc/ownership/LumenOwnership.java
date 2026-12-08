package dev.lumenmc.ownership;

import com.mojang.brigadier.CommandDispatcher;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

public final class LumenOwnership implements ModInitializer {
    public static final String MODID = "lumenownership";

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, buildContext, selection) -> register(dispatcher));
    }

    private static void register(CommandDispatcher<CommandSourceStack> d) {
        var root = Commands.literal("lumenownership")
                .then(Commands.literal("mark").executes(ctx -> mark(ctx.getSource().getPlayerOrException())))
                .then(Commands.literal("clear").executes(ctx -> clear(ctx.getSource().getPlayerOrException())));
        var node = d.register(root);
        d.register(Commands.literal("own").redirect(node));
    }

    private static String tr(ServerPlayer p, String key, Object... args) {
        return Lang.tr(p.clientInformation().language(), key, args);
    }

    public static int mark(ServerPlayer p) {
        if (!Config.INSTANCE.allowCommand) return reply(p, "lumenownership.disabled", 0);
        ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty()) return reply(p, "lumenownership.empty", 0);
        String owner = Ownership.owner(held);
        if (owner != null) return reply(p, "lumenownership.already", 0, owner);
        Ownership.mark(held, p, Config.INSTANCE.addLore);
        p.containerMenu.broadcastChanges();
        return reply(p, "lumenownership.marked", 1);
    }

    public static int clear(ServerPlayer p) {
        if (!Config.INSTANCE.allowCommand) return reply(p, "lumenownership.disabled", 0);
        ItemStack held = p.getItemInHand(InteractionHand.MAIN_HAND);
        if (held.isEmpty()) return reply(p, "lumenownership.empty", 0);
        String owner = Ownership.owner(held);
        if (owner == null) return reply(p, "lumenownership.none", 0);
        if (!owner.equals(p.getGameProfile().name()) && !p.permissions().hasPermission(net.minecraft.server.permissions.Permissions.COMMANDS_GAMEMASTER)) return reply(p, "lumenownership.notyours", 0, owner);
        Ownership.clear(held);
        p.containerMenu.broadcastChanges();
        return reply(p, "lumenownership.cleared", 1);
    }

    private static int reply(ServerPlayer p, String key, int result, Object... args) {
        p.sendSystemMessage(Component.literal(tr(p, key, args)));
        return result;
    }
}
