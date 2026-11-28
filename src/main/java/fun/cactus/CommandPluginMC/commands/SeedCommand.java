package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.*;

public class SeedCommand {
    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {register(commanddispatcher,true);}

        public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher, boolean flag) {
      commanddispatcher.register(
         Commands.literal("seed")
            .requires(commandsourcestack -> !flag || commandsourcestack.hasPermission(2))
            .executes(
               commandcontext -> {
                  long i = commandcontext.getSource().getLevel().getSeed();
                  Component component = ComponentUtils.wrapInSquareBrackets(
                     new TextComponent(String.valueOf(i))
                        .withStyle(
                           style -> style.withColor(ChatFormatting.GREEN)
                              .withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, String.valueOf(i)))
                              .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TranslatableComponent("chat.copy.click")))
                              .withInsertion(String.valueOf(i))
                        )
                  );
                  commandcontext.getSource().sendSuccess(new TranslatableComponent("commands.seed.success", component), false);
                  return (int)i;
               }
            )
      );
   }
}
