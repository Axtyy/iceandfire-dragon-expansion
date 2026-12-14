package com.iafexpansion.client;

import com.iafexpansion.IafExpansion;
import com.iafexpansion.block.ElementForgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import org.jetbrains.annotations.NotNull;

/** Same layout as Ice and Fire's dragonforge screen, with a recolored background. */
public class ElementForgeScreen extends AbstractContainerScreen<ElementForgeMenu> {
    private final ResourceLocation texture;

    public ElementForgeScreen(ElementForgeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.texture = new ResourceLocation(IafExpansion.MODID, "textures/gui/" + menu.element.id() + "_dragonforge.png");
    }

    @Override
    public void render(@NotNull GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderLabels(@NotNull GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.imageWidth / 2 - this.font.width(this.title) / 2, 6, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle, 8, this.imageHeight - 94, 0x404040, false);
        if (!this.menu.isHeated()) {
            Component hint = Component.translatable("gui.iafexpansion.forge_needs_breath");
            graphics.drawString(this.font, hint, this.imageWidth / 2 - this.font.width(hint) / 2, 64, 0x8B0000, false);
        }
    }

    @Override
    protected void renderBg(@NotNull GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int x = (this.width - this.imageWidth) / 2;
        int y = (this.height - this.imageHeight) / 2;
        graphics.blit(this.texture, x, y, 0, 0, this.imageWidth, this.imageHeight);
        int progress = this.menu.cookProgress(126);
        graphics.blit(this.texture, x + 12, y + 23, 0, 166, progress, 38);
    }
}
