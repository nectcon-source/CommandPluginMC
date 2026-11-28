package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;

import java.util.Collection;
import java.util.UUID;
import java.util.function.Consumer;

public class MsgCommand {
    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        LiteralCommandNode<CommandSourceStack> literalcommandnode = commanddispatcher.register(
                Commands.literal("msg")
                        .then(
                                Commands.argument("targets", EntityArgument.players())
                                        .then(
                                                Commands.argument("message", MessageArgument.message())
                                                        .executes(
                                                                commandcontext -> sendMessage(
                                                                        commandcontext.getSource(),
                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                        MessageArgument.getMessage(commandcontext, "message")
                                                                )
                                                        )
                                        )
                        )
        );
        commanddispatcher.register(Commands.literal("tell").redirect(literalcommandnode));
        commanddispatcher.register(Commands.literal("w").redirect(literalcommandnode));
    }

    private static int sendMessage(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection, Component component) {
        UUID uuid = commandsourcestack.getEntity() == null ? Util.NIL_UUID : commandsourcestack.getEntity().getUUID();
        Entity entity = commandsourcestack.getEntity();
        Consumer<Component> consumer;
        if (entity instanceof ServerPlayer) {
            ServerPlayer serverplayer = (ServerPlayer) entity;
            consumer = component2 -> serverplayer.sendMessage(
                    new TranslatableComponent("commands.message.display.outgoing", component2, component)
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                    serverplayer.getUUID()
            );
        } else {
            consumer = component2 -> commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.message.display.outgoing", component2, component)
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                    false
            );
        }

        for (ServerPlayer serverplayer1 : collection) {
            consumer.accept(serverplayer1.getDisplayName());
            serverplayer1.sendMessage(
                    new TranslatableComponent("commands.message.display.incoming", commandsourcestack.getDisplayName(), component)
                            .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC),
                    uuid
            );
        }

        return collection.size();
    }
}
