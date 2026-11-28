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
   public static void register(CommandDispatcher<CommandSourceStack> register) {
      LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("defaultgamemode")
              .requires(stack -> stack.hasPermission(2));

      for (GameType gametype : GameType.values()) {
         if (gametype != GameType.NOT_SET) {
            literalargumentbuilder.then(Commands.literal(gametype.getName())
                    .executes(ctx -> setMode(ctx.getSource(), gametype)));
         }
      }

      register.register(literalargumentbuilder);
   }

   private static int setMode(CommandSourceStack stack, GameType gametype) {
      int i = 0;
      MinecraftServer minecraftserver = stack.getServer();
      minecraftserver.setDefaultGameType(gametype);
      if (minecraftserver.getForceGameType()) {
         for (ServerPlayer serverplayer : minecraftserver.getPlayerList().getPlayers()) {
            if (serverplayer.gameMode.getGameModeForPlayer() != gametype) {
               serverplayer.setGameMode(gametype);
               i++;
            }
         }
      }

      stack.sendSuccess(new TranslatableComponent("commands.defaultgamemode.success", gametype.getDisplayName()), true);
      return i;
   }
}
