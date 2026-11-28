package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;

import java.util.Collection;

public class KillCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("kill")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .executes(commandcontext -> kill(commandcontext.getSource(), ImmutableList.of(commandcontext.getSource().getEntityOrException())))
            .then(
               Commands.argument("targets", EntityArgument.entities())
                  .executes(commandcontext -> kill(commandcontext.getSource(), EntityArgument.getEntities(commandcontext, "targets")))
            )
      );
   }

   private static int kill(CommandSourceStack commandsourcestack, Collection<? extends Entity> collection) {
      for (Entity entity : collection) {
         entity.kill();
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.kill.success.single", collection.iterator().next().getDisplayName()), true);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.kill.success.multiple", collection.size()), true);
      }

      return collection.size();
   }
}
