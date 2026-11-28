package com.sacredarts.client;

import com.sacredarts.data.IronBody;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Legacy Iron Body screen stub (Iron Bodies are now earned through forging in v0.15.0). */
public class IronBodyScreen extends Screen {
    protected IronBodyScreen() {
        super(Component.translatable("screen.sacredarts.iron_body"));
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(g);
        g.drawCenteredString(this.font, IronBody.BASIC.getDisplayName(), this.width / 2, this.height / 2, 0xFFFFFF);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
