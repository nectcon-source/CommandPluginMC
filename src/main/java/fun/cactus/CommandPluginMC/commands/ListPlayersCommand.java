package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.world.entity.player.Player;

import java.util.List;
import java.util.function.Function;

public class ListPlayersCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("list")
            .executes(commandcontext -> listPlayers(commandcontext.getSource()))
            .then(Commands.literal("uuids").executes(commandcontext -> listPlayersWithUuids(commandcontext.getSource())))
      );
   }

   private static int listPlayers(CommandSourceStack commandsourcestack) {
      return format(commandsourcestack, Player::getDisplayName);
   }

   private static int listPlayersWithUuids(CommandSourceStack commandsourcestack) {
      return format(
         commandsourcestack,
         serverplayer -> new TranslatableComponent("commands.list.nameAndId", serverplayer.getName(), serverplayer.getGameProfile().getId())
      );
   }

   private static int format(CommandSourceStack commandsourcestack, Function<ServerPlayer, Component> function) {
      PlayerList playerlist = commandsourcestack.getServer().getPlayerList();
      List<ServerPlayer> list = playerlist.getPlayers();
      Component component = ComponentUtils.formatList(list, function);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.list.players", list.size(), playerlist.getMaxPlayers(), component), false);
      return list.size();
   }
}
