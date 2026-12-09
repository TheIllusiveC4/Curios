package top.theillusivec4.curiostest.common.item;

import javax.annotation.Nonnull;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.equipment.ArmorMaterials;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.Equippable;
import top.theillusivec4.curios.CuriosConstants;
import top.theillusivec4.curios.api.SlotAttribute;

public class TestArmor extends Item {

  private static final Identifier ARMOR_ID =
      Identifier.fromNamespaceAndPath(CuriosConstants.MOD_ID, "armor");

  public TestArmor(Properties pProperties) {
    super(pProperties.humanoidArmor(ArmorMaterials.GOLD, ArmorType.CHESTPLATE));
  }

  @Nonnull
  @Override
  public ItemAttributeModifiers getDefaultAttributeModifiers(@Nonnull ItemStack stack) {
    ItemAttributeModifiers modifiers = super.getDefaultAttributeModifiers(stack);
    Equippable equippable = stack.get(DataComponents.EQUIPPABLE);
    EquipmentSlot slot = equippable != null ? equippable.slot() : null;

    if (slot != null) {
      modifiers = modifiers.withModifierAdded(
          SlotAttribute.getOrCreate("ring"),
          new AttributeModifier(
              ARMOR_ID,
              1,
              AttributeModifier.Operation.ADD_VALUE),
          EquipmentSlotGroup.bySlot(slot));
      modifiers = modifiers.withModifierAdded(
          SlotAttribute.getOrCreate("necklace"),
          new AttributeModifier(
              ARMOR_ID,
              -3,
              AttributeModifier.Operation.ADD_VALUE),
          EquipmentSlotGroup.bySlot(slot));
    }
    return modifiers;
  }
}
