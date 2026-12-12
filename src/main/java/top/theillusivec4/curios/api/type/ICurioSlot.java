package top.theillusivec4.curios.api.type;

import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.extensions.ICurioSlotExtension;

/**
 * Representation of a curio slot in menus and user interfaces
 */
public interface ICurioSlot {

  default String getId() {
    return this.getSlotContext().identifier();
  }

  /**
   * Whether the curio in this slot is currently active, i.e. its effects apply.
   */
  boolean isActiveState();

  ICurioSlotExtension getSlotExtension();

  SlotContext getSlotContext();
}
