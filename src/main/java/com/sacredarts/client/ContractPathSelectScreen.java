package com.sacredarts.client;

import com.sacredarts.network.ModNetwork;
import com.sacredarts.network.OpenContractPathPacket;
import com.sacredarts.network.SelectContractPathPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;

/**
 * TBD (Kaleb to decide): minimal placeholder Path selection screen when a pathless
 * artist bonds a sacred beast whose aura is shared by multiple Paths.
 */
public class ContractPathSelectScreen extends Screen {
    private final OpenContractPathPacket info;

    public ContractPathSelectScreen(OpenContractPathPacket info) {
        super(Component.literal("Choose Contract Path"));
        this.info = info;
    }

    @Override
    protected void init() {
        int cx = this.width / 2;
        int startY = this.height / 2 - (info.getCandidateIds().size() * 16);
        for (int i = 0; i < info.getCandidateIds().size(); i++) {
            final String pathId = info.getCandidateIds().get(i);
            final String pathName = info.getCandidateNames().get(i);
            this.addRenderableWidget(Button.builder(Component.literal(pathName), btn -> {
                                ModNetwork.CHANNEL.sendToServer(new SelectContractPathPacket(
                                        pathId, info.getBeastSpecies(), info.getAuraId(),
                                        info.getBeastStageId(), info.getBeastUuid()));
                                Minecraft.getInstance().getSoundManager().play(
                                        SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                                this.minecraft.setScreen(null);
                            })
                            .bounds(cx - 100, startY + i * 32, 200, 24)
                            .build());
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, this.title, this.width / 2, this.height / 2 - 70, 0xFFFFFF);
        g.drawCenteredString(this.font,
                Component.literal(info.getBeastSpecies() + " (" + info.getAuraId() + " aura) matches multiple Paths:"),
                this.width / 2, this.height / 2 - 56, 0xAAAAAA);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
