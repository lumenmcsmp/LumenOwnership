package dev.lumenmc.ownership;

import dev.lumenmc.ownership.net.OwnRequest;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

/** Server-side validation and application of an {@link OwnRequest}. */
public final class OwnService {
    public static final int SLOTS = 41;

    public enum Result {
        MARKED("marked"), CLEARED("cleared"), DISABLED("disabled"), BAD_REQUEST("bad_request"), EMPTY("empty"),
        NOT_ELIGIBLE("not_eligible"), OWNED_BY_OTHER("owned_by"), ALREADY_YOURS("already_yours"), NO_OWNER("none"),
        NOT_YOURS("notyours");

        public final String key;

        Result(String key) {
            this.key = "lumenownership." + key;
        }

        public boolean ok() {
            return this == MARKED || this == CLEARED;
        }
    }

    private OwnService() {}

    public static Result handle(ServerPlayer player, int action, int slot) {
        Config c = Config.INSTANCE;
        if (!c.enabled) return Result.DISABLED;
        if (action != OwnRequest.MARK && action != OwnRequest.CLEAR) return Result.BAD_REQUEST;
        if (slot < 0 || slot >= SLOTS) return Result.BAD_REQUEST;
        ItemStack stack = player.getInventory().getItem(slot);
        return apply(player, stack, action);
    }

    /** Shared by the packet and the command. */
    public static Result apply(ServerPlayer player, ItemStack stack, int action) {
        if (stack.isEmpty()) return Result.EMPTY;
        String owner = Ownership.owner(stack);
        if (action == OwnRequest.MARK) {
            if (!Ownership.eligible(stack)) return Result.NOT_ELIGIBLE;
            if (owner != null) return owner.equals(player.getGameProfile().name()) ? Result.ALREADY_YOURS : Result.OWNED_BY_OTHER;
            Ownership.mark(stack, player, Config.INSTANCE.addLore);
            player.containerMenu.broadcastChanges();
            return Result.MARKED;
        }
        if (owner == null) return Result.NO_OWNER;
        if (!Ownership.mayClear(player, stack)) return Result.NOT_YOURS;
        Ownership.clear(stack);
        player.containerMenu.broadcastChanges();
        return Result.CLEARED;
    }

    public static void tell(ServerPlayer p, Result r, String owner) {
        String text = Lang.tr(p.clientInformation().language(), r.key, owner == null ? "" : owner);
        p.sendSystemMessage(Component.literal(text), true);
    }
}
