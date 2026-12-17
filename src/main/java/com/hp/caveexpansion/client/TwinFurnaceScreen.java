package com.hp.caveexpansion.client;

import com.hp.caveexpansion.StarvineSilver;
import com.hp.caveexpansion.TwinFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@Mod.EventBusSubscriber(modid = MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class TwinFurnaceScreen extends AbstractContainerScreen<TwinFurnaceMenu> {
    private static final ResourceLocation TEXTURE = new ResourceLocation(
            MOD_ID, "textures/gui/container/starvine_silver_furnace.png");

    @SubscribeEvent
    public static void register(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(StarvineSilver.FURNACE_MENU.get(), TwinFurnaceScreen::new));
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
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int height = (menu.heat() * 20 + 999) / 1000;
        if (height > 0) graphics.blit(TEXTURE, leftPos + 78, topPos + 45 - height, 176, 20 - height, 20, height);
        arrow(graphics, 30, menu.progress(false));
        arrow(graphics, 130, menu.progress(true));
    }

    private void arrow(GuiGraphics graphics, int x, int progress) {
        int height = (progress * 16 + 999) / 1000;
        if (height > 0) graphics.blit(TEXTURE, leftPos + x, topPos + 36, 196, 0, 16, height);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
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
        if (tip != null) graphics.renderTooltip(font, tip, mouseX, mouseY);
    }
}
