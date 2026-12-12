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
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import top.theillusivec4.curios.client.CuriosKeyMappings;
import top.theillusivec4.curios.client.screen.button.CuriosButton;
import top.theillusivec4.curios.client.screen.button.ICuriosWidget;
import top.theillusivec4.curios.common.network.client.CPacketDestroy;
import top.theillusivec4.curios.common.network.client.CPacketOpenCurios;
import top.theillusivec4.curios.config.CuriosClientConfig;

public class CuriosScreenEvents {

  @SubscribeEvent
  public void postScreenInit(final ScreenEvent.Init.Post evt) {
    Screen screen = evt.getScreen();

    if (!CuriosClientConfig.CLIENT.enableButton.get()) {
      return;
    }

    if (screen instanceof InventoryScreen || screen instanceof CreativeModeInventoryScreen) {
      AbstractContainerScreen<?> gui = (AbstractContainerScreen<?>) screen;
      boolean isCreative = screen instanceof CreativeModeInventoryScreen;
      Pair<Integer, Integer> offsets = CuriosScreen.getButtonOffset(isCreative);
      int x = offsets.getFirst();
      int y = offsets.getSecond();
      int size = isCreative ? 8 : 10;
      int yOffset = isCreative ? 70 : 85;
      evt.addListener(
          new CuriosButton(gui, gui.getLeftPos() + x + 2, gui.getTopPos() + y + yOffset, size, size,
                           isCreative ? CuriosButton.SMALL : CuriosButton.BIG));
    }
  }

  @SubscribeEvent
  public void preMouseClick(final ScreenEvent.MouseButtonPressed.Pre evt) {
    Screen screen = evt.getScreen();

    // In MC 26.4, SlotGroup(EQUIPMENT) spans a bounding rectangle covering the player portrait
    // and curio panel, so ContainerEventHandler.getChildAt() returns SlotGroup first and swallows
    // clicks intended for CuriosButton / ICuriosWidget. Dispatch clicks to Curios widgets first.
    if (screen instanceof InventoryScreen
        || screen instanceof CreativeModeInventoryScreen
        || screen instanceof CuriosScreen) {
      boolean skipCuriosButton =
          screen instanceof CreativeModeInventoryScreen creative && !creative.isInventoryOpen();

      for (GuiEventListener child : List.copyOf(screen.children())) {
        if ((child instanceof CuriosButton && !skipCuriosButton)
            || child instanceof ICuriosWidget) {
          if (child.mouseClicked(evt.getMouseButtonEvent(), evt.isDoubleClick())) {
            evt.setCanceled(true);
            return;
          }
        }
      }
    }

    boolean isLeftShiftDown = InputConstants.isKeyDown(InputConstants.KEY_LSHIFT);
    boolean isRightShiftDown = InputConstants.isKeyDown(InputConstants.KEY_RSHIFT);
    boolean isShiftDown = isLeftShiftDown || isRightShiftDown;

    if (!(screen instanceof CreativeModeInventoryScreen gui) || !isShiftDown
        || !gui.isInventoryOpen()) {
      return;
    }
    Slot destroyItemSlot = gui.destroyItemSlot;
    Slot slot = gui.getRawHoveredSlot();

    if (destroyItemSlot != null && slot == destroyItemSlot) {
      ClientPacketDistributor.sendToServer(new CPacketDestroy());
    }
  }

  @SubscribeEvent
  public void preKeyPressed(final ScreenEvent.KeyPressed.Pre evt) {
    Screen screen = evt.getScreen();

    if (((screen instanceof InventoryScreen inventory && !inventory.recipeBookComponent.isActive())
            || (screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen()))
        && CuriosKeyMappings.OPEN_CURIOS_INVENTORY.get()
            .isActiveAndMatches(InputConstants.getKey(evt.getKeyEvent()))) {
      Minecraft mc = Minecraft.getInstance();

      if (mc.player != null && mc.getConnection() != null) {
        ItemStack stack = mc.player.containerMenu.getCarried();
        mc.player.containerMenu.setCarried(ItemStack.EMPTY);
        ClientPacketDistributor.sendToServer(new CPacketOpenCurios(stack));
        evt.setCanceled(true);
      }
    }
  }
}