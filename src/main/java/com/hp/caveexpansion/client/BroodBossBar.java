package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class BroodBossBar {
    private static final ResourceLocation ATLAS = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/broodmother_bar.png");
    private static final int WIDTH = 273, HEIGHT = 44, ATLAS_HEIGHT = 102;
    private static final int GAUGE_X = 36, GAUGE_Y = 17, GAUGE_WIDTH = 201, GAUGE_HEIGHT = 8;
    private static final int HOLD_TICKS = 4, DRAIN_TICKS = 14;
    // 每条原版血条独立计时，离场后再次进入会得到新的血条对象。
    private static final Map<LerpingBossEvent, DamageTrail> TRAILS = new WeakHashMap<>();

    private BroodBossBar() {}

    @SubscribeEvent
    public static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var boss = event.getBossEvent();
        var name = boss.getName();
        // 原版实体显示名携带实体类型，改名或切换语言不会影响识别。
        var hover = name.getStyle().getHoverEvent();
        var info = hover == null ? null : hover.getValue(HoverEvent.Action.SHOW_ENTITY);
        if (info == null || info.type != ForestMobs.BROODMOTHER.get()) return;

        var gui = event.getGuiGraphics();
        var mc = Minecraft.getInstance();
        int center = gui.guiWidth() / 2;
        int x = center - WIDTH / 2, y = event.getY() - 6;
        int filled = Mth.clamp(Math.round(boss.getProgress() * GAUGE_WIDTH), 0, GAUGE_WIDTH);
        int row = switch (boss.getColor()) {
            case RED -> 67;
            case YELLOW -> 56;
            default -> 45;
        };
        double now = (double) mc.gui.getGuiTicks() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var trail = TRAILS.computeIfAbsent(boss, key -> new DamageTrail());
        trail.update(filled, now);

        event.setCanceled(true);
        event.setIncrement(HEIGHT + 3);
        int nameWidth = mc.font.width(name);
        RenderSystem.enableBlend();
        gui.blit(ATLAS, x, y, 0, nameWidth > 44 ? 88 : 0, WIDTH, 13, WIDTH, ATLAS_HEIGHT);
        gui.blit(ATLAS, x, y + 13, 0, 13, WIDTH, HEIGHT - 13, WIDTH, ATLAS_HEIGHT);
        drawGauge(gui, x + GAUGE_X, y + GAUGE_Y, row, filled, trail);
        RenderSystem.disableBlend();
        if (nameWidth <= 122) {
            gui.drawCenteredString(mc.font, name, center, y + 5, 0xFFE6AF);
        } else {
            String shortName = mc.font.plainSubstrByWidth(name.getString(), 112) + "…";
            gui.drawCenteredString(mc.font, shortName, center, y + 5, 0xFFE6AF);
        }
    }

    private static void drawGauge(GuiGraphics gui, int x, int y, int row, int filled, DamageTrail trail) {
        int lost = Math.round(trail.edge) - filled;
        if (lost > 0) {
            gui.setColor(1, 1, 1, trail.alpha);
            gui.blit(ATLAS, x + filled, y, GAUGE_X + filled, 78, lost, GAUGE_HEIGHT, WIDTH, ATLAS_HEIGHT);
            gui.setColor(1, 1, 1, 1);
        }
        if (filled == 0) return;
        gui.blit(ATLAS, x, y, GAUGE_X, row, filled, GAUGE_HEIGHT, WIDTH, ATLAS_HEIGHT);
        if (filled < GAUGE_WIDTH) {
            gui.blit(ATLAS, x + filled - 1, y, 242, row, 1, GAUGE_HEIGHT, WIDTH, ATLAS_HEIGHT);
        }
    }

    private static final class DamageTrail {
        private int previous = -1;
        private float start, edge, alpha;
        private double drainAt;

        void update(int filled, double now) {
            if (filled > previous) {
                // 初次见到巢母或回血时直接对齐，避免把旧残影当成新伤害。
                start = filled;
            } else if (filled < previous) {
                // 连击从上一帧仍可见的末端续接，不能跳回上一次受击前的血量。
                start = edge;
                drainAt = now + HOLD_TICKS;
            }
            previous = filled;
            float t = (float) Mth.clamp((now - drainAt) / DRAIN_TICKS, 0, 1);
            edge = Mth.lerp(t * t * (3 - 2 * t), start, filled);
            alpha = 1 - t * t;
        }
    }
}
