package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;

public class KickCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("kick")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(3))
            .then(
               Commands.argument("targets", EntityArgument.players())
                  .executes(
                     commandcontext -> kickPlayers(
                        commandcontext.getSource(),
                        EntityArgument.getPlayers(commandcontext, "targets"),
                        new TranslatableComponent("multiplayer.disconnect.kicked")
                     )
                  )
                  .then(
                     Commands.argument("reason", MessageArgument.message())
                        .executes(
                           commandcontext -> kickPlayers(
                              commandcontext.getSource(),
                              EntityArgument.getPlayers(commandcontext, "targets"),
                              MessageArgument.getMessage(commandcontext, "reason")
                           )
                        )
                  )
            )
      );
   }

   private static int kickPlayers(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection, Component component) {
      for (ServerPlayer serverplayer : collection) {
         serverplayer.connection.disconnect(component);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.kick.success", serverplayer.getDisplayName(), component), true);
      }

      return collection.size();
   }
}
