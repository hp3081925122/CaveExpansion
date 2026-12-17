package com.hp.caveexpansion.client;

import com.hp.caveexpansion.StarvineSilver;
import com.hp.caveexpansion.TwinFurnaceMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class TwinFurnaceScreen extends AbstractContainerScreen<TwinFurnaceMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            MOD_ID, "textures/gui/container/starvine_silver_furnace.png");

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(StarvineSilver.FURNACE_MENU.get(), TwinFurnaceScreen::new);
    }

    private TwinFurnaceScreen(TwinFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        titleLabelX = (imageWidth - font.width(title)) / 2;
        inventoryLabelY = 73;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
        int height = (menu.heat() * 20 + 999) / 1000;
        if (height > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + 78, topPos + 45 - height,
                    176, 20 - height, 20, height, 256, 256);
        }
        arrow(graphics, 30, menu.progress(false));
        arrow(graphics, 130, menu.progress(true));
    }

    private void arrow(GuiGraphicsExtractor graphics, int x, int progress) {
        int height = (progress * 16 + 999) / 1000;
        if (height > 0) {
            graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos + x, topPos + 36, 196, 0, 16, height, 256, 256);
        }
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        if (!menu.getCarried().isEmpty() || hoveredSlot != null && hoveredSlot.hasItem()) return;
        Component tip = null;
        if (isHovering(78, 25, 20, 20, mouseX, mouseY)) {
            tip = Component.translatable("gui.caveexpansion.heat", menu.heat() / 10);
        } else if (isHovering(80, 50, 16, 16, mouseX, mouseY)) {
            tip = Component.translatable("gui.caveexpansion.fuel");
        } else {
            for (int x = 30; x <= 130; x += 100) {
                if (isHovering(x, 18, 16, 16, mouseX, mouseY)) tip = Component.translatable("gui.caveexpansion.input");
                if (isHovering(x, 36, 16, 16, mouseX, mouseY)) {
                    tip = Component.translatable("gui.caveexpansion.smelting", menu.progress(x == 130) / 10);
                }
                if (isHovering(x, 54, 16, 16, mouseX, mouseY)) tip = Component.translatable("gui.caveexpansion.output");
            }
        }
        if (tip != null) graphics.setTooltipForNextFrame(font, tip, mouseX, mouseY);
    }
}
