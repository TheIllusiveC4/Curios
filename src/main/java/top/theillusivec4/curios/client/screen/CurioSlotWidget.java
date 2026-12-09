package top.theillusivec4.curios.client.screen;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.resources.Identifier;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.client.ICurioSlotWidget;
import top.theillusivec4.curios.api.type.ICurioSlot;

public class CurioSlotWidget extends SlotWidget implements ICurioSlotWidget {

  private final ICurioSlot curioSlot;
  private final int containerWidth;
  private final Font font;

  private @Nullable ItemStack overrideItemStack;
  private @Nullable String overrideItemCount;

  public CurioSlotWidget(ICurioSlot curioSlot, Slot slot, Minecraft minecraft,
                         int containerWidth, int leftPos, int topPos) {
    super(slot, minecraft, containerWidth, leftPos, topPos,
        ICurioSlotWidget.defaultTooltip(minecraft));
    this.curioSlot = curioSlot;
    this.containerWidth = containerWidth;
    this.font = this.minecraft.font;
  }

  @Override
  public ICurioSlot getCurioSlot() {
    return this.curioSlot;
  }

  @Override
  public void overrideItemToRender(@Nullable ItemStack overrideItemStack,
                                   @Nullable String overrideItemCount) {
    this.overrideItemStack = overrideItemStack;
    this.overrideItemCount = overrideItemCount;
  }

  @Override
  protected void extractWidgetRenderState(@NonNull GuiGraphicsExtractor graphics) {

    if (this.slot().isActive()) {
      int itemX = this.getX() + 1;
      int itemY = this.getY() + 1;
      this.extractSlotHighlight(graphics, SLOT_HIGHLIGHT_BACK_SPRITE);
      ItemStack displayStack = this.getCurioSlot().getSlotExtension()
          .getDisplayStack(this.getCurioSlot().getSlotContext(), this.slot().getItem());
      ItemStack itemStackToRender =
          this.overrideItemStack != null ? this.overrideItemStack : displayStack;

      if (itemStackToRender.isEmpty()) {
        Identifier icon = this.slot().getNoItemIcon();

        if (icon != null) {
          graphics.blitSprite(GuiPipeline.TEXTURED, icon, itemX, itemY, 16, 16);
          this.extractSlotHighlight(graphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
          return;
        }
      }

      if (this.overrideItemStack != null) {
        graphics.fill(itemX, itemY, itemX + 16, itemY + 16, -2130706433);
      }
      int seed = this.slot().x + this.slot().y * this.containerWidth;

      if (this.slot().isFake()) {
        graphics.fakeItem(itemStackToRender, itemX, itemY, seed);
      } else {
        graphics.item(itemStackToRender, itemX, itemY, seed);
      }
      graphics.itemDecorations(this.font, itemStackToRender, itemX, itemY, this.overrideItemCount);
      this.extractSlotHighlight(graphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
    }
  }
}
