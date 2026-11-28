package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Iterables;
import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.players.BanListEntry;
import net.minecraft.server.players.PlayerList;

import java.util.Collection;

public class BanListCommands {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("banlist")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(3))
            .executes(
               commandcontext -> {
                  PlayerList playerlist = commandcontext.getSource().getServer().getPlayerList();
                  return showList(
                     commandcontext.getSource(), Lists.newArrayList(Iterables.concat(playerlist.getBans().getEntries(), playerlist.getIpBans().getEntries()))
                  );
               }
            )
            .then(
               Commands.literal("ips")
                  .executes(
                     commandcontext -> showList(commandcontext.getSource(), commandcontext.getSource().getServer().getPlayerList().getIpBans().getEntries())
                  )
            )
            .then(
               Commands.literal("players")
                  .executes(
                     commandcontext -> showList(commandcontext.getSource(), commandcontext.getSource().getServer().getPlayerList().getBans().getEntries())
                  )
            )
      );
   }

   private static int showList(CommandSourceStack commandsourcestack, Collection<? extends BanListEntry<?>> collection) {
      if (collection.isEmpty()) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.banlist.none"), false);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.banlist.list", collection.size()), false);

         for (BanListEntry banlistentry : collection) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.banlist.entry", banlistentry.getDisplayName(), banlistentry.getSource(), banlistentry.getReason()), false
            );
         }
      }

      return collection.size();
   }
}
