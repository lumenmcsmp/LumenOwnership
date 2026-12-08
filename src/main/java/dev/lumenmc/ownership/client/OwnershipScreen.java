package dev.lumenmc.ownership.client;

import dev.lumenmc.ownership.OwnService;
import dev.lumenmc.ownership.Ownership;
import dev.lumenmc.ownership.net.OwnRequest;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/**
 * Small plain screen (no LumenUI classes, so it works with or without the library): one row per eligible item in the
 * inventory with a Mark / Unmark button. The list is rebuilt from the client inventory each time, so it follows what
 * the server confirms.
 */
public class OwnershipScreen extends Screen {
    private static final int ROW = 22;
    private static final int PER_PAGE = 7;
    private static final int WIDTH = 260;

    private final Screen parent;
    private int page;
    private int shownSignature = Integer.MIN_VALUE;
    private final List<Integer> slots = new ArrayList<>();

    public OwnershipScreen(Screen parent) {
        super(Component.translatable("lumenownership.screen.title"));
        this.parent = parent;
    }

    private int left() {
        return (this.width - WIDTH) / 2;
    }

    private int top() {
        return Math.max(24, (this.height - (PER_PAGE * ROW + 60)) / 2) + 14;
    }

    private void collect() {
        slots.clear();
        var inv = this.minecraft.player.getInventory();
        for (int i = 0; i < OwnService.SLOTS; i++) {
            if (Ownership.eligible(inv.getItem(i))) slots.add(i);
        }
        int pages = Math.max(1, (slots.size() + PER_PAGE - 1) / PER_PAGE);
        if (page >= pages) page = pages - 1;
    }

    private int signature() {
        int h = 1;
        var inv = this.minecraft.player.getInventory();
        for (int i = 0; i < OwnService.SLOTS; i++) {
            ItemStack s = inv.getItem(i);
            h = h * 31 + (s.isEmpty() ? 0 : Ownership.owner(s) == null ? 1 : 2) + (Ownership.eligible(s) ? 7 : 0);
        }
        return h * 31 + page;
    }

    @Override
    protected void init() {
        rebuild();
    }

    private void rebuild() {
        this.clearWidgets();
        collect();
        shownSignature = signature();
        int l = left();
        int t = top();
        var inv = this.minecraft.player.getInventory();
        int from = page * PER_PAGE;
        for (int r = 0; r < PER_PAGE && from + r < slots.size(); r++) {
            int slot = slots.get(from + r);
            boolean owned = Ownership.owner(inv.getItem(slot)) != null;
            Component text = Component.translatable(owned ? "lumenownership.screen.unmark" : "lumenownership.screen.mark");
            int action = owned ? OwnRequest.CLEAR : OwnRequest.MARK;
            this.addRenderableWidget(Button.builder(text, b -> LumenOwnershipClient.send(action, slot))
                    .bounds(l + WIDTH - 70, t + r * ROW, 70, 20).build());
        }
        int pages = Math.max(1, (slots.size() + PER_PAGE - 1) / PER_PAGE);
        int by = t + PER_PAGE * ROW + 6;
        Button prev = Button.builder(Component.literal("<"), b -> { page--; rebuild(); }).bounds(l, by, 20, 20).build();
        Button next = Button.builder(Component.literal(">"), b -> { page++; rebuild(); }).bounds(l + 24, by, 20, 20).build();
        prev.active = page > 0;
        next.active = page < pages - 1;
        this.addRenderableWidget(prev);
        this.addRenderableWidget(next);
        this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose())
                .bounds(l + WIDTH - 70, by, 70, 20).build());
    }

    @Override
    public void tick() {
        super.tick();
        if (this.minecraft.player != null && signature() != shownSignature) rebuild();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(g, mouseX, mouseY, partialTick);
        int l = left();
        int t = top();
        g.centeredText(this.font, this.title, this.width / 2, t - 14, 0xFFFFFFFF);
        var inv = this.minecraft.player.getInventory();
        int from = page * PER_PAGE;
        if (slots.isEmpty()) {
            g.centeredText(this.font, Component.translatable("lumenownership.screen.empty"), this.width / 2, t + 20, 0xFFAAAAAA);
        }
        for (int r = 0; r < PER_PAGE && from + r < slots.size(); r++) {
            ItemStack s = inv.getItem(slots.get(from + r));
            int y = t + r * ROW;
            g.item(s, l, y + 2);
            String owner = Ownership.owner(s);
            Component name = s.getHoverName();
            g.text(this.font, name, l + 22, y + 1, 0xFFFFFFFF);
            Component sub = owner == null ? Component.translatable("lumenownership.screen.unowned")
                    : Component.translatable("lumenownership.screen.owned_by", owner);
            g.text(this.font, sub, l + 22, y + 11, owner == null ? 0xFF888888 : 0xFFE6BE50);
        }
        if (!LumenOwnershipClient.serverHasMod()) {
            g.centeredText(this.font, Component.translatable("lumenownership.no_server"), this.width / 2, t + PER_PAGE * ROW + 32, 0xFFD05050);
        }
    }

    @Override
    public void onClose() {
        this.minecraft.setScreenAndShow(parent);
    }
}
