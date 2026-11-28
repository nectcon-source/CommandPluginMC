package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Iterables;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ParseResults;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

import java.util.Map;

public class HelpCommand {
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.help.failed"));

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(Commands.literal("help").executes(commandcontext -> {
            Map<CommandNode<CommandSourceStack>, String> map = commanddispatcher.getSmartUsage(commanddispatcher.getRoot(), commandcontext.getSource());

            for (String s : map.values()) {
                commandcontext.getSource().sendSuccess(new TextComponent("/" + s), false);
            }

            return map.size();
        }).then(Commands.argument("command", StringArgumentType.greedyString()).executes(commandcontext -> {
            ParseResults<CommandSourceStack> parseresults = commanddispatcher.parse(StringArgumentType.getString(commandcontext, "command"), commandcontext.getSource());
            if (parseresults.context().getNodes().isEmpty()) {
                throw ERROR_FAILED.create();
            } else {
                Map<CommandNode<CommandSourceStack>, String> map = commanddispatcher.getSmartUsage(Iterables.getLast(parseresults.context().getNodes()).node(), commandcontext.getSource());

                for (String s : map.values()) {
                    commandcontext.getSource().sendSuccess(new TextComponent("/" + parseresults.reader().getString() + " " + s), false);
                }

                return map.size();
            }
        })));
    }
}
