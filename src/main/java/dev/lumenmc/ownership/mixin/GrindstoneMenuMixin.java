package dev.lumenmc.ownership.mixin;

import dev.lumenmc.ownership.Ownership;
import net.minecraft.world.inventory.GrindstoneMenu;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Combining two items on the grindstone consumes one of them, mark included: no result while either input is marked. A single item
 * (disenchanting) keeps its data, so it still works.
 */
@Mixin(GrindstoneMenu.class)
public abstract class GrindstoneMenuMixin {
    @Inject(method = "computeResult", at = @At("HEAD"), cancellable = true)
    private void lumenownership$keepMarks(ItemStack top, ItemStack bottom, CallbackInfoReturnable<ItemStack> cir) {
        if (!top.isEmpty() && !bottom.isEmpty() && (Ownership.owner(top) != null || Ownership.owner(bottom) != null)) {
            cir.setReturnValue(ItemStack.EMPTY);
        }
    }
}
