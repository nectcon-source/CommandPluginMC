package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.GameType;

import javax.annotation.Nullable;

public class SpectateCommand {
   private static final SimpleCommandExceptionType ERROR_SELF = new SimpleCommandExceptionType(new TranslatableComponent("commands.spectate.self"));
   private static final DynamicCommandExceptionType ERROR_NOT_SPECTATOR = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.spectate.not_spectator", object)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("spectate")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .executes(commandcontext -> spectate(commandcontext.getSource(), null, commandcontext.getSource().getPlayerOrException()))
            .then(
               Commands.argument("target", EntityArgument.entity())
                  .executes(
                     commandcontext -> spectate(
                        commandcontext.getSource(), EntityArgument.getEntity(commandcontext, "target"), commandcontext.getSource().getPlayerOrException()
                     )
                  )
                  .then(
                     Commands.argument("player", EntityArgument.player())
                        .executes(
                           commandcontext -> spectate(
                              commandcontext.getSource(),
                              EntityArgument.getEntity(commandcontext, "target"),
                              EntityArgument.getPlayer(commandcontext, "player")
                           )
                        )
                  )
            )
      );
   }

   private static int spectate(CommandSourceStack commandsourcestack, @Nullable Entity entity, ServerPlayer serverplayer) throws CommandSyntaxException {
      if (serverplayer == entity) {
         throw ERROR_SELF.create();
      } else if (serverplayer.gameMode.getGameModeForPlayer() != GameType.SPECTATOR) {
         throw ERROR_NOT_SPECTATOR.create(serverplayer.getDisplayName());
      } else {
         serverplayer.setCamera(entity);
         if (entity != null) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.spectate.success.started", entity.getDisplayName()), false);
         } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.spectate.success.stopped"), false);
         }

         return 1;
      }
   }
}
