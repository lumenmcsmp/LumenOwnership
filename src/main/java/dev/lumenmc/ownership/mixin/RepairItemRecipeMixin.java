package dev.lumenmc.ownership.mixin;

import dev.lumenmc.ownership.Ownership;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RepairItemRecipe;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Grid repair builds a brand new item, so it would erase the owner mark (also somebody else's). The repair recipe does not match while an
 * input is marked: nothing is offered in the crafting table, the 2x2 grid or the crafter, and nothing is consumed. Only this recipe is
 * touched, so recipes that keep the item's data (and other mods' recipe lookup mixins) behave as before.
 */
@Mixin(RepairItemRecipe.class)
public abstract class RepairItemRecipeMixin {
    @Inject(method = "matches(Lnet/minecraft/world/item/crafting/CraftingInput;Lnet/minecraft/world/level/Level;)Z",
            at = @At("HEAD"), cancellable = true)
    private void lumenownership$keepMarks(CraftingInput input, Level level, CallbackInfoReturnable<Boolean> cir) {
        for (int i = 0; i < input.size(); i++) {
            if (Ownership.owner(input.getItem(i)) != null) {
                cir.setReturnValue(false);
                return;
            }
        }
    }
}
