package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.TextFilter;
import net.minecraft.world.entity.Entity;

public class EmoteCommands {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("me")
            .then(
               Commands.argument("action", StringArgumentType.greedyString())
                  .executes(
                     commandcontext -> {
                        String s = StringArgumentType.getString(commandcontext, "action");
                        Entity entity = commandcontext.getSource().getEntity();
                        MinecraftServer minecraftserver = commandcontext.getSource().getServer();
                        if (entity != null) {
                           if (entity instanceof ServerPlayer) {
                              TextFilter textfilter = ((ServerPlayer)entity).getTextFilter();
                              if (textfilter != null) {
                                 textfilter.processStreamMessage(s)
                                    .thenAcceptAsync(
                                       optional -> optional.ifPresent(
                                          s1 -> minecraftserver.getPlayerList()
                                             .broadcastMessage(createMessage(commandcontext, s1), ChatType.CHAT, entity.getUUID())
                                       ),
                                       minecraftserver
                                    );
                                 return 1;
                              }
                           }

                           minecraftserver.getPlayerList().broadcastMessage(createMessage(commandcontext, s), ChatType.CHAT, entity.getUUID());
                        } else {
                           minecraftserver.getPlayerList().broadcastMessage(createMessage(commandcontext, s), ChatType.SYSTEM, Util.NIL_UUID);
                        }

                        return 1;
                     }
                  )
            )
      );
   }

   private static Component createMessage(CommandContext<CommandSourceStack> commandcontext, String s) {
      return new TranslatableComponent("chat.type.emote", commandcontext.getSource().getDisplayName(), s);
   }
}
