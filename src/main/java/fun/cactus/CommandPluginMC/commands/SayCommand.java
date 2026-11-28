package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;

public class SayCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("say")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("message", MessageArgument.message())
                  .executes(
                     commandcontext -> {
                        Component component = MessageArgument.getMessage(commandcontext, "message");
                        TranslatableComponent translatablecomponent = new TranslatableComponent(
                           "chat.type.announcement", commandcontext.getSource().getDisplayName(), component
                        );
                        Entity entity = commandcontext.getSource().getEntity();
                        if (entity != null) {
                           commandcontext.getSource().getServer().getPlayerList().broadcastMessage(translatablecomponent, ChatType.CHAT, entity.getUUID());
                        } else {
                           commandcontext.getSource().getServer().getPlayerList().broadcastMessage(translatablecomponent, ChatType.SYSTEM, Util.NIL_UUID);
                        }

                        return 1;
                     }
                  )
            )
      );
   }
}
