package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandFunction;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.item.FunctionArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.ServerFunctionManager;

import java.util.Collection;

public class FunctionCommand {
   public static final SuggestionProvider<CommandSourceStack> SUGGEST_FUNCTION = (commandcontext, suggestionsbuilder) -> {
      ServerFunctionManager serverfunctionmanager = commandcontext.getSource().getServer().getFunctions();
      SharedSuggestionProvider.suggestResource(serverfunctionmanager.getTagNames(), suggestionsbuilder, "#");
      return SharedSuggestionProvider.suggestResource(serverfunctionmanager.getFunctionNames(), suggestionsbuilder);
   };

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("function")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("name", FunctionArgument.functions())
                  .suggests(SUGGEST_FUNCTION)
                  .executes(commandcontext -> runFunction(commandcontext.getSource(), FunctionArgument.getFunctions(commandcontext, "name")))
            )
      );
   }

   private static int runFunction(CommandSourceStack commandsourcestack, Collection<CommandFunction> collection) {
      int i = 0;

      for (CommandFunction commandfunction : collection) {
         i += commandsourcestack.getServer().getFunctions().execute(commandfunction, commandsourcestack.withSuppressedOutput().withMaximumPermission(2));
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.function.success.single", i, collection.iterator().next().getId()), true);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.function.success.multiple", i, collection.size()), true);
      }

      return i;
   }
}
