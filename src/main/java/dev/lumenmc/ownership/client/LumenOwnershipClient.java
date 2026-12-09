package dev.lumenmc.ownership.client;

import dev.lumenmc.ownership.LumenOwnership;
import dev.lumenmc.ownership.mixin.AbstractContainerScreenAccessor;
import dev.lumenmc.ownership.net.OwnRequest;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Adds the "Owner" button to the inventory screen; the screen it opens lists eligible items and asks the server. */
public class LumenOwnershipClient implements ClientModInitializer {
    private static final int W = 20;

    @Override
    public void onInitializeClient() {
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!(screen instanceof InventoryScreen)) return;
            Button b = Button.builder(Component.literal("⚑"), x -> client.setScreenAndShow(new OwnershipScreen(screen)))
                    .bounds(0, 0, W, W).build();
            b.setTooltip(Tooltip.create(Component.translatable("lumenownership.button.tip")));
            AbstractContainerScreenAccessor win = (AbstractContainerScreenAccessor) screen;
            UiButtons.addStacked(screen, LumenOwnership.MODID + ":open", "lumenownership.screen_button.open", b,
                    () -> new int[]{Math.max(2, win.lumenownership$leftPos() - W - 2), win.lumenownership$topPos()},
                    () -> new int[]{Math.max(2, win.lumenownership$leftPos() - W - 2), win.lumenownership$topPos() + 4},
                    200);
        });
    }

    public static boolean serverHasMod() {
        return ClientPlayNetworking.canSend(OwnRequest.TYPE);
    }

    public static void send(int action, int slot) {
        if (!serverHasMod()) {
            Minecraft.getInstance().gui.hud.getChat().addClientSystemMessage(Component.translatable("lumenownership.no_server"));
            return;
        }
        ClientPlayNetworking.send(new OwnRequest(action, slot));
    }
}
