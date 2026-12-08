package dev.lumenmc.ownership.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Reads where the container window is (it moves with the recipe book). */
@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int lumenownership$leftPos();

    @Accessor("topPos")
    int lumenownership$topPos();
}
