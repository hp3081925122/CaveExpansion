package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import com.hp.caveexpansion.entity.TideLife;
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
public final class ForestBossBars {
    // 三套图集共用槽位、长短铭牌和残影位置，地龙在图集下方另有狂暴外框。
    private static final ResourceLocation BROOD = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/broodmother_bar.png");
    private static final ResourceLocation DRAKE = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/starsilver_drake_bar.png");
    private static final ResourceLocation SEA = ResourceLocation.fromNamespaceAndPath(MOD_ID, "textures/gui/ossuary_bar.png");
    private record Style(ResourceLocation atlas, int height, int frameY, int fillY, int textColor) {}
    private static final Style AMETHYST = new Style(BROOD, 102, 13, 45, 0xFFE6AF);
    private static final Style AMBER = new Style(BROOD, 102, 13, 56, 0xFFE6AF);
    private static final Style CRIMSON = new Style(BROOD, 102, 13, 67, 0xFFE6AF);
    private static final Style STARLIGHT = new Style(DRAKE, 134, 13, 45, 0xD2F8FF);
    private static final Style ENRAGED = new Style(DRAKE, 134, 102, 56, 0xFFE6AF);
    private static final Style SWELL = new Style(SEA, 102, 13, 45, 0xE6FFEF);
    private static final Style SURGE = new Style(SEA, 102, 13, 56, 0xF5D7FF);
    private static final Style STORM = new Style(SEA, 102, 13, 67, 0xFFE5B7);
    // 图集坐标。两端各取 63 像素，保留完整的龙角和蛛腿。
    private static final int WIDTH = 273, HEADER = 13, SIDE = 63, BODY = 31, CRYSTAL = 49;
    private static final int GAUGE_X = 36, GAUGE_WIDTH = 201, GAUGE_HEIGHT = 8;
    // 界面坐标。端饰等比缩小，铭牌下沿与上边框重合两像素。
    private static final int END_WIDTH = 45, END_TOP = 9, FRAME_TOP = 10, FRAME_HEIGHT = 22;
    private static final int CRYSTAL_WIDTH = 35;
    private static final int ROW_HEIGHT = FRAME_TOP + FRAME_HEIGHT + 1;
    private static final int INSET = 26, FILL_HEIGHT = 6;
    private static final int HOLD_TICKS = 4, DRAIN_TICKS = 14;
    // 每条原版血条独立计时，离场后再次进入会得到新的血条对象。
    private static final Map<LerpingBossEvent, DamageTrail> TRAILS = new WeakHashMap<>();

    private ForestBossBars() {}

    @SubscribeEvent
    public static void render(CustomizeGuiOverlayEvent.BossEventProgress event) {
        var boss = event.getBossEvent();
        var name = boss.getName();
        // 原版实体显示名携带实体类型，改名或切换语言不会影响识别。
        var hover = name.getStyle().getHoverEvent();
        var info = hover == null ? null : hover.getValue(HoverEvent.Action.SHOW_ENTITY);
        if (info == null) return;
        Style style;
        if (info.type == ForestMobs.STARSILVER_DRAKE.get()) {
            style = switch (boss.getColor()) {
                case YELLOW -> ENRAGED;
                default -> STARLIGHT;
            };
        } else if (info.type == ForestMobs.BROODMOTHER.get()) {
            style = switch (boss.getColor()) {
                case RED -> CRIMSON;
                case YELLOW -> AMBER;
                default -> AMETHYST;
            };
        } else if (info.type == TideLife.NAVIGATOR.get() || info.type == TideLife.LEVIATHAN.get()) {
            style = switch (boss.getColor()) {
                case RED -> STORM;
                case YELLOW -> SURGE;
                default -> SWELL;
            };
        } else return;

        var gui = event.getGuiGraphics();
        var mc = Minecraft.getInstance();
        int center = gui.guiWidth() / 2;
        int y = event.getY() - 10;
        int filled = Mth.clamp(Math.round(boss.getProgress() * GAUGE_WIDTH), 0, GAUGE_WIDTH);
        double now = (double) mc.gui.getGuiTicks() + event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var trail = TRAILS.computeIfAbsent(boss, key -> new DamageTrail());
        trail.update(filled, now);

        event.setCanceled(true);
        event.setIncrement(ROW_HEIGHT);
        int nameWidth = mc.font.width(name);
        boolean wide = nameWidth > 44;
        int panelSource = wide ? 52 : 78;
        int panelWidth = WIDTH - 2 * panelSource;
        RenderSystem.enableBlend();
        var pose = gui.pose();
        pose.pushPose();
        pose.translate(center - WIDTH / 2, y + FRAME_TOP, 0);
        drawFrame(gui, style);
        gui.blit(style.atlas, panelSource, -FRAME_TOP, panelWidth, FRAME_TOP + 2,
                panelSource, wide ? 88 : 0, panelWidth, HEADER, WIDTH, style.height);
        pose.translate(INSET, 3, 0);
        pose.scale((WIDTH - 2 * INSET) / (float) GAUGE_WIDTH, FILL_HEIGHT / (float) GAUGE_HEIGHT, 1);
        drawGauge(gui, style, filled, trail);
        pose.popPose();
        RenderSystem.disableBlend();
        if (nameWidth <= 122) {
            gui.drawCenteredString(mc.font, name, center, y + 4, style.textColor);
        } else {
            String shortName = mc.font.plainSubstrByWidth(name.getString(), 122 - mc.font.width("…")) + "…";
            gui.drawCenteredString(mc.font, shortName, center, y + 4, style.textColor);
        }
    }

    private static void drawFrame(GuiGraphics gui, Style style) {
        int rail = (WIDTH - CRYSTAL_WIDTH) / 2 - END_WIDTH;
        int sourceRail = (WIDTH - CRYSTAL) / 2 - SIDE;
        for (int i = 0; i < 2; i++) {
            int x = i * (WIDTH - END_WIDTH);
            int u = i * (WIDTH - SIDE);
            gui.blit(style.atlas, x, -END_TOP, END_WIDTH, END_TOP, u, 0, SIDE, HEADER, WIDTH, style.height);
            gui.blit(style.atlas, x, 0, END_WIDTH, FRAME_HEIGHT,
                    u, style.frameY, SIDE, BODY, WIDTH, style.height);
            gui.blit(style.atlas, END_WIDTH + i * (rail + CRYSTAL_WIDTH), 0, rail, FRAME_HEIGHT,
                    SIDE + i * (sourceRail + CRYSTAL), style.frameY, sourceRail, BODY, WIDTH, style.height);
        }
        gui.blit(style.atlas, END_WIDTH + rail, 0, CRYSTAL_WIDTH, FRAME_HEIGHT,
                SIDE + sourceRail, style.frameY, CRYSTAL, BODY, WIDTH, style.height);
    }

    private static void drawGauge(GuiGraphics gui, Style style, int filled, DamageTrail trail) {
        int lost = Math.round(trail.edge) - filled;
        if (lost > 0) {
            gui.setColor(1, 1, 1, trail.alpha);
            gui.blit(style.atlas, filled, 0, GAUGE_X + filled, 78, lost, GAUGE_HEIGHT, WIDTH, style.height);
            gui.setColor(1, 1, 1, 1);
        }
        if (filled == 0) return;
        gui.blit(style.atlas, 0, 0, GAUGE_X, style.fillY, filled, GAUGE_HEIGHT, WIDTH, style.height);
        if (filled < GAUGE_WIDTH) {
            gui.blit(style.atlas, filled - 1, 0, 242, style.fillY, 1, GAUGE_HEIGHT, WIDTH, style.height);
        }
    }

    private static final class DamageTrail {
        private int previous = -1;
        private float start, edge, alpha;
        private double drainAt;

        void update(int filled, double now) {
            if (filled > previous) {
                // 初次见到首领或回血时直接对齐，避免把旧残影当成新伤害。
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
