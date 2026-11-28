package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.*;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.PlayerTeam;

import java.util.List;

public class TeamMsgCommand {
   private static final Style SUGGEST_STYLE = Style.EMPTY
      .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TranslatableComponent("chat.type.team.hover")))
      .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/teammsg "));
   private static final SimpleCommandExceptionType ERROR_NOT_ON_TEAM = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.teammsg.failed.noteam")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      LiteralCommandNode<CommandSourceStack> literalcommandnode = commanddispatcher.register(
         Commands.literal("teammsg")
            .then(
               Commands.argument("message", MessageArgument.message())
                  .executes(commandcontext -> sendMessage(commandcontext.getSource(), MessageArgument.getMessage(commandcontext, "message")))
            )
      );
      commanddispatcher.register(Commands.literal("tm").redirect(literalcommandnode));
   }

   private static int sendMessage(CommandSourceStack commandsourcestack, Component component) throws CommandSyntaxException {
      Entity entity = commandsourcestack.getEntityOrException();
      PlayerTeam playerteam = (PlayerTeam)entity.getTeam();
      if (playerteam == null) {
         throw ERROR_NOT_ON_TEAM.create();
      } else {
         Component component1 = playerteam.getFormattedDisplayName().withStyle(SUGGEST_STYLE);
         List<ServerPlayer> list = commandsourcestack.getServer().getPlayerList().getPlayers();

         for (ServerPlayer serverplayer : list) {
            if (serverplayer == entity) {
               serverplayer.sendMessage(
                  new TranslatableComponent("chat.type.team.sent", component1, commandsourcestack.getDisplayName(), component), entity.getUUID()
               );
            } else if (serverplayer.getTeam() == playerteam) {
               serverplayer.sendMessage(
                  new TranslatableComponent("chat.type.team.text", component1, commandsourcestack.getDisplayName(), component), entity.getUUID()
               );
            }
         }

         return list.size();
      }
   }
}
