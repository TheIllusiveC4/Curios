package top.theillusivec4.curios.api.client;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.inventory.SlotWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.neoforged.neoforge.client.ClientTooltipFlag;
import org.jspecify.annotations.NonNull;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.extensions.ICurioSlotExtension;
import top.theillusivec4.curios.api.type.ICurioSlot;

public interface ICurioSlotWidget {

  default SlotContext getSlotContext() {
    return this.getCurioSlot().getSlotContext();
  }

  default ICurioSlotExtension getSlotExtension() {
    return this.getCurioSlot().getSlotExtension();
  }

  ICurioSlot getCurioSlot();

  static SlotWidget.TooltipProvider defaultTooltip(Minecraft minecraft) {
    return new TooltipProvider(minecraft);
  }

  class TooltipProvider implements SlotWidget.TooltipProvider {
    private final Minecraft minecraft;

    public TooltipProvider(Minecraft minecraft) {
      this.minecraft = minecraft;
    }

    @NonNull
    @Override
    public Tooltip forFilledSlot(@NonNull Slot slot, @NonNull ItemStack contents) {
      List<Component> tooltip = Screen.getTooltipFromItem(this.minecraft, contents);

      if (slot instanceof ICurioSlot curioSlot && !curioSlot.isCurioActive()) {
        tooltip.add(Component.empty());
        tooltip.add(
            Component.translatable("curios.tooltip.inactive").withStyle(ChatFormatting.RED));
      }
      return Tooltip.createForItem(tooltip, contents);
    }

    @Override
    public Tooltip forEmptySlot(@NonNull Slot slot) {

      if (slot instanceof ICurioSlot curioSlot) {
        List<Component> tooltip = new ArrayList<>();
        String id = curioSlot.getId();
        tooltip.add(Component.translatableWithFallback("curios.identifier." + id,
            id.substring(0, 1).toUpperCase(Locale.ROOT) +
                id.substring(1).toLowerCase(Locale.ROOT)));
        SlotContext slotContext = curioSlot.getSlotContext();

        if (slotContext.cosmetic()) {
          tooltip.add(
              Component.translatable("curios.cosmetic").withStyle(ChatFormatting.LIGHT_PURPLE));
        }

        if (!curioSlot.isCurioActive()) {
          tooltip.add(
              Component.translatable("curios.tooltip.inactive").withStyle(ChatFormatting.RED));
        }
        tooltip = curioSlot.getSlotExtension().getSlotTooltip(
            slotContext,
            tooltip,
            ClientTooltipFlag.of(this.minecraft.options.advancedItemTooltips
                ? TooltipFlag.Default.ADVANCED : TooltipFlag.Default.NORMAL));
        return Tooltip.createForItem(tooltip, ItemStack.EMPTY);
      }
      return null;
    }
  }
}
