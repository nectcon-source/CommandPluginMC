package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;

import java.util.Collection;
import java.util.Collections;

public class GameModeCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("gamemode").requires(commandsourcestack -> commandsourcestack.hasPermission(2));

      for (GameType gametype : GameType.values()) {
         if (gametype != GameType.NOT_SET) {
            literalargumentbuilder.then(
               Commands.literal(gametype.getName())
                  .executes(commandcontext -> setMode(commandcontext, Collections.singleton(commandcontext.getSource().getPlayerOrException()), gametype))
                  .then(
                     Commands.argument("target", EntityArgument.players())
                        .executes(commandcontext -> setMode(commandcontext, EntityArgument.getPlayers(commandcontext, "target"), gametype))
                  )
            );
         }
      }

      commanddispatcher.register(literalargumentbuilder);
   }

   private static void logGamemodeChange(CommandSourceStack commandsourcestack, ServerPlayer serverplayer, GameType gametype) {
      Component component = new TranslatableComponent("gameMode." + gametype.getName());
      if (commandsourcestack.getEntity() == serverplayer) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.gamemode.success.self", component), true);
      } else {
         if (commandsourcestack.getLevel().getGameRules().getBoolean(GameRules.RULE_SENDCOMMANDFEEDBACK)) {
            serverplayer.sendMessage(new TranslatableComponent("gameMode.changed", component), Util.NIL_UUID);
         }

         commandsourcestack.sendSuccess(new TranslatableComponent("commands.gamemode.success.other", serverplayer.getDisplayName(), component), true);
      }
   }

   private static int setMode(CommandContext<CommandSourceStack> commandcontext, Collection<ServerPlayer> collection, GameType gametype) {
      int i = 0;

      for (ServerPlayer serverplayer : collection) {
         if (serverplayer.gameMode.getGameModeForPlayer() != gametype) {
            serverplayer.setGameMode(gametype);
            logGamemodeChange(commandcontext.getSource(), serverplayer, gametype);
            i++;
         }
      }

      return i;
   }
}
