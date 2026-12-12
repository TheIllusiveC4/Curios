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

package top.theillusivec4.curios.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.datafixers.util.Pair;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nonnull;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.EffectsInInventory;
import net.minecraft.client.gui.screens.recipebook.CraftingRecipeBookComponent;
import net.minecraft.client.gui.screens.recipebook.RecipeUpdateListener;
import net.minecraft.client.gui.screens.social.EntityPortraitWidget;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import top.theillusivec4.curios.CuriosConstants;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.client.ICuriosScreen;
import top.theillusivec4.curios.api.type.ICurioSlot;
import top.theillusivec4.curios.client.CuriosKeyMappings;
import top.theillusivec4.curios.client.screen.button.CosmeticButton;
import top.theillusivec4.curios.client.screen.button.CuriosButton;
import top.theillusivec4.curios.client.screen.button.ICuriosWidget;
import top.theillusivec4.curios.client.screen.button.PageButton;
import top.theillusivec4.curios.client.screen.button.RenderButton;
import top.theillusivec4.curios.common.inventory.CurioSlot;
import top.theillusivec4.curios.common.inventory.container.CuriosMenu;
import top.theillusivec4.curios.common.network.client.CPacketPage;
import top.theillusivec4.curios.common.network.client.CPacketToggleRender;
import top.theillusivec4.curios.config.CuriosClientConfig;
import top.theillusivec4.curios.config.CuriosClientConfig.Client;
import top.theillusivec4.curios.config.CuriosClientConfig.Client.ButtonCorner;

public class CuriosScreen extends AbstractRecipeBookScreen<CuriosMenu>
    implements RecipeUpdateListener, ICuriosScreen {

  static final Identifier CURIO_INVENTORY =
      Identifier.fromNamespaceAndPath(
          CuriosConstants.MOD_ID, "textures/gui/curios/inventory.png");

  private final EffectsInInventory effects;

  private CuriosButton buttonCurios;
  private CosmeticButton cosmeticButton;
  private PageButton nextPage;
  private PageButton prevPage;
  private boolean buttonClicked;
  private boolean isRenderButtonHovered;
  public int panelWidth = 0;
  public int oldMouseX = 0;
  public int oldMouseY = 0;

  public CuriosScreen(CuriosMenu curiosMenu, Inventory playerInventory, Component title) {
    super(curiosMenu, new CraftingRecipeBookComponent(curiosMenu), playerInventory, title);
    this.titleLabelX = 97;
    this.effects = new EffectsInInventory(this);
  }

  public static Pair<Integer, Integer> getButtonOffset(boolean isCreative) {
    Client client = CuriosClientConfig.CLIENT;
    ButtonCorner corner = client.buttonCorner.get();
    int x = 0;
    int y = 0;

    if (isCreative) {
      x += corner.getCreativeXoffset() + client.creativeButtonXOffset.get();
      y += corner.getCreativeYoffset() + client.creativeButtonYOffset.get();
    } else {
      x += corner.getXoffset() + client.buttonXOffset.get();
      y += corner.getYoffset() + client.buttonYOffset.get();
    }
    return new Pair<>(x, y);
  }

  @Override
  public void init() {
    super.init();
    this.panelWidth = this.menu.panelWidth;
    Pair<Integer, Integer> offsets = getButtonOffset(false);
    this.buttonCurios =
        new CuriosButton(
            this,
            this.getLeftPos() + offsets.getFirst() - 2,
            this.height / 2 + offsets.getSecond() - 2,
            10,
            10,
            CuriosButton.BIG);

    if (CuriosClientConfig.CLIENT.enableButton.get()) {
      this.addRenderableWidget(this.buttonCurios);
    }
    this.updateRenderButtons();
  }

  @Override
  protected void onRecipeBookButtonClick() {
    this.buttonClicked = true;
  }

  @Nonnull
  @Override
  protected ScreenPosition getRecipeBookButtonPosition() {
    return new ScreenPosition(this.leftPos + 104, this.height / 2 - 22);
  }

  @Override
  protected void updateSlotWidgets() {
    if (this.minecraft == null) {
      return;
    }
    SlotWidget.TooltipProvider defaultProvider =
        SlotWidget.defaultTooltipWithCustomEmpty(
            this.minecraft, this.recipeBookComponent::getGhostSlotTooltip);
    SlotWidget.TooltipProvider tooltipProvider = new SlotWidget.TooltipProvider() {
      @Override
      public Tooltip forSlot(Slot slot) {
        if (CuriosScreen.this.isRenderButtonHovered) {
          return null;
        }

        if (slot instanceof CurioSlot curioSlot) {
          if (curioSlot.getSlotIndex() >= curioSlot.getResourceHandler().size()) {
            return null;
          }
          ItemStack stack =
              curioSlot.getSlotExtension().getDisplayStack(curioSlot.getSlotContext(),
                  slot.getItem());

          if (stack.isEmpty()) {
            List<Component> slotTooltip = curioSlot.getSlotTooltip();
            return slotTooltip.isEmpty() ? null : Tooltip.createForItem(slotTooltip, stack);
          } else {
            List<Component> components =
                new ArrayList<>(Screen.getTooltipFromItem(CuriosScreen.this.minecraft, stack));

            if (!curioSlot.isActiveState()) {
              components.add(Component.empty());
              components.add(
                  Component.translatable("curios.tooltip.inactive").withStyle(ChatFormatting.RED));
            }
            return Tooltip.createForItem(components, stack);
          }
        }
        return defaultProvider.forSlot(slot);
      }

      @Override
      public Tooltip forFilledSlot(Slot slot, ItemStack stack) {
        return defaultProvider.forFilledSlot(slot, stack);
      }
    };

    List<SlotWidget> widgets = new ArrayList<>();

    for (Slot slot : this.menu.slots) {
      widgets.add(
          new CurioSlotWidget(
              slot,
              this.minecraft,
              this.imageWidth,
              this.leftPos,
              this.topPos,
              tooltipProvider));
    }
    this.setSlotWidgets(widgets);
  }

  public void updateRenderButtons() {
    Predicate<Object> isCurioWidget = widget -> widget instanceof ICuriosWidget;
    this.narratables.removeIf(isCurioWidget);
    this.children.removeIf(isCurioWidget);
    this.renderables.removeIf(isCurioWidget);
    this.panelWidth = this.menu.panelWidth;
    this.updateSlotWidgets();

    if (this.menu.hasCosmetics) {
      this.cosmeticButton =
          new CosmeticButton(this, this.getLeftPos() + 17, this.getTopPos() - 18, 20, 17);
      this.addRenderableWidget(this.cosmeticButton);
    }

    if (this.menu.totalPages > 1) {
      this.nextPage =
          new PageButton(
              this, this.getLeftPos() + 17, this.getTopPos() + 2, 11, 12, PageButton.Type.NEXT);
      this.addRenderableWidget(this.nextPage);
      this.prevPage =
          new PageButton(
              this, this.getLeftPos() + 17, this.getTopPos() + 2, 11, 12, PageButton.Type.PREVIOUS);
      this.addRenderableWidget(this.prevPage);
    }

    for (Slot inventorySlot : this.menu.slots) {

      if (inventorySlot instanceof CurioSlot curioSlot && curioSlot.canToggleRender()) {
        this.addRenderableWidget(
            new RenderButton(
                curioSlot,
                this.leftPos + inventorySlot.x + 12,
                this.topPos + inventorySlot.y - 1,
                8,
                8,
                75,
                0,
                CURIO_INVENTORY,
                (button) ->
                    ClientPacketDistributor.sendToServer(
                        new CPacketToggleRender(
                            curioSlot.getId(), inventorySlot.getSlotIndex()))));
      }
    }
  }

  @Override
  protected SlotWidget getHoveredSlot() {
    if (this.isRenderButtonHovered) {
      return null;
    }
    SlotWidget hovered = super.getHoveredSlot();
    // Workaround for slots that are removed due to slot modifier changes
    if (hovered != null && hovered.slot() instanceof CurioSlot curioSlot) {
      int slots = curioSlot.getResourceHandler().size();
      int index = curioSlot.getSlotIndex();

      if (index >= slots) {
        return null;
      }
    }
    return hovered;
  }

  @Override
  public void extractRenderState(@Nonnull GuiGraphicsExtractor guiGraphics) {
    this.effects.extractRenderState(guiGraphics);
    super.extractRenderState(guiGraphics);
    boolean isButtonHovered = false;

    for (Renderable button : this.renderables) {

      if (button instanceof RenderButton renderButton) {
        renderButton.renderButtonOverlay(guiGraphics);

        if (renderButton.isHovered()) {
          isButtonHovered = true;
        }
      }
    }
    this.isRenderButtonHovered = isButtonHovered;
    LocalPlayer clientPlayer = Minecraft.getInstance().player;

    if (this.isRenderButtonHovered
        && clientPlayer != null
        && clientPlayer.inventoryMenu.getCarried().isEmpty()) {
      guiGraphics.setTooltipForNextFrame(
          Component.translatable("gui.curios.toggle"),
          guiGraphics.mouseX(),
          guiGraphics.mouseY());
    }
    this.oldMouseX = guiGraphics.mouseX();
    this.oldMouseY = guiGraphics.mouseY();
  }

  @Override
  public boolean showsActiveEffects() {
    return this.effects.canSeeEffects();
  }

  @Override
  protected boolean isBiggerResultSlot() {
    return false;
  }

  @Override
  public boolean keyPressed(@Nonnull KeyEvent event) {

    if (super.keyPressed(event)) {
      return true;
    } else if (CuriosKeyMappings.OPEN_CURIOS_INVENTORY.get().isActiveAndMatches(
        InputConstants.getKey(event))) {
      LocalPlayer playerEntity = this.getMinecraft().player;

      if (playerEntity != null) {
        playerEntity.closeContainer();
      }
      return true;
    }
    return false;
  }

  @Override
  protected void extractLabels(@Nonnull GuiGraphicsExtractor guiGraphics) {
    guiGraphics.text(this.font, this.title, 97, 6, -12566464, false);
  }

  /**
   * Draws the background layer of this container (behind the item).
   */
  @Override
  public void extractBackground(@Nonnull GuiGraphicsExtractor guiGraphics) {
    super.extractBackground(guiGraphics);

    if (this.minecraft != null && this.minecraft.player != null) {

      if (scrollCooldown > 0 && this.minecraft.player.tickCount % 5 == 0) {
        scrollCooldown--;
      }
      this.panelWidth = this.menu.panelWidth;
      int i = this.leftPos;
      int j = this.topPos;
      guiGraphics.blit(GuiPipeline.TEXTURED, INVENTORY_LOCATION, i, j, 0, 0, 176,
          this.imageHeight, 256, 256);
      EntityPortraitWidget.extractEntityInInventoryFollowsMouse(
          guiGraphics,
          i + 26,
          j + 8,
          i + 75,
          j + 78,
          30.0F,
          0.0625F,
          this.minecraft.player);
      CuriosApi.getCuriosInventory(this.minecraft.player)
          .ifPresent(
              handler -> {
                int xOffset = -33;
                int yOffset = j;
                boolean pageOffset = this.menu.totalPages > 1;

                if (this.menu.hasCosmetics) {
                  guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY, i + xOffset + 2,
                      yOffset - 23, 32, 0, 28, 24, 256, 256);
                }
                List<Integer> grid = this.menu.grid;
                xOffset -= (grid.size() - 1) * 18;

                // render backplate
                for (int r = 0; r < grid.size(); r++) {
                  int rows = grid.getFirst();
                  int upperHeight = 7 + rows * 18;
                  int xTexOffset = 91;

                  if (pageOffset) {
                    upperHeight += 8;
                  }

                  if (r != 0) {
                    xTexOffset += 7;
                  }
                  guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY, i + xOffset,
                      yOffset,
                      xTexOffset, 0, 25, upperHeight, 256, 256);
                  guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY, i + xOffset,
                      yOffset + upperHeight, xTexOffset, 159, 25, 7, 256, 256);

                  if (grid.size() == 1) {
                    xTexOffset += 7;
                    guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY, i + xOffset + 7,
                        yOffset, xTexOffset, 0, 25, upperHeight, 256, 256);
                    guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY, i + xOffset + 7,
                        yOffset + upperHeight, xTexOffset, 159, 25, 7, 256, 256);
                  }

                  if (r == 0) {
                    xOffset += 25;
                  } else {
                    xOffset += 18;
                  }
                }
                xOffset -= (grid.size()) * 18;

                if (pageOffset) {
                  yOffset += 8;
                }

                // render slots
                for (int rows : grid) {
                  int upperHeight = rows * 18;
                  guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY, i + xOffset,
                      yOffset + 7, 7, 7, 18, upperHeight, 256, 256);
                  xOffset += 18;
                }

                for (Slot slot : this.menu.slots) {

                  if (slot instanceof CurioSlot curioSlot && curioSlot.isCosmetic()) {
                    guiGraphics.blit(GuiPipeline.TEXTURED, CURIO_INVENTORY,
                        slot.x + this.getLeftPos() - 1, slot.y + this.getTopPos() - 1,
                        32, 50, 18, 18, 256, 256);
                  }
                }
              });
    }
  }

  /**
   * Test if the 2D point is in a rectangle (relative to the GUI). Args : rectX, rectY, rectWidth,
   * rectHeight, pointX, pointY
   */
  @Override
  protected boolean isHovering(
      int rectX, int rectY, int rectWidth, int rectHeight, double pointX, double pointY) {

    if (this.isRenderButtonHovered) {
      return false;
    }
    return super.isHovering(rectX, rectY, rectWidth, rectHeight, pointX, pointY);
  }

  @Override
  public boolean mouseReleased(@Nonnull MouseButtonEvent event) {

    if (this.buttonClicked) {
      this.buttonClicked = false;
      return true;
    } else {
      return super.mouseReleased(event);
    }
  }

  private static int scrollCooldown = 0;

  @Override
  public boolean mouseScrolled(
      double p_94686_, double p_94687_, double p_94688_, double p_294830_) {

    if (this.menu.totalPages > 1
        && p_94686_ < this.getLeftPos()
        && p_94686_ > this.getLeftPos() - this.panelWidth
        && p_94687_ > this.getTopPos()
        && p_94687_ < this.getTopPos() + this.imageHeight
        && scrollCooldown <= 0) {
      ClientPacketDistributor.sendToServer(
          new CPacketPage(this.getMenu().containerId, p_294830_ == -1));
      scrollCooldown = 2;
    }
    return super.mouseScrolled(p_94686_, p_94687_, p_94688_, p_294830_);
  }

  private class CurioSlotWidget extends SlotWidget {

    CurioSlotWidget(
        Slot slot,
        Minecraft minecraft,
        int containerWidth,
        int leftPos,
        int topPos,
        TooltipProvider tooltipProvider) {
      super(slot, minecraft, containerWidth, leftPos, topPos, tooltipProvider);
    }

    @Override
    protected void extractWidgetRenderState(@Nonnull GuiGraphicsExtractor guiGraphics) {
      Slot slot = this.slot();

      if (slot instanceof CurioSlot curioSlot
          && curioSlot.getSlotIndex() >= curioSlot.getResourceHandler().size()) {
        return;
      }

      if (slot instanceof ICurioSlot curioSlot) {
        ItemStack raw = slot.getItem();
        ItemStack display =
            curioSlot.getSlotExtension().getDisplayStack(curioSlot.getSlotContext(), raw);

        if (display != raw) {
          if (!slot.isActive()) {
            return;
          }
          int x = this.getX() + 1;
          int y = this.getY() + 1;
          this.extractSlotHighlight(guiGraphics, SLOT_HIGHLIGHT_BACK_SPRITE);

          if (display.isEmpty()) {
            Identifier icon = slot.getNoItemIcon();

            if (icon != null) {
              guiGraphics.blitSprite(GuiPipeline.TEXTURED, icon, x, y, 16, 16);
            }
          } else {
            int seed = slot.x + slot.y * CuriosScreen.this.imageWidth;

            if (slot.isFake()) {
              guiGraphics.fakeItem(display, x, y, seed);
            } else {
              guiGraphics.item(display, x, y, seed);
            }
            guiGraphics.itemDecorations(this.minecraft.font, display, x, y, null);
          }
          this.extractSlotHighlight(guiGraphics, SLOT_HIGHLIGHT_FRONT_SPRITE);
          return;
        }
      }
      super.extractWidgetRenderState(guiGraphics);
    }

    @Override
    protected void extractTooltipForNextRenderPass(@Nonnull GuiGraphicsExtractor guiGraphics) {
      if (!CuriosScreen.this.isRenderButtonHovered) {
        super.extractTooltipForNextRenderPass(guiGraphics);
      }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
      return !CuriosScreen.this.isRenderButtonHovered && super.isMouseOver(mouseX, mouseY);
    }
  }
}
