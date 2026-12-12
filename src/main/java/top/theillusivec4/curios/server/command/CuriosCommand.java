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

package top.theillusivec4.curios.server.command;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.PermissionCheck;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosResources;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.type.capability.ICuriosItemHandler;
import top.theillusivec4.curios.api.type.inventory.ICurioStacksHandler;
import top.theillusivec4.curios.common.data.CuriosSlotResources;
import top.theillusivec4.curios.common.network.server.sync.SPacketSyncCurios;

public class CuriosCommand {

  private static final Identifier COMMAND = CuriosResources.resource("command");

  public static void register(CommandDispatcher<CommandSourceStack> dispatcher,
                              CommandBuildContext buildContext) {

    LiteralArgumentBuilder<CommandSourceStack> curiosCommand = Commands.literal("curios")
        .requires(
            Commands.hasPermission(new PermissionCheck.Require(Permissions.COMMANDS_GAMEMASTER)));

    curiosCommand.then(Commands.literal("list").executes(context -> {
      Map<String, Set<String>> map = new HashMap<>();

      for (Map.Entry<String, Set<String>> entry : CuriosSlotResources.SERVER.getModsFromSlots()
          .entrySet()) {
        map.computeIfAbsent(entry.getKey(), (k) -> new HashSet<>()).addAll(entry.getValue());
      }

      for (Map.Entry<String, Set<String>> entry : map.entrySet()) {
        context.getSource().sendSuccess(
            () -> Component.literal(entry.getKey() + " - " + String.join(", ", entry.getValue())),
            false);
      }
      return Command.SINGLE_SUCCESS;
    }));

    curiosCommand.then(Commands.literal("replace").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("index", IntegerArgument.integer()).then(
                Commands.argument("player", EntityArgument.player()).then(
                    Commands.literal("with").then(
                        Commands.argument("item", ItemArgument.item()).executes(
                                context -> replaceItemForPlayer(context.getSource(),
                                    EntityArgument.getPlayer(context,
                                        "player"),
                                    CurioArgumentType.getSlot(context,
                                        "slot"),
                                    IntegerArgument.getInteger(context,
                                        "index"),
                                    ItemArgument.getItem(context, "item")))
                            .then(
                                Commands.argument("count", IntegerArgument.integer()).executes(
                                    context -> replaceItemForPlayer(context.getSource(),
                                        EntityArgument.getPlayer(
                                            context, "player"),
                                        CurioArgumentType.getSlot(
                                            context, "slot"),
                                        IntegerArgument.getInteger(
                                            context, "index"),
                                        ItemArgument.getItem(context,
                                            "item"),
                                        IntegerArgument.getInteger(
                                            context, "count"))))))))));

    curiosCommand.then(Commands.literal("set").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("player", EntityArgument.player()).executes(
                context -> setSlotsForPlayer(context.getSource(),
                    EntityArgument.getPlayer(context, "player"),
                    CurioArgumentType.getSlot(context, "slot"), 1)).then(
                Commands.argument("amount", IntegerArgument.integer()).executes(
                    context -> setSlotsForPlayer(context.getSource(),
                        EntityArgument.getPlayer(context, "player"),
                        CurioArgumentType.getSlot(context, "slot"),
                        IntegerArgument.getInteger(context,
                            "amount")))))));

    curiosCommand.then(Commands.literal("add").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("player", EntityArgument.player()).executes(
                context -> growSlotForPlayer(context.getSource(),
                    EntityArgument.getPlayer(context, "player"),
                    CurioArgumentType.getSlot(context, "slot"), 1)).then(
                Commands.argument("amount", IntegerArgument.integer()).executes(
                    context -> growSlotForPlayer(context.getSource(),
                        EntityArgument.getPlayer(context, "player"),
                        CurioArgumentType.getSlot(context, "slot"),
                        IntegerArgument.getInteger(context,
                            "amount")))))));

    curiosCommand.then(Commands.literal("remove").then(
        Commands.argument("slot", CurioArgumentType.slot()).then(
            Commands.argument("player", EntityArgument.player()).executes(
                context -> shrinkSlotForPlayer(context.getSource(),
                    EntityArgument.getPlayer(context, "player"),
                    CurioArgumentType.getSlot(context, "slot"), 1)).then(
                Commands.argument("amount", IntegerArgument.integer()).executes(
                    context -> shrinkSlotForPlayer(context.getSource(),
                        EntityArgument.getPlayer(context, "player"),
                        CurioArgumentType.getSlot(context, "slot"),
                        IntegerArgument.getInteger(context,
                            "amount")))))));

    curiosCommand.then(Commands.literal("clear").then(
        Commands.argument("player", EntityArgument.player()).executes(
            context -> clearSlotsForPlayer(context.getSource(),
                EntityArgument.getPlayer(context, "player"), "")).then(
            Commands.argument("slot", CurioArgumentType.slot()).executes(
                context -> clearSlotsForPlayer(context.getSource(),
                    EntityArgument.getPlayer(context, "player"),
                    CurioArgumentType.getSlot(context, "slot"))))));

    curiosCommand.then(Commands.literal("drop").then(
        Commands.argument("player", EntityArgument.player()).executes(
            context -> dropSlotsForPlayer(context.getSource(),
                EntityArgument.getPlayer(context, "player"), "")).then(
            Commands.argument("slot", CurioArgumentType.slot()).executes(
                context -> dropSlotsForPlayer(context.getSource(),
                    EntityArgument.getPlayer(context, "player"),
                    CurioArgumentType.getSlot(context, "slot"))))));

    curiosCommand.then(Commands.literal("reset").then(
        Commands.argument("player", EntityArgument.player()).executes(
            context -> resetSlotsForPlayer(context.getSource(),
                EntityArgument.getPlayer(context, "player")))));

    dispatcher.register(curiosCommand);
  }

  private static int replaceItemForPlayer(CommandSourceStack source, ServerPlayer player,
                                          String slot, int index, ItemInput item)
      throws CommandSyntaxException {
    return replaceItemForPlayer(source, player, slot, index, item, 1);
  }

  private static int replaceItemForPlayer(CommandSourceStack source, ServerPlayer player,
                                          String slot, int index, ItemInput item, int count)
      throws CommandSyntaxException {
    ItemStack stack = item.createItemStack(count);
    CuriosApi.getCuriosInventory(player).ifPresent(inv -> inv.setEquippedCurio(slot, index, stack));
    source.sendSuccess(() -> Component.translatable("commands.curios.replace.success", slot,
        player.getDisplayName(),
        stack.getDisplayName()), true);
    return Command.SINGLE_SUCCESS;
  }

  private static boolean accumulateSlotModifier(ServerPlayer player, String slot, int amount) {
    ICuriosItemHandler curiosInventory = CuriosApi.getCuriosInventoryOrNull(player);

    if (curiosInventory != null) {
      return curiosInventory.getStacksHandler(slot).map(stacks -> {
        double target = amount;
        AttributeModifier modifier = stacks.getModifiers().get(COMMAND);

        if (modifier != null) {
          target += modifier.amount();
          stacks.removeModifier(COMMAND);
        }
        stacks.addPermanentModifier(
            new AttributeModifier(COMMAND, target, AttributeModifier.Operation.ADD_VALUE));
        return true;
      }).orElse(false);
    }
    return false;
  }

  private static int setSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                       String slot, int amount) {
    ICuriosItemHandler curiosInventory = CuriosApi.getCuriosInventoryOrNull(playerMP);

    if (curiosInventory != null) {
      curiosInventory.getStacksHandler(slot).ifPresent(stacks -> {
        int currentSize = stacks.getSlots();
        double diff = amount - currentSize;
        AttributeModifier modifier = stacks.getModifiers().get(COMMAND);

        if (modifier != null) {
          diff += modifier.amount();
          stacks.removeModifier(COMMAND);
        }
        stacks.addPermanentModifier(
            new AttributeModifier(COMMAND, diff, AttributeModifier.Operation.ADD_VALUE));
        source.sendSuccess(() -> Component.translatable("commands.curios.set.success", slot,
            CuriosSlotTypes.getSlotType(slot), playerMP.getDisplayName()), true);
      });
    }
    return Command.SINGLE_SUCCESS;
  }

  private static int growSlotForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                       String slot, int amount) {

    if (accumulateSlotModifier(playerMP, slot, amount)) {
      source.sendSuccess(() -> Component.translatable("commands.curios.add.success", amount, slot,
          playerMP.getDisplayName()), true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static int shrinkSlotForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                         String slot, int amount) {
    if (accumulateSlotModifier(playerMP, slot, -amount)) {
      source.sendSuccess(
          () -> Component.translatable("commands.curios.remove.success", amount, slot,
              playerMP.getDisplayName()), true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static int dropSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                        String slot) {
    ICuriosItemHandler curiosInventory = CuriosApi.getCuriosInventoryOrNull(playerMP);

    if (curiosInventory != null) {
      Map<String, ICurioStacksHandler> curios = curiosInventory.getCurios();

      if (!slot.isEmpty()) {
        ICurioStacksHandler stacks = curios.get(slot);

        if (stacks != null) {
          drop(stacks, playerMP);
          source.sendSuccess(() -> Component.translatable("commands.curios.drop.success", slot,
              playerMP.getDisplayName()), true);
        }
      } else {

        for (ICurioStacksHandler value : curios.values()) {
          drop(value, playerMP);
        }
        source.sendSuccess(() -> Component.translatable("commands.curios.dropAll.success",
            playerMP.getDisplayName()), true);
      }
    }
    return Command.SINGLE_SUCCESS;
  }

  private static void drop(ICurioStacksHandler stacksHandler, ServerPlayer serverPlayer) {

    for (int i = 0; i < stacksHandler.getSlots(); i++) {
      ItemStack stack1 = stacksHandler.getStacks().getStackInSlot(i);
      stacksHandler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
      ItemStack stack2 = stacksHandler.getCosmeticStacks().getStackInSlot(i);
      stacksHandler.getCosmeticStacks().setStackInSlot(i, ItemStack.EMPTY);

      if (!stack1.isEmpty()) {
        serverPlayer.drop(stack1, true, Prediction.SERVER_ONLY);
      }

      if (!stack2.isEmpty()) {
        serverPlayer.drop(stack2, true, Prediction.SERVER_ONLY);
      }
    }
  }

  private static int clearSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP,
                                         String slot) {
    ICuriosItemHandler curiosInventory = CuriosApi.getCuriosInventoryOrNull(playerMP);

    if (curiosInventory != null) {
      Map<String, ICurioStacksHandler> curios = curiosInventory.getCurios();

      if (!slot.isEmpty()) {
        ICurioStacksHandler stacks = curios.get(slot);

        if (stacks != null) {
          clear(stacks);
          source.sendSuccess(() -> Component.translatable("commands.curios.clear.success", slot,
              playerMP.getDisplayName()), true);
        }
      } else {

        for (ICurioStacksHandler value : curios.values()) {
          clear(value);
        }
        source.sendSuccess(() -> Component.translatable("commands.curios.clearAll.success",
            playerMP.getDisplayName()), true);
      }
    }
    return Command.SINGLE_SUCCESS;
  }

  private static int resetSlotsForPlayer(CommandSourceStack source, ServerPlayer playerMP) {
    ICuriosItemHandler curiosInventory = CuriosApi.getCuriosInventoryOrNull(playerMP);

    if (curiosInventory != null) {
      curiosInventory.reset();
      PacketDistributor.sendToPlayersTrackingEntityAndSelf(playerMP,
          new SPacketSyncCurios(playerMP.getId(), curiosInventory.getCurios()));
      source.sendSuccess(
          () -> Component.translatable("commands.curios.reset.success", playerMP.getDisplayName()),
          true);
    }
    return Command.SINGLE_SUCCESS;
  }

  private static void clear(ICurioStacksHandler stacksHandler) {

    for (int i = 0; i < stacksHandler.getSlots(); i++) {
      stacksHandler.getStacks().setStackInSlot(i, ItemStack.EMPTY);
      stacksHandler.getCosmeticStacks().setStackInSlot(i, ItemStack.EMPTY);
    }
  }
}
