package com.hp.caveexpansion.client;

import com.hp.caveexpansion.entity.ForestMobs;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.CustomizeGuiOverlayEvent;

import static com.hp.caveexpansion.Caveexpansion.MOD_ID;

@EventBusSubscriber(modid = MOD_ID, value = Dist.CLIENT)
public final class ForestBossBars {
    // 两种图集共用槽位、长短铭牌和残影位置，地龙在图集下方另有狂暴外框。
    private static final Identifier BROOD = Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/broodmother_bar.png");
    private static final Identifier DRAKE = Identifier.fromNamespaceAndPath(MOD_ID, "textures/gui/starsilver_drake_bar.png");
    private record Style(Identifier atlas, int height, int frameY, int fillY, int textColor) {}
    private static final Style AMETHYST = new Style(BROOD, 102, 13, 45, 0xFFFFE6AF);
    private static final Style AMBER = new Style(BROOD, 102, 13, 56, 0xFFFFE6AF);
    private static final Style CRIMSON = new Style(BROOD, 102, 13, 67, 0xFFFFE6AF);
    private static final Style STARLIGHT = new Style(DRAKE, 134, 13, 45, 0xFFD2F8FF);
    private static final Style ENRAGED = new Style(DRAKE, 134, 102, 56, 0xFFFFE6AF);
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
        if (!(name.getStyle().getHoverEvent() instanceof HoverEvent.ShowEntity(var info))) return;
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
        var pose = gui.pose();
        pose.pushMatrix();
        pose.translate(center - WIDTH / 2.0F, y + FRAME_TOP);
        drawFrame(gui, style);
        gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, panelSource, -FRAME_TOP,
                panelSource, wide ? 88 : 0, panelWidth, FRAME_TOP + 2, panelWidth, HEADER, WIDTH, style.height);
        pose.translate(INSET, 3);
        pose.scale((WIDTH - 2 * INSET) / (float) GAUGE_WIDTH, FILL_HEIGHT / (float) GAUGE_HEIGHT);
        drawGauge(gui, style, filled, trail);
        pose.popMatrix();
        if (nameWidth <= 122) {
            gui.centeredText(mc.font, name, center, y + 4, style.textColor);
        } else {
            String shortName = mc.font.plainSubstrByWidth(name.getString(), 122 - mc.font.width("…")) + "…";
            gui.centeredText(mc.font, shortName, center, y + 4, style.textColor);
        }
    }

    private static void drawFrame(GuiGraphicsExtractor gui, Style style) {
        int rail = (WIDTH - CRYSTAL_WIDTH) / 2 - END_WIDTH;
        int sourceRail = (WIDTH - CRYSTAL) / 2 - SIDE;
        for (int i = 0; i < 2; i++) {
            int x = i * (WIDTH - END_WIDTH);
            int u = i * (WIDTH - SIDE);
            gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, x, -END_TOP,
                    u, 0, END_WIDTH, END_TOP, SIDE, HEADER, WIDTH, style.height);
            gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, x, 0,
                    u, style.frameY, END_WIDTH, FRAME_HEIGHT, SIDE, BODY, WIDTH, style.height);
            gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, END_WIDTH + i * (rail + CRYSTAL_WIDTH), 0,
                    SIDE + i * (sourceRail + CRYSTAL), style.frameY, rail, FRAME_HEIGHT, sourceRail, BODY, WIDTH, style.height);
        }
        gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, END_WIDTH + rail, 0,
                SIDE + sourceRail, style.frameY, CRYSTAL_WIDTH, FRAME_HEIGHT, CRYSTAL, BODY, WIDTH, style.height);
    }

    private static void drawGauge(GuiGraphicsExtractor gui, Style style, int filled, DamageTrail trail) {
        int lost = Math.round(trail.edge) - filled;
        if (lost > 0) {
            gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, filled, 0,
                    GAUGE_X + filled, 78, lost, GAUGE_HEIGHT, WIDTH, style.height, ARGB.white(trail.alpha));
        }
        if (filled == 0) return;
        gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, 0, 0,
                GAUGE_X, style.fillY, filled, GAUGE_HEIGHT, WIDTH, style.height);
        if (filled < GAUGE_WIDTH) {
            gui.blit(RenderPipelines.GUI_TEXTURED, style.atlas, filled - 1, 0,
                    242, style.fillY, 1, GAUGE_HEIGHT, WIDTH, style.height);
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
