package dev.lumenmc.ownership.mixin;

import dev.lumenmc.ownership.Config;
import dev.lumenmc.ownership.Ownership;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Item.class)
public abstract class ItemMixin {
    /** Shift-click crafting: the menu calls this on the real result stack right before moving it into the inventory. */
    @Inject(method = "onCraftedBy(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/player/Player;)V", at = @At("HEAD"))
    private void lumenownership$mark(ItemStack stack, Player player, CallbackInfo ci) {
        if (player instanceof ServerPlayer sp) Ownership.autoMark(stack, sp, Config.INSTANCE.markOnCraft);
    }
}
