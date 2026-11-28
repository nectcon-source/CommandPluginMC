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
import net.minecraft.server.players.PlayerList;
import net.minecraft.server.players.UserWhiteList;
import net.minecraft.server.players.UserWhiteListEntry;

import java.util.Collection;

public class WhitelistCommand {
   private static final SimpleCommandExceptionType ERROR_ALREADY_ENABLED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.whitelist.alreadyOn")
   );
   private static final SimpleCommandExceptionType ERROR_ALREADY_DISABLED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.whitelist.alreadyOff")
   );
   private static final SimpleCommandExceptionType ERROR_ALREADY_WHITELISTED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.whitelist.add.failed")
   );
   private static final SimpleCommandExceptionType ERROR_NOT_WHITELISTED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.whitelist.remove.failed")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("whitelist")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(3))
            .then(Commands.literal("on").executes(commandcontext -> enableWhitelist(commandcontext.getSource())))
            .then(Commands.literal("off").executes(commandcontext -> disableWhitelist(commandcontext.getSource())))
            .then(Commands.literal("list").executes(commandcontext -> showList(commandcontext.getSource())))
            .then(
               Commands.literal("add")
                  .then(
                     Commands.argument("targets", GameProfileArgument.gameProfile())
                        .suggests(
                           (commandcontext, suggestionsbuilder) -> {
                              PlayerList playerlist = commandcontext.getSource().getServer().getPlayerList();
                              return SharedSuggestionProvider.suggest(
                                 playerlist.getPlayers()
                                    .stream()
                                    .filter(serverplayer -> !playerlist.getWhiteList().isWhiteListed(serverplayer.getGameProfile()))
                                    .map(serverplayer -> serverplayer.getGameProfile().getName()),
                                 suggestionsbuilder
                              );
                           }
                        )
                        .executes(commandcontext -> addPlayers(commandcontext.getSource(), GameProfileArgument.getGameProfiles(commandcontext, "targets")))
                  )
            )
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("targets", GameProfileArgument.gameProfile())
                        .suggests(
                           (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggest(
                              commandcontext.getSource().getServer().getPlayerList().getWhiteListNames(), suggestionsbuilder
                           )
                        )
                        .executes(commandcontext -> removePlayers(commandcontext.getSource(), GameProfileArgument.getGameProfiles(commandcontext, "targets")))
                  )
            )
            .then(Commands.literal("reload").executes(commandcontext -> reload(commandcontext.getSource())))
      );
   }

   private static int reload(CommandSourceStack commandsourcestack) {
      commandsourcestack.getServer().getPlayerList().reloadWhiteList();
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.reloaded"), true);
      commandsourcestack.getServer().kickUnlistedPlayers(commandsourcestack);
      return 1;
   }

   private static int addPlayers(CommandSourceStack commandsourcestack, Collection<GameProfile> collection) throws CommandSyntaxException {
      UserWhiteList userwhitelist = commandsourcestack.getServer().getPlayerList().getWhiteList();
      int i = 0;

      for (GameProfile gameprofile : collection) {
         if (!userwhitelist.isWhiteListed(gameprofile)) {
            UserWhiteListEntry userwhitelistentry = new UserWhiteListEntry(gameprofile);
            userwhitelist.add(userwhitelistentry);
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.add.success", ComponentUtils.getDisplayName(gameprofile)), true);
            i++;
         }
      }

      if (i == 0) {
         throw ERROR_ALREADY_WHITELISTED.create();
      } else {
         return i;
      }
   }

   private static int removePlayers(CommandSourceStack commandsourcestack, Collection<GameProfile> collection) throws CommandSyntaxException {
      UserWhiteList userwhitelist = commandsourcestack.getServer().getPlayerList().getWhiteList();
      int i = 0;

      for (GameProfile gameprofile : collection) {
         if (userwhitelist.isWhiteListed(gameprofile)) {
            UserWhiteListEntry userwhitelistentry = new UserWhiteListEntry(gameprofile);
            userwhitelist.remove(userwhitelistentry);
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.remove.success", ComponentUtils.getDisplayName(gameprofile)), true);
            i++;
         }
      }

      if (i == 0) {
         throw ERROR_NOT_WHITELISTED.create();
      } else {
         commandsourcestack.getServer().kickUnlistedPlayers(commandsourcestack);
         return i;
      }
   }

   private static int enableWhitelist(CommandSourceStack commandsourcestack) throws CommandSyntaxException {
      PlayerList playerlist = commandsourcestack.getServer().getPlayerList();
      if (playerlist.isUsingWhitelist()) {
         throw ERROR_ALREADY_ENABLED.create();
      } else {
         playerlist.setUsingWhiteList(true);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.enabled"), true);
         commandsourcestack.getServer().kickUnlistedPlayers(commandsourcestack);
         return 1;
      }
   }

   private static int disableWhitelist(CommandSourceStack commandsourcestack) throws CommandSyntaxException {
      PlayerList playerlist = commandsourcestack.getServer().getPlayerList();
      if (!playerlist.isUsingWhitelist()) {
         throw ERROR_ALREADY_DISABLED.create();
      } else {
         playerlist.setUsingWhiteList(false);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.disabled"), true);
         return 1;
      }
   }

   private static int showList(CommandSourceStack commandsourcestack) {
      String[] astring = commandsourcestack.getServer().getPlayerList().getWhiteListNames();
      if (astring.length == 0) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.none"), false);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.whitelist.list", astring.length, String.join(", ", astring)), false);
      }

      return astring.length;
   }
}
