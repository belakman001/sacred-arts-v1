package com.sacredarts.client;

import com.sacredarts.aura.AuraType;
import com.sacredarts.item.GuideBook;
import com.sacredarts.path.Path;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;

/**
 * Custom Guide Book GUI screen supporting both wrapped text and embedded
 * images / procedural diagrams (such as core cycling, Path aspects,
 * advancement ladder, and aura color swatches).
 */
public class GuideBookScreen extends Screen {
    private static final int BOOK_W = 264;
    private static final int BOOK_H = 224;

    private final List<PageData> pages = new ArrayList<>();
    private int currentPage = 0;
    private Button prevButton;
    private Button nextButton;

    @FunctionalInterface
    public interface DiagramRenderer {
        void render(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen screen);
    }

    public record PageImage(ResourceLocation texture, int width, int height,
                            int u, int v, int texWidth, int texHeight) {
        public PageImage(ResourceLocation texture, int width, int height) {
            this(texture, width, height, 0, 0, width, height);
        }
    }

    public record PageData(String title, String body,
                           @Nullable PageImage image,
                           @Nullable DiagramRenderer diagram) {}

    public GuideBookScreen() {
        super(Component.literal(GuideBook.TITLE));
        buildPages();
    }

    private void buildPages() {
        String[] raw = GuideBook.getPages();
        for (int i = 0; i < raw.length; i++) {
            String text = raw[i];
            int nl = text.indexOf('\n');
            String title = nl >= 0 ? text.substring(0, nl) : GuideBook.TITLE;
            String body = nl >= 0 ? text.substring(nl + 1) : text;
            DiagramRenderer diagram = diagramForPage(i);
            pages.add(new PageData(title, body, null, diagram));
        }
    }

    @Nullable
    private DiagramRenderer diagramForPage(int index) {
        return switch (index) {
            case 0 -> GuideBookScreen::drawCoreStagesDiagram;
            case 1 -> GuideBookScreen::drawCyclingModesDiagram;
            case 2 -> GuideBookScreen::drawCopperCondenseDiagram;
            case 4 -> GuideBookScreen::drawSixPathsDiagram;
            case 5 -> GuideBookScreen::drawAuraMatchingDiagram;
            case 9 -> GuideBookScreen::drawAdvancementLadderDiagram;
            case 11 -> (g, x, y, w, h, s) -> drawAuraSwatchesDiagram(g, x, y, w, s, 0, 6);
            case 12 -> (g, x, y, w, h, s) -> drawAuraSwatchesDiagram(g, x, y, w, s, 6, 12);
            default -> null;
        };
    }

    @Override
    protected void init() {
        int left = (this.width - BOOK_W) / 2;
        int top = Math.max(8, (this.height - BOOK_H) / 2);
        int bottom = top + BOOK_H;

        prevButton = this.addRenderableWidget(Button.builder(Component.literal("<"), b -> turnPage(-1))
                .bounds(left + 14, bottom - 26, 28, 18)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.sacredarts.done"), b -> this.onClose())
                .bounds(left + BOOK_W / 2 - 30, bottom - 26, 60, 18)
                .build());
        nextButton = this.addRenderableWidget(Button.builder(Component.literal(">"), b -> turnPage(1))
                .bounds(left + BOOK_W - 42, bottom - 26, 28, 18)
                .build());
        updateNavButtons();
    }

    private void turnPage(int delta) {
        int next = Math.max(0, Math.min(pages.size() - 1, currentPage + delta));
        if (next != currentPage) {
            currentPage = next;
            updateNavButtons();
        }
    }

    private void updateNavButtons() {
        if (prevButton != null) prevButton.active = currentPage > 0;
        if (nextButton != null) nextButton.active = currentPage < pages.size() - 1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);

        int left = (this.width - BOOK_W) / 2;
        int top = Math.max(8, (this.height - BOOK_H) / 2);

        // Leather cover + warm parchment page
        g.fill(left - 4, top - 4, left + BOOK_W + 4, top + BOOK_H + 4, 0xFF3E2414);
        g.fill(left - 2, top - 2, left + BOOK_W + 2, top + BOOK_H + 2, 0xFFB8860B);
        g.fill(left, top, left + BOOK_W, top + BOOK_H, 0xFFF3E7C9);
        g.fill(left + 4, top + 4, left + BOOK_W - 4, top + BOOK_H - 4, 0xFFF8EED6);
        g.fill(left + 10, top + 27, left + BOOK_W - 10, top + 28, 0x668C6B43);

        if (!pages.isEmpty()) {
            PageData page = pages.get(currentPage);
            int contentX = left + 16;
            int contentW = BOOK_W - 32;

            // Title & page indicator
            g.drawString(this.font, page.title(), contentX, top + 13, 0x4A2511, false);
            String counter = (currentPage + 1) + " / " + pages.size();
            g.drawString(this.font, counter, left + BOOK_W - 16 - this.font.width(counter), top + 13, 0x7A5A3A, false);

            // Wrapped body text
            int y = top + 34;
            List<FormattedCharSequence> lines = this.font.split(Component.literal(page.body()), contentW);
            for (FormattedCharSequence line : lines) {
                g.drawString(this.font, line, contentX, y, 0x2D1B0E, false);
                y += 10;
            }

            // Optional image / diagram in remaining vertical space above nav bar
            int availTop = y + 8;
            int availBottom = top + BOOK_H - 34;
            int availH = availBottom - availTop;
            if (availH >= 28) {
                if (page.image() != null) {
                    PageImage img = page.image();
                    int drawW = Math.min(contentW, img.width());
                    int drawH = Math.min(availH, img.height());
                    int ix = contentX + (contentW - drawW) / 2;
                    int iy = availTop + (availH - drawH) / 2;
                    g.blit(img.texture(), ix, iy, img.u(), img.v(), drawW, drawH, img.texWidth(), img.texHeight());
                } else if (page.diagram() != null) {
                    g.fill(contentX, availTop, contentX + contentW, availBottom, 0x186E4E2E);
                    g.renderOutline(contentX, availTop, contentW, availBottom - availTop, 0x446E4E2E);
                    page.diagram().render(g, contentX + 6, availTop + 4, contentW - 12, availH - 8, this);
                }
            }
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    // ---- Procedural diagrams ----

    private static void drawCoreStagesDiagram(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen s) {
        int cy = y + h / 2 - 4;
        String[] labels = {"Foundation", "Copper", "Iron", "Jade"};
        int[] radii = {13, 10, 8, 8};
        int[] colors = {0x99BAE6FD, 0xFF38BDF8, 0xFF60A5FA, 0xFFA855F7};
        int step = w / 4;
        for (int i = 0; i < 4; i++) {
            int cx = x + step * i + step / 2;
            drawCircle(g, cx, cy, radii[i], colors[i]);
            if (i == 3) {
                drawCircleOutline(g, cx, cy, 4, 0xFFFFFFFF);
            }
            if (i < 3) {
                int ax = cx + radii[i] + 5;
                g.drawString(s.font, "->", ax, cy - 4, 0x6B4423, false);
            }
            g.drawCenteredString(s.font, labels[i], cx, cy + 16, 0x3B2314);
        }
    }

    private static void drawCyclingModesDiagram(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen s) {
        int cy = y + h / 2 - 4;
        int lx = x + w / 4;
        int rx = x + (3 * w) / 4;

        // Internal cycling: self-contained core
        drawCircle(g, lx, cy, 12, 0xFF38BDF8);
        drawCircleOutline(g, lx, cy, 15, 0xFF0284C7);
        g.drawCenteredString(s.font, "Internal", lx, cy + 18, 0x1E3A5F);
        g.drawCenteredString(s.font, "Own Madra", lx, cy - 4, 0xFFFFFFFF);

        // External cycling: incoming aura motes
        drawCircle(g, rx, cy, 12, 0xFFF59E0B);
        int[] dx = {-20, 20, -16, 16};
        int[] dy = {-8, -8, 8, 8};
        for (int i = 0; i < 4; i++) {
            g.fill(rx + dx[i] - 2, cy + dy[i] - 2, rx + dx[i] + 2, cy + dy[i] + 2, 0xFFEA580C);
        }
        g.drawCenteredString(s.font, "External", rx, cy + 18, 0x7C2D12);
        g.drawCenteredString(s.font, "World Aura", rx, cy - 4, 0xFF3B1A08);
    }

    private static void drawCopperCondenseDiagram(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen s) {
        int cy = y + h / 2 - 4;
        int cx1 = x + w / 4;
        int cx2 = x + (3 * w) / 4;

        drawCircle(g, cx1, cy, 15, 0x88BAE6FD);
        drawCircleOutline(g, cx1, cy, 16, 0xFF38BDF8);
        g.drawCenteredString(s.font, "Lv 5 Blue Ring", cx1, cy + 18, 0x1E3A5F);

        g.drawCenteredString(s.font, "Sneak + Internal", x + w / 2, cy - 10, 0x5C3A1E);
        g.drawCenteredString(s.font, "===>", x + w / 2, cy + 1, 0x5C3A1E);

        drawCircle(g, cx2, cy, 10, 0xFF2563EB);
        drawCircleOutline(g, cx2, cy, 11, 0xFF93C5FD);
        g.drawCenteredString(s.font, "Copper + Regen II", cx2, cy + 18, 0x1E3A5F);
    }

    private static void drawSixPathsDiagram(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen s) {
        Path[] paths = Path.values();
        int[] cols = {0xFFEA580C, 0xFF3B82F6, 0xFF64748B, 0xFF7C3AED, 0xFFEC4899, 0xFF16A34A};
        int cellW = w / 2;
        int rowH = Math.max(12, h / 3);
        for (int i = 0; i < paths.length; i++) {
            int col = i % 2;
            int row = i / 2;
            int px = x + col * cellW;
            int py = y + row * rowH;
            g.fill(px + 2, py + 2, px + 10, py + 10, cols[i]);
            g.drawString(s.font, paths[i].getDisplayName().getString().replace("Path of the ", "").replace("Path of ", ""),
                    px + 14, py + 2, 0x2D1B0E, false);
        }
    }

    private static void drawAuraMatchingDiagram(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen s) {
        int mid = x + w / 2;
        int cy = y + h / 2 - 2;
        g.fill(x + 6, cy - 10, mid - 6, cy + 10, 0x3316A34A);
        g.drawCenteredString(s.font, "Match: Fast + Aura", (x + mid) / 2, cy - 4, 0xFF166534);
        g.fill(mid + 6, cy - 10, x + w - 6, cy + 10, 0x33DC2626);
        g.drawCenteredString(s.font, "Clash: Half + Hurt", (mid + x + w) / 2, cy - 4, 0xFF991B1B);
    }

    private static void drawAdvancementLadderDiagram(GuiGraphics g, int x, int y, int w, int h, GuideBookScreen s) {
        String[] stages = {"Iron", "Jade", "Low", "High", "True"};
        int[] cols = {0xFF64748B, 0xFF10B981, 0xFFF59E0B, 0xFFF97316, 0xFFEAB308};
        int step = w / stages.length;
        int cy = y + h / 2 - 4;
        for (int i = 0; i < stages.length; i++) {
            int cx = x + i * step + step / 2;
            if (i < stages.length - 1) {
                g.fill(cx, cy - 1, cx + step, cy + 1, 0xFF8C6B43);
            }
            drawCircle(g, cx, cy, 8, cols[i]);
            g.drawCenteredString(s.font, stages[i], cx, cy + 12, 0x2D1B0E);
        }
    }

    private static void drawAuraSwatchesDiagram(GuiGraphics g, int x, int y, int w, GuideBookScreen s,
                                                int startIdx, int endIdx) {
        AuraType[] all = AuraType.values();
        int count = Math.min(endIdx, all.length) - startIdx;
        if (count <= 0) return;
        int cellW = w / 2;
        for (int i = 0; i < count; i++) {
            AuraType a = all[startIdx + i];
            int col = i % 2;
            int row = i / 2;
            int sx = x + col * cellW;
            int sy = y + row * 14;
            int color = auraRgb(a);
            g.fill(sx + 2, sy + 1, sx + 12, sy + 11, color);
            g.renderOutline(sx + 2, sy + 1, 10, 10, 0x883B2314);
            g.drawString(s.font, a.getDisplayName().getString(), sx + 16, sy + 2, 0x2D1B0E, false);
        }
    }

    private static int auraRgb(AuraType type) {
        return switch (type) {
            case FIRE -> 0xFFFF590D;
            case WATER -> 0xFF2673FF;
            case EARTH -> 0xFF8C6633;
            case WIND -> 0xFFD9E6F2;
            case LIFE -> 0xFF40E64D;
            case SHADOW -> 0xFF7333B3;
            case SWORD -> 0xFFD9D9E6;
            case BLOOD -> 0xFFB30D1A;
            case FORCE -> 0xFFA666FF;
            case DREAM -> 0xFFFF99D9;
            case LIGHT -> 0xFFFFD94D;
            case DESTRUCTION -> 0xFF590514;
        };
    }

    private static void drawCircle(GuiGraphics g, int cx, int cy, int r, int color) {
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

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 263 || keyCode == 266) { // Left / Page Up
            turnPage(-1);
            return true;
        }
        if (keyCode == 262 || keyCode == 267) { // Right / Page Down
            turnPage(1);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
