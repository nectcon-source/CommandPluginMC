package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.ToIntFunction;

public class ExperienceCommand {
    private static final SimpleCommandExceptionType ERROR_SET_POINTS_INVALID = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.experience.set.points.invalid")
    );

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        LiteralCommandNode<CommandSourceStack> literalcommandnode = commanddispatcher.register(
                Commands.literal("experience")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(
                                Commands.literal("add")
                                        .then(
                                                Commands.argument("targets", EntityArgument.players())
                                                        .then(
                                                                Commands.argument("amount", IntegerArgumentType.integer())
                                                                        .executes(
                                                                                commandcontext -> addExperience(
                                                                                        commandcontext.getSource(),
                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                        IntegerArgumentType.getInteger(commandcontext, "amount"),
                                                                                        Type.POINTS
                                                                                )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("points")
                                                                                        .executes(
                                                                                                commandcontext -> addExperience(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        IntegerArgumentType.getInteger(commandcontext, "amount"),
                                                                                                        Type.POINTS
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("levels")
                                                                                        .executes(
                                                                                                commandcontext -> addExperience(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        IntegerArgumentType.getInteger(commandcontext, "amount"),
                                                                                                        Type.LEVELS
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("set")
                                        .then(
                                                Commands.argument("targets", EntityArgument.players())
                                                        .then(
                                                                Commands.argument("amount", IntegerArgumentType.integer(0))
                                                                        .executes(
                                                                                commandcontext -> setExperience(
                                                                                        commandcontext.getSource(),
                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                        IntegerArgumentType.getInteger(commandcontext, "amount"),
                                                                                        Type.POINTS
                                                                                )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("points")
                                                                                        .executes(
                                                                                                commandcontext -> setExperience(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        IntegerArgumentType.getInteger(commandcontext, "amount"),
                                                                                                        Type.POINTS
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("levels")
                                                                                        .executes(
                                                                                                commandcontext -> setExperience(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        IntegerArgumentType.getInteger(commandcontext, "amount"),
                                                                                                        Type.LEVELS
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("query")
                                        .then(
                                                Commands.argument("targets", EntityArgument.player())
                                                        .then(
                                                                Commands.literal("points")
                                                                        .executes(
                                                                                commandcontext -> queryExperience(
                                                                                        commandcontext.getSource(), EntityArgument.getPlayer(commandcontext, "targets"), Type.POINTS
                                                                                )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("levels")
                                                                        .executes(
                                                                                commandcontext -> queryExperience(
                                                                                        commandcontext.getSource(), EntityArgument.getPlayer(commandcontext, "targets"), Type.LEVELS
                                                                                )
                                                                        )
                                                        )
                                        )
                        )
        );
        commanddispatcher.register(Commands.literal("xp").requires(commandsourcestack -> commandsourcestack.hasPermission(2)).redirect(literalcommandnode));
    }

    private static int queryExperience(CommandSourceStack commandsourcestack, ServerPlayer serverplayer, Type experiencecommand$type) {
        int i = experiencecommand$type.query.applyAsInt(serverplayer);
        commandsourcestack.sendSuccess(
                new TranslatableComponent("commands.experience.query." + experiencecommand$type.name, serverplayer.getDisplayName(), i), false
        );
        return i;
    }

    private static int addExperience(
            CommandSourceStack commandsourcestack, Collection<? extends ServerPlayer> collection, int i, Type experiencecommand$type
    ) {
        for (ServerPlayer serverplayer : collection) {
            experiencecommand$type.add.accept(serverplayer, i);
        }

        if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent(
                            "commands.experience.add." + experiencecommand$type.name + ".success.single", i, collection.iterator().next().getDisplayName()
                    ),
                    true
            );
        } else {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.experience.add." + experiencecommand$type.name + ".success.multiple", i, collection.size()), true
            );
        }

        return collection.size();
    }

    private static int setExperience(
            CommandSourceStack commandsourcestack, Collection<? extends ServerPlayer> collection, int i, Type experiencecommand$type
    ) throws CommandSyntaxException {
        int j = 0;

        for (ServerPlayer serverplayer : collection) {
            if (experiencecommand$type.set.test(serverplayer, i)) {
                j++;
            }
        }

        if (j == 0) {
            throw ERROR_SET_POINTS_INVALID.create();
        } else {
            if (collection.size() == 1) {
                commandsourcestack.sendSuccess(
                        new TranslatableComponent(
                                "commands.experience.set." + experiencecommand$type.name + ".success.single", i, collection.iterator().next().getDisplayName()
                        ),
                        true
                );
            } else {
                commandsourcestack.sendSuccess(
                        new TranslatableComponent("commands.experience.set." + experiencecommand$type.name + ".success.multiple", i, collection.size()), true
                );
            }

            return collection.size();
        }
    }

    static enum Type {
        POINTS("points", Player::giveExperiencePoints, (serverplayer, integer) -> {
            if (integer >= serverplayer.getXpNeededForNextLevel()) {
                return false;
            } else {
                serverplayer.setExperiencePoints(integer);
                return true;
            }
        }, serverplayer -> Mth.floor(serverplayer.experienceProgress * serverplayer.getXpNeededForNextLevel())),
        LEVELS("levels", ServerPlayer::giveExperienceLevels, (serverplayer, integer) -> {
            serverplayer.setExperienceLevels(integer);
            return true;
        }, serverplayer -> serverplayer.experienceLevel);

        public final BiConsumer<ServerPlayer, Integer> add;
        public final BiPredicate<ServerPlayer, Integer> set;
        public final String name;
        private final ToIntFunction<ServerPlayer> query;

        private Type(
                String s1, BiConsumer<ServerPlayer, Integer> biconsumer, BiPredicate<ServerPlayer, Integer> bipredicate, ToIntFunction<ServerPlayer> tointfunction
        ) {
            this.add = biconsumer;
            this.name = s1;
            this.set = bipredicate;
            this.query = tointfunction;
        }
    }
}
