package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;

public class DefaultGameModeCommands {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("defaultgamemode").requires(commandsourcestack -> commandsourcestack.hasPermission(2));

      for (GameType gametype : GameType.values()) {
         if (gametype != GameType.NOT_SET) {
            literalargumentbuilder.then(Commands.literal(gametype.getName()).executes(commandcontext -> setMode(commandcontext.getSource(), gametype)));
         }
      }

      commanddispatcher.register(literalargumentbuilder);
   }

   private static int setMode(CommandSourceStack commandsourcestack, GameType gametype) {
      int i = 0;
      MinecraftServer minecraftserver = commandsourcestack.getServer();
      minecraftserver.setDefaultGameType(gametype);
      if (minecraftserver.getForceGameType()) {
         for (ServerPlayer serverplayer : minecraftserver.getPlayerList().getPlayers()) {
            if (serverplayer.gameMode.getGameModeForPlayer() != gametype) {
               serverplayer.setGameMode(gametype);
               i++;
            }
         }
      }

      commandsourcestack.sendSuccess(new TranslatableComponent("commands.defaultgamemode.success", gametype.getDisplayName()), true);
      return i;
   }
}
