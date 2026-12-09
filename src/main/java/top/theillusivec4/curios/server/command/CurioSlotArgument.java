package top.theillusivec4.curios.server.command;

import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.commands.ParseContext;
import net.minecraft.commands.arguments.SerializableArgument;
import net.minecraft.commands.suggestions.SuggestionContext;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.NullMarked;
import top.theillusivec4.curios.api.CuriosSlotTypes;
import top.theillusivec4.curios.api.type.ISlotType;

@NullMarked
public class CurioSlotArgument implements SerializableArgument<String> {

  public static final CurioSlotArgument INSTANCE = new CurioSlotArgument();
  public static final SerializableArgument.Type<CurioSlotArgument> TYPE = SerializableArgument.singletonType(INSTANCE);

  private static final Collection<String>
      EXAMPLES = List.of("ring", "necklace", "charm");
  private static final DynamicCommandExceptionType UNKNOWN_TYPE = new DynamicCommandExceptionType(
      type -> Component.translatable("argument.curios.type.unknown", type));

  public static ArgumentType<String> curioSlot() {
    return INSTANCE.toBrigadier();
  }

  public static String getCurioSlot(CommandContext<?> context, String name) {
    return context.getArgument(name, String.class);
  }

  @Override
  public String parse(StringReader reader, ParseContext context) throws CommandSyntaxException {
    String s = reader.readUnquotedString();

    if (CuriosSlotTypes.getSlotType(s) == null) {
      throw UNKNOWN_TYPE.create(s);
    } else {
      return s;
    }
  }

  @Override
  public CompletableFuture<Suggestions> listSuggestions(
      CommandContext<? extends SuggestionContext> context, SuggestionsBuilder builder) {

    for (ISlotType value : CuriosSlotTypes.getSlotTypes().values()) {
      builder.suggest(value.getId());
    }
    return builder.buildFuture();
  }

  @Override
  public Type<? extends SerializableArgument<String>> type() {
    return TYPE;
  }

  @Override
  public Collection<String> getExamples() {
    return EXAMPLES;
  }
}
