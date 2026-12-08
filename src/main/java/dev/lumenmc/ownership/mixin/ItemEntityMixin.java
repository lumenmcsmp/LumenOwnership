package dev.lumenmc.ownership.mixin;

import dev.lumenmc.ownership.Config;
import dev.lumenmc.ownership.Ownership;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemEntity.class)
public abstract class ItemEntityMixin {
    @Shadow
    private int pickupDelay;

    /** A player is about to pick this item up: mark it first, only when it can actually go into the inventory. */
    @Inject(method = "playerTouch", at = @At("HEAD"))
    private void lumenownership$mark(Player player, CallbackInfo ci) {
        if (this.pickupDelay > 0 || !(player instanceof ServerPlayer sp)) return;
        ItemEntity self = (ItemEntity) (Object) this;
        if (sp.getInventory().getFreeSlot() < 0) return;
        Ownership.autoMark(self.getItem(), sp, Config.INSTANCE.markOnPickup);
    }
}
