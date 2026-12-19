package com.sacredarts.client;

import com.sacredarts.advancement.Stage;
import com.sacredarts.core.model.PathRegistry;
import com.sacredarts.data.IronBody;
import com.sacredarts.path.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;

/**
 * Side-of-screen Core orb HUD (replaces the old madra bar + numbers).
 * - Foundation: wispy and diffuse as it grows; blue outline at max Foundation level.
 * - Copper: shrinks and becomes more defined.
 * - Iron+: condenses down again with a crisp shell.
 * - Liquid inside glows in the color of the artist's Path (pale when Pure).
 */
public class MadraOverlay {
    public static final IGuiOverlay HUD = (gui, g, partialTick, width, height) -> {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || !ClientData.enrolled) return;

        Stage stage = Stage.byId(ClientData.stageId);
        int cx = width - 44;
        int cy = height - 48;
        long time = mc.level != null ? mc.level.getGameTime() : 0;

        renderCoreOrb(mc, g, cx, cy, stage, time);
    };

    private static void renderCoreOrb(Minecraft mc, GuiGraphics g, int cx, int cy, Stage stage, long time) {
        int baseRadius;
        if (stage == Stage.FOUNDATION) {
            int grown = 17 + (int) Math.min(6, Math.max(0, (ClientData.maxMadra - 20.0) * 0.3));
            baseRadius = (int) Mth.lerp(ClientData.ritualProgress, grown, 15f);
        } else if (stage == Stage.COPPER) {
            baseRadius = (int) Mth.lerp(ClientData.ritualProgress, 15f, 12f);
        } else {
            baseRadius = 12;
        }

        int[] colors = liquidColors();
        int liquidMain = colors[0];
        int liquidBright = colors[1];
        int shellColor = colors[2];

        boolean atFoundationMax = stage == Stage.FOUNDATION && ClientData.level >= ClientData.stageMaxLevel;
        boolean atIronCondenseReady = stage == Stage.IRON
                && ClientData.level >= ClientData.stageMaxLevel
                && !IronBody.BASIC.getId().equals(ClientData.ironBodyId);
        boolean wispy = stage == Stage.FOUNDATION && ClientData.ritualProgress < 0.7f;

        // Wispy outer halo at Foundation (fades as the core condenses).
        if (wispy) {
            int haloAlpha = (int) (42 * (1.0f - ClientData.ritualProgress));
            drawFilledCircle(g, cx, cy, baseRadius + 5, (haloAlpha << 24) | (liquidMain & 0xFFFFFF));
            drawFilledCircle(g, cx, cy, baseRadius + 2, ((haloAlpha + 28) << 24) | (liquidBright & 0xFFFFFF));
            for (int i = 0; i < 6; i++) {
                double ang = time * 0.04 + i * (Math.PI / 3.0);
                int wx = cx + (int) Math.round(Math.cos(ang) * (baseRadius + 4));
                int wy = cy + (int) Math.round(Math.sin(ang) * (baseRadius + 4));
                g.fill(wx - 1, wy - 1, wx + 1, wy + 1, 0x80E0F2FE);
            }
        }

        // Core interior backdrop.
        drawFilledCircle(g, cx, cy, baseRadius, 0xCC0A0D18);

        // Glowing liquid inside showing core fullness.
        double pct = ClientData.maxMadra <= 0 ? 0.0 : Mth.clamp(ClientData.madra / ClientData.maxMadra, 0.0, 1.0);
        int innerR = Math.max(2, baseRadius - 1);
        for (int dy = -innerR; dy <= innerR; dy++) {
            int halfW = (int) Math.sqrt(innerR * innerR - dy * dy);
            if (halfW <= 0) continue;
            // Normalized height from bottom (0.0) to top (1.0).
            double rowFromBottom = (double) (innerR - dy) / (2.0 * innerR);
            double wave = (pct > 0.02 && pct < 0.98)
                    ? Math.sin(time * 0.16 + dy * 0.5) * 0.025 : 0.0;
            if (rowFromBottom <= pct + wave) {
                boolean meniscus = Math.abs(rowFromBottom - (pct + wave)) < 0.09;
                int fillCol = meniscus ? liquidBright : liquidMain;
                if (ClientData.cycling && (time / 4) % 2 == 0 && meniscus) {
                    fillCol = 0xFFFFFFFF;
                }
                g.fill(cx - halfW, cy + dy, cx + halfW + 1, cy + dy + 1, fillCol);
                // Inner core glow highlight.
                int coreW = Math.max(0, halfW / 2 - Math.abs(dy) / 3);
                if (coreW > 0 && !meniscus) {
                    g.fill(cx - coreW, cy + dy, cx + coreW, cy + dy + 1, (0x55 << 24) | (liquidBright & 0xFFFFFF));
                }
            }
        }

        // Core shell / outline.
        if (atFoundationMax) {
            int pulse = ((time / 6) % 2 == 0) ? 0xFF38BDF8 : 0xFF60A5FA;
            drawCircleOutline(g, cx, cy, baseRadius + 1, pulse);
            drawCircleOutline(g, cx, cy, baseRadius, 0xCC93C5FD);
        } else if (atIronCondenseReady) {
            int pulse = ((time / 6) % 2 == 0) ? 0xFF22C55E : 0xFF4ADE80;
            drawCircleOutline(g, cx, cy, baseRadius + 1, pulse);
            drawCircleOutline(g, cx, cy, baseRadius, 0xCC86EFAC);
        } else if (stage == Stage.FOUNDATION) {
            drawCircleOutline(g, cx, cy, baseRadius, 0x66CBD5E1);
        } else if (stage == Stage.COPPER) {
            drawCircleOutline(g, cx, cy, baseRadius, shellColor);
        } else {
            drawCircleOutline(g, cx, cy, baseRadius + 1, (0x88 << 24) | (liquidBright & 0xFFFFFF));
            drawCircleOutline(g, cx, cy, baseRadius, shellColor);
        }

        // Spiraling core hint once Jade is reached.
        if (ClientData.spiralingCore) {
            for (int i = 0; i < 3; i++) {
                double ang = time * 0.14 + i * (Math.PI * 2.0 / 3.0);
                int sx = cx + (int) Math.round(Math.cos(ang) * (innerR - 2));
                int sy = cy + (int) Math.round(Math.sin(ang) * (innerR - 2));
                g.fill(sx, sy, sx + 1, sy + 1, 0xCCECFDF5);
            }
        }

        // Stage & Path label above the orb (no madra numbers).
        String stageName = stage.getDisplayName().getString();
        String pathName = displayPathName();
        String topLabel = stageName;
        int labelY = cy - baseRadius - 22;
        g.drawCenteredString(mc.font, topLabel, cx, labelY, 0xE2E8F0);
        g.drawCenteredString(mc.font, pathName, cx, labelY + 10, liquidBright);

        // Vital aura thin gold bar under the orb once on a Path (or holding aura).
        if (ClientData.hasPath || ClientData.aura > 0) {
            int barW = 48;
            int bx = cx - barW / 2;
            int by = cy + baseRadius + 6;
            g.fill(bx - 1, by - 1, bx + barW + 1, by + 3, 0xFF0B0B18);
            float aPct = (float) Math.min(1.0, ClientData.aura / 100.0);
            g.fill(bx, by, bx + (int) (barW * aPct), by + 2, 0xFFF59E0B);
        }

        // Progress bar during Iron -> Jade spiral or self-compression past empty.
        float activeProgress = ClientData.ironToJadeProgress > 0
                ? ClientData.ironToJadeProgress : ClientData.compressProgress;
        if (activeProgress > 0) {
            int barW = 48;
            int bx = cx - barW / 2;
            int by = cy + baseRadius + 12;
            int barColor = ClientData.ironToJadeProgress > 0 ? 0xFF4ADE80 : 0xFF38BDF8;
            g.fill(bx - 1, by - 1, bx + barW + 1, by + 3, 0xFF0B0B18);
            g.fill(bx, by, bx + (int) (barW * Mth.clamp(activeProgress, 0f, 1f)), by + 2, barColor);
        }
    }

    private static String displayPathName() {
        if (!ClientData.hasPath) return "Pure";
        if (ClientData.corePathId != null && !ClientData.corePathId.isEmpty()) {
            com.sacredarts.core.model.Path cp = PathRegistry.byId(ClientData.corePathId);
            if (cp != null) return cp.getName().replace("Path of the ", "").replace("Path of ", "");
        }
        return Path.byId(ClientData.pathId).getDisplayName().getString();
    }

    private static int[] liquidColors() {
        if (!ClientData.hasPath) {
            return new int[]{0xCCBFE6FF, 0xFFF0F9FF, 0xAAE2E8F0};
        }
        return switch (Path.byId(ClientData.pathId)) {
            case BLACK_FLAME -> new int[]{0xFFEA580C, 0xFFFB923C, 0xFF7C2D12};
            case TWIN_STARS -> new int[]{0xFF3B82F6, 0xFF93C5FD, 0xFFBFDBFE};
            case ENDLESS_SWORD -> new int[]{0xFF94A3B8, 0xFFF1F5F9, 0xFFE2E8F0};
            case HOLLOW_KING -> new int[]{0xFF8B5CF6, 0xFFDDD6FE, 0xFFC4B5FD};
            case WHITE_FOX -> new int[]{0xFFEC4899, 0xFFFBCFE8, 0xFFFDE68A};
            case SANDVIPER -> new int[]{0xFF16A34A, 0xFF4ADE80, 0xFF86EFAC};
        };
    }

    private static void drawFilledCircle(GuiGraphics g, int cx, int cy, int r, int color) {
        for (int dy = -r; dy <= r; dy++) {
            int dx = (int) Math.sqrt(r * r - dy * dy);
            g.fill(cx - dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
        }
    }

    private static void drawCircleOutline(GuiGraphics g, int cx, int cy, int r, int color) {
        int r2Min = (r - 1) * (r - 1);
        int r2Max = r * r;
        for (int dy = -r; dy <= r; dy++) {
            for (int dx = -r; dx <= r; dx++) {
                int d2 = dx * dx + dy * dy;
                if (d2 >= r2Min && d2 <= r2Max) {
                    g.fill(cx + dx, cy + dy, cx + dx + 1, cy + dy + 1, color);
                }
            }
        }
    }
}
