package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.game.clientbound.player.ClientboundSetTitlesPacket;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.Locale;

public class TitleCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("title")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("targets", EntityArgument.players())
                  .then(
                     Commands.literal("clear")
                        .executes(commandcontext -> clearTitle(commandcontext.getSource(), EntityArgument.getPlayers(commandcontext, "targets")))
                  )
                  .then(
                     Commands.literal("reset")
                        .executes(commandcontext -> resetTitle(commandcontext.getSource(), EntityArgument.getPlayers(commandcontext, "targets")))
                  )
                  .then(
                     Commands.literal("title")
                        .then(
                           Commands.argument("title", ComponentArgument.textComponent())
                              .executes(
                                 commandcontext -> showTitle(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    ComponentArgument.getComponent(commandcontext, "title"),
                                    ClientboundSetTitlesPacket.Type.TITLE
                                 )
                              )
                        )
                  )
                  .then(
                     Commands.literal("subtitle")
                        .then(
                           Commands.argument("title", ComponentArgument.textComponent())
                              .executes(
                                 commandcontext -> showTitle(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    ComponentArgument.getComponent(commandcontext, "title"),
                                    ClientboundSetTitlesPacket.Type.SUBTITLE
                                 )
                              )
                        )
                  )
                  .then(
                     Commands.literal("actionbar")
                        .then(
                           Commands.argument("title", ComponentArgument.textComponent())
                              .executes(
                                 commandcontext -> showTitle(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    ComponentArgument.getComponent(commandcontext, "title"),
                                    ClientboundSetTitlesPacket.Type.ACTIONBAR
                                 )
                              )
                        )
                  )
                  .then(
                     Commands.literal("times")
                        .then(
                           Commands.argument("fadeIn", IntegerArgumentType.integer(0))
                              .then(
                                 Commands.argument("stay", IntegerArgumentType.integer(0))
                                    .then(
                                       Commands.argument("fadeOut", IntegerArgumentType.integer(0))
                                          .executes(
                                             commandcontext -> setTimes(
                                                commandcontext.getSource(),
                                                EntityArgument.getPlayers(commandcontext, "targets"),
                                                IntegerArgumentType.getInteger(commandcontext, "fadeIn"),
                                                IntegerArgumentType.getInteger(commandcontext, "stay"),
                                                IntegerArgumentType.getInteger(commandcontext, "fadeOut")
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static int clearTitle(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection) {
      ClientboundSetTitlesPacket clientboundsettitlespacket = new ClientboundSetTitlesPacket(ClientboundSetTitlesPacket.Type.CLEAR, null);

      for (ServerPlayer serverplayer : collection) {
         serverplayer.connection.send(clientboundsettitlespacket);
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.title.cleared.single", collection.iterator().next().getDisplayName()), true);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.title.cleared.multiple", collection.size()), true);
      }

      return collection.size();
   }

   private static int resetTitle(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection) {
      ClientboundSetTitlesPacket clientboundsettitlespacket = new ClientboundSetTitlesPacket(ClientboundSetTitlesPacket.Type.RESET, null);

      for (ServerPlayer serverplayer : collection) {
         serverplayer.connection.send(clientboundsettitlespacket);
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.title.reset.single", collection.iterator().next().getDisplayName()), true);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.title.reset.multiple", collection.size()), true);
      }

      return collection.size();
   }

   private static int showTitle(
      CommandSourceStack commandsourcestack,
      Collection<ServerPlayer> collection,
      Component component,
      ClientboundSetTitlesPacket.Type clientboundsettitlespacket$type
   ) throws CommandSyntaxException {
      for (ServerPlayer serverplayer : collection) {
         serverplayer.connection
            .send(
               new ClientboundSetTitlesPacket(clientboundsettitlespacket$type, ComponentUtils.updateForEntity(commandsourcestack, component, serverplayer, 0))
            );
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.title.show." + clientboundsettitlespacket$type.name().toLowerCase(Locale.ROOT) + ".single",
               collection.iterator().next().getDisplayName()
            ),
            true
         );
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.title.show." + clientboundsettitlespacket$type.name().toLowerCase(Locale.ROOT) + ".multiple", collection.size()),
            true
         );
      }

      return collection.size();
   }

   private static int setTimes(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection, int i, int j, int k) {
      ClientboundSetTitlesPacket clientboundsettitlespacket = new ClientboundSetTitlesPacket(i, j, k);

      for (ServerPlayer serverplayer : collection) {
         serverplayer.connection.send(clientboundsettitlespacket);
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.title.times.single", collection.iterator().next().getDisplayName()), true);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.title.times.multiple", collection.size()), true);
      }

      return collection.size();
   }
}
