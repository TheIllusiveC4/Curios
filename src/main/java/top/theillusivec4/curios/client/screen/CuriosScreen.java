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
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.inventory.SlotGroup;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.navigation.ScreenPosition;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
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
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import org.jspecify.annotations.NonNull;
import org.jspecify.annotations.Nullable;
import top.theillusivec4.curios.CuriosConstants;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.client.ICurioSlotWidget;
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

  static final Component CURIOS_GROUP_NAME = Component.translatable("narration.slot_group.curios");
  static final Identifier CURIO_INVENTORY =
      Identifier.fromNamespaceAndPath(
          CuriosConstants.MOD_ID, "textures/gui/curios/inventory.png");

  private final EffectsInInventory effects;
  private final List<RenderButton> renderButtons;

  private SlotGroup curiosGroup;
  private CuriosButton buttonCurios;
  private CosmeticButton cosmeticButton;
  private PageButton nextPage;
  private PageButton prevPage;
  private boolean buttonClicked;
  public int panelWidth = 0;

  public CuriosScreen(CuriosMenu curiosMenu, Inventory playerInventory, Component title) {
    super(curiosMenu, new CraftingRecipeBookComponent(curiosMenu), playerInventory, title);
    this.titleLabelX = 97;
    this.effects = new EffectsInInventory(this);
    this.renderButtons = new ArrayList<>();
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
  }

  @Override
  public void updateSlots() {
    this.updateSlotWidgets();
  }

  @Override
  protected void updateSlotWidgets() {
    Predicate<Object> isCurioWidget = widget -> widget instanceof ICuriosWidget;
    this.narratables.removeIf(isCurioWidget);
    this.children.removeIf(isCurioWidget);
    this.renderables.removeIf(isCurioWidget);
    this.renderButtons.clear();
    List<SlotWidget> widgets = new ArrayList<>();

    for (Slot slot : this.menu.slots) {
      SlotWidget slotWidget;

      if (slot instanceof ICurioSlot curioSlot) {
        slotWidget =
            new CurioSlotWidget(curioSlot, slot, this.minecraft, this.imageWidth, this.leftPos,
                this.topPos);

        if (curioSlot.canToggleRendering()) {
          RenderButton renderButton = new RenderButton(
              curioSlot,
              this.leftPos + slot.x + 12,
              this.topPos + slot.y - 1,
              8,
              8,
              75,
              0,
              CURIO_INVENTORY,
              (button) -> ClientPacketDistributor.sendToServer(
                  new CPacketToggleRender(curioSlot.getId(), slot.getSlotIndex())));
          this.addRenderableWidget(renderButton);
          this.renderButtons.add(renderButton);
        }
      } else {
        slotWidget =
            new SlotWidget(slot, this.minecraft, this.imageWidth, this.leftPos, this.topPos,
                SlotWidget.defaultTooltip(this.minecraft));
      }
      widgets.add(slotWidget);
    }
    this.setCurioSlotWidgets(widgets);
    this.panelWidth = this.menu.panelWidth;

    if (this.menu.hasCosmetics) {
      this.cosmeticButton =
          new CosmeticButton(this, this.getLeftPos() + 17, this.getTopPos() - 18, 20, 17);
      this.addRenderableWidget(this.cosmeticButton);
    } else {
      this.cosmeticButton = null;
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
    } else {
      this.nextPage = null;
      this.prevPage = null;
    }
  }

  protected void setCurioSlotWidgets(List<SlotWidget> widgets) {
    this.curiosGroup = null;
    AbstractContainerScreen<CuriosMenu> slotsBySection = this;
    this.slotGroups.forEach(slotsBySection::removeWidget);
    this.slotGroups.clear();
    Map<Slot.Section, List<SlotWidget>> slotsBySectionx = new EnumMap<>(Slot.Section.class);
    List<SlotWidget> curioSlots = new ArrayList<>();

    for (SlotWidget widget : widgets) {

      if (widget instanceof ICurioSlotWidget) {
        curioSlots.add(widget);
      } else {
        slotsBySectionx.computeIfAbsent(widget.slot().getSection(), _ -> new ArrayList<>())
            .add(widget);
      }
    }

    for (Slot.Section section : slotsBySectionx.keySet()) {
      List<SlotWidget> sectionSlots = slotsBySectionx.get(section);
      SlotGroup
          group = this.addWidget(new SlotGroup(this.getSlotGroupName(section), sectionSlots));
      group.setTabOrderGroup(this.getTabOrderGroup(section));
      this.slotGroups.add(group);
    }
    SlotGroup curiosGroup = this.addWidget(new SlotGroup(CURIOS_GROUP_NAME, curioSlots));
    curiosGroup.setTabOrderGroup(2);
    this.slotGroups.add(curiosGroup);
    this.curiosGroup = curiosGroup;
  }

  @Override
  protected int getTabOrderGroup(Slot.Section section) {
    return switch (section) {
      case EQUIPMENT -> 1;
      case CONTAINER -> 3;
      case INPUT -> 4;
      case SECOND_INPUT -> 5;
      case FUEL -> 6;
      case RESULT -> 8;
      case INVENTORY -> 10;
      case HOTBAR, DESTROY_ITEM -> 11;
    };
  }

  @Override
  protected void onRecipeBookButtonClick() {
    this.buttonClicked = true;
  }

  @NonNull
  @Override
  protected ScreenPosition getRecipeBookButtonPosition() {
    return new ScreenPosition(this.leftPos + 104, this.height / 2 - 22);
  }

  @Override
  public void extractRenderState(@NonNull GuiGraphicsExtractor guiGraphics) {
    this.effects.extractRenderState(guiGraphics);
    super.extractRenderState(guiGraphics);
  }

  @Override
  protected void extractSlots(@NonNull GuiGraphicsExtractor graphics) {
    boolean recipeBookActive = this.recipeBookComponent.isVisible();

    if (this.curiosGroup != null) {
      this.curiosGroup.setVisible(!recipeBookActive);
    }
    super.extractSlots(graphics);

    if (!recipeBookActive) {
      graphics.nextStratum();

      for (RenderButton renderButton : this.renderButtons) {
        renderButton.extractRenderState(graphics);
      }
    }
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
  public boolean keyPressed(@NonNull KeyEvent event) {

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
  protected void extractLabels(@NonNull GuiGraphicsExtractor guiGraphics) {
    guiGraphics.text(this.font, this.title, 97, 6, -12566464, false);
  }

  /**
   * Draws the background layer of this container (behind the item).
   */
  @Override
  public void extractBackground(@NonNull GuiGraphicsExtractor guiGraphics) {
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
          30,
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

  private boolean clickedButtonIfExists(@NonNull MouseButtonEvent event, boolean doubleClick,
                                        @Nullable AbstractWidget widget) {
    return widget != null && widget.mouseClicked(event, doubleClick);
  }

  private boolean clickedButton(@NonNull MouseButtonEvent event, boolean doubleClick) {

    for (RenderButton renderButton : this.renderButtons) {

      if (renderButton.mouseClicked(event, doubleClick)) {
        return true;
      }
    }
    return clickedButtonIfExists(event, doubleClick, this.nextPage) ||
        clickedButtonIfExists(event, doubleClick, this.prevPage) ||
        clickedButtonIfExists(event, doubleClick, this.cosmeticButton) ||
        clickedButtonIfExists(event, doubleClick, this.buttonCurios);
  }

  @Override
  public boolean mouseClicked(@NonNull MouseButtonEvent event, boolean doubleClick) {

    if (this.clickedButton(event, doubleClick)) {
      this.buttonClicked = true;
      return true;
    }
    return super.mouseClicked(event, doubleClick);
  }

  @Override
  protected SlotWidget getHoveredSlot() {
    SlotWidget slotWidget = super.getHoveredSlot();

    if (this.recipeBookComponent.isVisible() && slotWidget instanceof ICurioSlotWidget) {
      return null;
    }

    // Workaround for curio slots that were removed by slot modifier changes but are still
    // present in the menu until the next sync, which would otherwise be hoverable/clickable
    if (slotWidget != null && slotWidget.slot() instanceof CurioSlot curioSlot
        && curioSlot.getSlotIndex() >= curioSlot.getResourceHandler().size()) {
      return null;
    }
    return slotWidget;
  }

  @Override
  public boolean mouseReleased(@NonNull MouseButtonEvent event) {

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
}
