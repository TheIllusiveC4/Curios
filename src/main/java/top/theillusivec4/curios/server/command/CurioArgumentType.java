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

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Arrays;
import java.util.Collection;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.type.ISlotType;

public class CurioArgumentType implements SerializableArgument.ContextFree<String> {

  public static final CurioArgumentType INSTANCE = new CurioArgumentType();
  public static final SerializableArgument.Type<CurioArgumentType> TYPE =
      SerializableArgument.singletonType(INSTANCE);

  private static final Collection<String> EXAMPLES = Arrays.asList("ring", "head");
  private static final DynamicCommandExceptionType UNKNOWN_TYPE = new DynamicCommandExceptionType(
      type -> Component.translatable("argument.curios.type.unknown", type));

  public static ArgumentType<String> slot() {
    return INSTANCE.toBrigadier();
  }

  public static String getSlot(CommandContext<CommandSourceStack> context, String name) {
    return context.getArgument(name, String.class);
  }

  @Override
  public SerializableArgument.Type<CurioArgumentType> type() {
    return TYPE;
  }

  @Override
  public CompletableFuture<Suggestions> listSuggestions(
      CommandContext<? extends SuggestionContext> context,
      SuggestionsBuilder builder) {
    return SuggestionContext.suggest(CuriosSlotTypes.getSlotTypes().values().stream().map(
        ISlotType::getId), builder);
  }

  @Override
  public Collection<String> getExamples() {
    return EXAMPLES;
  }

  @Override
  public String parse(StringReader reader) throws CommandSyntaxException {
    String s = reader.readUnquotedString();

    if (CuriosSlotTypes.getSlotType(s) == null) {
      throw UNKNOWN_TYPE.create(s);
    } else {
      return s;
    }
  }
}