package dev.lumenmc.ownership.mixin;

import dev.lumenmc.ownership.Config;
import dev.lumenmc.ownership.Ownership;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ResultSlot;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ResultSlot.class)
public abstract class ResultSlotMixin {
    /** Normal click on the result: the stack handed over is the one that ends up in the cursor. */
    @Inject(method = "onTake", at = @At("HEAD"))
    private void lumenownership$mark(Player player, ItemStack stack, CallbackInfo ci) {
        if (player instanceof ServerPlayer sp) Ownership.autoMark(stack, sp, Config.INSTANCE.markOnCraft);
    }
}
