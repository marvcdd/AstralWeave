package com.astralweave.client;

import com.astralweave.AstralWeave;
import com.astralweave.menu.AstralCondenserMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

/**
 * Panel and live energy/progress bars for the Astral Condenser.
 * The 176x190 panel is painted in extractBackground; the bars are drawn in
 * extractLabels while the graphics pose is already translated to the panel.
 */
public class AstralCondenserScreen extends AbstractContainerScreen<AstralCondenserMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
            AstralWeave.MODID, "textures/gui/container/astral_condenser.png");

    private static final int BAR_BORDER = 0xFF2A2144;
    private static final int BAR_EMPTY = 0xFF130F20;
    private static final int ENERGY_TOP = 0xFF74F7FF;
    private static final int ENERGY_BOTTOM = 0xFF9A6BFF;
    private static final int PROGRESS_COLOR = 0xFFF4D56A;

    public AstralCondenserScreen(AstralCondenserMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 190);
        this.titleLabelX = 8;
        this.titleLabelY = 6;
        this.inventoryLabelX = 8;
        this.inventoryLabelY = 86;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, this.leftPos, this.topPos,
                0.0F, 0.0F, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);

        // Vertical starlight buffer, x=10..18, y=24..78.
        final int energyX = 10;
        final int energyY = 24;
        final int energyW = 8;
        final int energyH = 54;
        graphics.fill(energyX - 1, energyY - 1, energyX + energyW + 1, energyY + energyH + 1, BAR_BORDER);
        graphics.fill(energyX, energyY, energyX + energyW, energyY + energyH, BAR_EMPTY);
        int energyFill = Math.round(energyH * Math.clamp(this.menu.getEnergy(), 0, this.menu.getMaxEnergy())
                / (float) this.menu.getMaxEnergy());
        if (energyFill > 0) {
            graphics.fillGradient(energyX, energyY + energyH - energyFill, energyX + energyW, energyY + energyH,
                    ENERGY_TOP, ENERGY_BOTTOM);
        }

        // Horizontal weaving progress, x=82..120, y=49..55.
        final int progressX = 83;
        final int progressY = 49;
        final int progressW = 36;
        final int progressH = 6;
        graphics.fill(progressX - 1, progressY - 1, progressX + progressW + 1, progressY + progressH + 1, BAR_BORDER);
        graphics.fill(progressX, progressY, progressX + progressW, progressY + progressH, BAR_EMPTY);
        int progressFill = Math.round(progressW * Math.clamp(this.menu.getProgress(), 0, this.menu.getMaxProgress())
                / (float) this.menu.getMaxProgress());
        if (progressFill > 0) {
            graphics.fill(progressX, progressY, progressX + progressFill, progressY + progressH, PROGRESS_COLOR);
        }

        // Compact numeric readout under the energy buffer.
        String energyText = this.menu.getEnergy() + "/" + this.menu.getMaxEnergy();
        graphics.text(this.font, energyText, 8, 81, 0xFFB9D7FF, false);
    }
}
