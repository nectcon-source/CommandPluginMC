package fun.cactus.CommandPluginMC.commands;

import com.mojang.authlib.GameProfile;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.GameProfileArgument;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.players.UserBanList;

import java.util.Collection;

public class PardonCommand {
   private static final SimpleCommandExceptionType ERROR_NOT_BANNED = new SimpleCommandExceptionType(new TranslatableComponent("commands.pardon.failed"));

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("pardon")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(3))
            .then(
               Commands.argument("targets", GameProfileArgument.gameProfile())
                  .suggests(
                     (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggest(
                        commandcontext.getSource().getServer().getPlayerList().getBans().getUserList(), suggestionsbuilder
                     )
                  )
                  .executes(commandcontext -> pardonPlayers(commandcontext.getSource(), GameProfileArgument.getGameProfiles(commandcontext, "targets")))
            )
      );
   }

   private static int pardonPlayers(CommandSourceStack commandsourcestack, Collection<GameProfile> collection) throws CommandSyntaxException {
      UserBanList userbanlist = commandsourcestack.getServer().getPlayerList().getBans();
      int i = 0;

      for (GameProfile gameprofile : collection) {
         if (userbanlist.isBanned(gameprofile)) {
            userbanlist.remove(gameprofile);
            i++;
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.pardon.success", ComponentUtils.getDisplayName(gameprofile)), true);
         }
      }

      if (i == 0) {
         throw ERROR_NOT_BANNED.create();
      } else {
         return i;
      }
   }
}
