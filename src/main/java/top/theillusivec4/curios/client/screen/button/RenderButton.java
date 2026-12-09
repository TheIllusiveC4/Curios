/*
 * Copyright (c) 2018-2024 C4
 *
 * This file is part of Curios, a mod made for Minecraft.
 *
 * Curios is free software: you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * Curios is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR PARTICULAR PURPOSE.  See the
 * GNU Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with Curios.  If not, see <https://www.gnu.org/licenses/>.
 *
 */

package top.theillusivec4.curios.client.screen.button;

import javax.annotation.Nonnull;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import top.theillusivec4.curios.api.type.ICurioSlot;
import top.theillusivec4.curios.common.inventory.CurioSlot;

public class RenderButton extends ImageButton implements ICuriosWidget {

  public static final WidgetSprites BUTTON_SPRITES = new WidgetSprites(
      Identifier.withDefaultNamespace("recipe_book/filter_enabled"),
      Identifier.withDefaultNamespace("recipe_book/filter_enabled_highlighted")
  );
  private final Identifier resourceLocation;
  private final int yTexStart;
  private final int xTexStart;
  private final ICurioSlot slot;

  public RenderButton(ICurioSlot slot, int xIn, int yIn, int widthIn, int heightIn, int xTexStartIn,
                      int yTexStartIn, Identifier resourceLocationIn,
                      OnPress onPressIn) {
    super(xIn, yIn, widthIn, heightIn, BUTTON_SPRITES, onPressIn);
    this.resourceLocation = resourceLocationIn;
    this.yTexStart = yTexStartIn;
    this.xTexStart = xTexStartIn;
    this.slot = slot;
    this.setTooltip(Tooltip.create(Component.translatable("gui.curios.toggle")));
  }

  @Override
  public void extractContents(@Nonnull GuiGraphicsExtractor guiGraphics) {
    int j = this.xTexStart;

    if (!this.slot.isCurioRendering()) {
      j += 8;
    }
    guiGraphics.blit(GuiPipeline.TEXTURED, this.resourceLocation, this.getX(), this.getY(),
        (float) j, (float) this.yTexStart, this.width, this.height, 256, 256);
  }
}
