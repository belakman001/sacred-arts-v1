package com.sacredarts.client;

import com.sacredarts.advancement.Stage;
import com.sacredarts.data.IronBody;
import com.sacredarts.path.Path;
import com.sacredarts.technique.Technique;
import com.sacredarts.technique.Techniques;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;

import java.util.List;

/**
 * K menu, toggled with K. Two tabs:
 * Stats — Path, stage, level progression, Iron Body / forging, advancement progress.
 * Techniques — every technique with its key, cost and description.
 */
public class StatsScreen extends Screen {
    private int tab = 0;

    protected StatsScreen() {
        super(Component.translatable("screen.sacredarts.stats"));
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        this.addRenderableWidget(Button.builder(Component.translatable("screen.sacredarts.tab_stats"),
                        b -> tab = 0)
                .bounds(cx - 105, 44, 100, 20)
                .build());
        this.addRenderableWidget(Button.builder(Component.translatable("screen.sacredarts.tab_techniques"),
                        b -> tab = 1)
                .bounds(cx + 5, 44, 100, 20)
                .build());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        int cx = this.width / 2;
        g.drawCenteredString(this.font, this.title, cx, 24, 0xFFFFFF);
        if (tab == 0) {
            renderStatsTab(g, cx);
        } else {
            renderTechniquesTab(g, cx);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    private void renderStatsTab(GuiGraphics g, int cx) {
        int x = cx - 160;
        int y = 76;
        Stage stage = Stage.byId(ClientData.stageId);

        String pathText = ClientData.hasPath
                ? Path.byId(ClientData.pathId).getDisplayName().getString()
                + " §7(" + Path.byId(ClientData.pathId).getAspects().getString() + ")"
                : label("stats.sacredarts.pure_path");
        y = line(g, x, y, label("stats.sacredarts.path") + ": " + pathText);
        y = line(g, x, y, label("stats.sacredarts.stage") + ": " + stage.getDisplayName().getString());
        y += 2;

        // Level with XP progress bar.
        String levelLine = label("stats.sacredarts.level") + ": " + ClientData.level
                + " / " + ClientData.stageMaxLevel;
        y = line(g, x, y, levelLine);
        int barW = 200, barH = 6;
        g.fill(x, y, x + barW, y + barH, 0xFF0B0B18);
        float pct = ClientData.xpForNext <= 0 ? 0
                : Math.min(1f, (float) ClientData.levelXp / ClientData.xpForNext);
        g.fill(x, y, x + (int) (barW * pct), y + barH, 0xFFA855F7);
        String xpNums = ClientData.levelXp + " / " + ClientData.xpForNext + " XP";
        g.drawString(this.font, xpNums, x + barW + 6, y - 2, 0xA855F7, false);
        y += 14;

        y = line(g, x, y, label("stats.sacredarts.madra") + ": "
                + (int) ClientData.madra + " / " + (int) ClientData.maxMadra);
        y = line(g, x, y, label("stats.sacredarts.aura") + ": "
                + (int) ClientData.aura + " / 100");
        y = line(g, x, y, label("stats.sacredarts.mastery") + ": " + ClientData.mastery
                + "    " + label("stats.sacredarts.kills") + ": " + ClientData.kills);
        IronBody body = IronBody.byId(ClientData.ironBodyId);
        y = line(g, x, y, label("stats.sacredarts.iron_body") + ": " + body.getDisplayName().getString());
        if (body != IronBody.NONE) {
            for (FormattedCharSequence seq : this.font.split(body.getDescription(), 320)) {
                g.drawString(this.font, seq, x + 8, y, 0x94A3B8, false);
                y += 10;
            }
        }
        y = line(g, x, y, label("stats.sacredarts.goldsign") + ": "
                + label(ClientData.goldsign ? "stats.sacredarts.yes" : "stats.sacredarts.no"));
        if (ClientData.hasContract) {
            y = line(g, x, y, "Contract: " + ClientData.contractBeastSpecies);
        }
        if (stage.atLeast(Stage.COPPER)) {
            y = line(g, x, y, label("stats.sacredarts.copper_sight") + ": "
                    + label(ClientData.copperSightEnabled ? "stats.sacredarts.yes" : "stats.sacredarts.no")
                    + " §7(" + KeyBindings.COPPER_SIGHT.getTranslatedKeyMessage().getString() + ")");
        }
        if (stage.atLeast(Stage.JADE)) {
            y = line(g, x, y, label("stats.sacredarts.jade_sense") + ": "
                    + label(ClientData.jadeSenseEnabled ? "stats.sacredarts.yes" : "stats.sacredarts.no")
                    + " §7(" + KeyBindings.JADE_SENSE.getTranslatedKeyMessage().getString() + ")");
        }
        y += 6;

        y = line(g, x, y, "§l" + label("stats.sacredarts.to_advance"));
        String hint = advancementHint(stage, body);
        for (FormattedCharSequence seq : this.font.split(Component.literal("§7" + hint), 320)) {
            g.drawString(this.font, seq, x, y, 0xAAAAAA, false);
            y += 11;
        }
    }

    private String advancementHint(Stage stage, IronBody body) {
        return switch (stage) {
            case FOUNDATION -> ClientData.level < ClientData.stageMaxLevel
                    ? label("advancement.sacredarts.foundation.level")
                    + " (" + ClientData.level + "/" + ClientData.stageMaxLevel + ")"
                    : label("advancement.sacredarts.foundation.ritual");
            case COPPER -> {
                if (ClientData.level < ClientData.stageMaxLevel) {
                    yield label("advancement.sacredarts.copper.level")
                            + " (" + ClientData.level + "/" + ClientData.stageMaxLevel + ")";
                }
                yield label("advancement.sacredarts.copper.forge")
                        + " [Arrows " + ClientData.raindropDodges + "/15"
                        + ", Carrots " + ClientData.skyhunterCarrots + "/5"
                        + ", Iron " + ClientData.mountainrootMined + "/15]";
            }
            case IRON -> {
                String base = label("advancement.sacredarts.iron.hint");
                if (body == IronBody.BASIC) {
                    yield base + " — " + label("advancement.sacredarts.iron.purge_hint");
                }
                yield base;
            }
            case JADE -> label("advancement.sacredarts.jade.hint")
                    + " (" + ClientData.mastery + "/50, " + (int) ClientData.cycledTotal + "/5000"
                    + (ClientData.hasPath ? "" : ", Path required") + ")";
            case LOWGOLD -> label("advancement.sacredarts.lowgold.hint") + " (" + ClientData.mastery + "/100)";
            case HIGHGOLD -> label("advancement.sacredarts.highgold.hint") + " (" + ClientData.mastery + "/150)";
            case TRUEGOLD -> body == IronBody.BASIC
                    ? label("advancement.sacredarts.basic_cap")
                    : label("advancement.sacredarts.truegold.hint");
            default -> "";
        };
    }

    private void renderTechniquesTab(GuiGraphics g, int cx) {
        int x = cx - 160;
        int y = 76;
        if (!ClientData.hasPath) {
            y = line(g, x, y, "§l" + label("stats.sacredarts.techniques"));
            y += 6;
            for (FormattedCharSequence seq : this.font.split(
                    Component.translatable("message.sacredarts.no_path_yet"), 320)) {
                g.drawString(this.font, seq, x, y, 0xCBD5E1, false);
                y += 11;
            }
            return;
        }
        Path path = Path.byId(ClientData.pathId);
        y = line(g, x, y, "§l" + label("stats.sacredarts.techniques") + " — "
                + path.getDisplayName().getString());
        y += 4;

        List<Technique> techs = Techniques.forPath(path);
        for (int i = 0; i < techs.size(); i++) {
            Technique t = techs.get(i);
            y = techniqueEntry(g, x, y, keyName(i), t);
            y += 4;
        }
        Technique ult = Techniques.ultimateFor(path);
        techniqueEntry(g, x, y, "Sneak+" + keyName(3), ult);
    }

    private int techniqueEntry(GuiGraphics g, int x, int y, String key, Technique t) {
        y = line(g, x, y, "§e[" + key + "]§f " + t.getDisplayName().getString()
                + " §7(" + t.getMadraCost() + " " + label("stats.sacredarts.madra_unit") + ")");
        for (FormattedCharSequence seq : this.font.split(t.getDescription(), 320)) {
            g.drawString(this.font, seq, x + 12, y, 0xAAAAAA, false);
            y += 11;
        }
        return y;
    }

    private int line(GuiGraphics g, int x, int y, String text) {
        g.drawString(this.font, text, x, y, 0xE0E0E0, false);
        return y + 13;
    }

    private String label(String key) {
        return Component.translatable(key).getString();
    }

    private String keyName(int slot) {
        return switch (slot) {
            case 0 -> KeyBindings.TECH_1.getTranslatedKeyMessage().getString();
            case 1 -> KeyBindings.TECH_2.getTranslatedKeyMessage().getString();
            case 2 -> KeyBindings.TECH_3.getTranslatedKeyMessage().getString();
            default -> KeyBindings.TECH_4.getTranslatedKeyMessage().getString();
        };
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (KeyBindings.MENU.matches(keyCode, scanCode)) {
            this.onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
