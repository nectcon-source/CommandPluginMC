package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.HttpUtil;

public class PublishCommand {
   private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.publish.failed"));
   private static final DynamicCommandExceptionType ERROR_ALREADY_PUBLISHED = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.publish.alreadyPublished", object)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("publish")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(4))
            .executes(commandcontext -> publish(commandcontext.getSource(), HttpUtil.getAvailablePort()))
            .then(
               Commands.argument("port", IntegerArgumentType.integer(0, 65535))
                  .executes(commandcontext -> publish(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "port")))
            )
      );
   }

   private static int publish(CommandSourceStack commandsourcestack, int i) throws CommandSyntaxException {
      if (commandsourcestack.getServer().isPublished()) {
         throw ERROR_ALREADY_PUBLISHED.create(commandsourcestack.getServer().getPort());
      } else if (!commandsourcestack.getServer().publishServer(commandsourcestack.getServer().getDefaultGameType(), false, i)) {
         throw ERROR_FAILED.create();
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.publish.success", i), true);
         return i;
      }
   }
}
