package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.ResultConsumer;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import com.mojang.brigadier.tree.CommandNode;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.*;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.SwizzleArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.commands.BossBarCommands;
import net.minecraft.server.commands.data.DataAccessor;
import net.minecraft.server.commands.data.DataCommands;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.PredicateManager;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;

import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.OptionalInt;
import java.util.function.BiPredicate;
import java.util.function.BinaryOperator;
import java.util.function.IntFunction;

public class ExecuteCommand {
    private static final Dynamic2CommandExceptionType ERROR_AREA_TOO_LARGE = new Dynamic2CommandExceptionType(
            (object, object1) -> new TranslatableComponent("commands.execute.blocks.toobig", object, object1)
    );
    private static final SimpleCommandExceptionType ERROR_CONDITIONAL_FAILED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.execute.conditional.fail")
    );
    private static final DynamicCommandExceptionType ERROR_CONDITIONAL_FAILED_COUNT = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.execute.conditional.fail_count", object)
    );
    private static final BinaryOperator<ResultConsumer<CommandSourceStack>> CALLBACK_CHAINER = (resultconsumer, resultconsumer1) -> (commandcontext, flag, i) -> {
        resultconsumer.onCommandComplete(commandcontext, flag, i);
        resultconsumer1.onCommandComplete(commandcontext, flag, i);
    };
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_PREDICATE = (commandcontext, suggestionsbuilder) -> {
        PredicateManager predicatemanager = commandcontext.getSource().getServer().getPredicateManager();
        return SharedSuggestionProvider.suggestResource(predicatemanager.getKeys(), suggestionsbuilder);
    };

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        LiteralCommandNode<CommandSourceStack> literalcommandnode = commanddispatcher.register(
                Commands.literal("execute").requires(commandsourcestack -> commandsourcestack.hasPermission(2))
        );
        commanddispatcher.register(
                Commands.literal("execute")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(Commands.literal("run").redirect(commanddispatcher.getRoot()))
                        .then(addConditionals(literalcommandnode, Commands.literal("if"), true))
                        .then(addConditionals(literalcommandnode, Commands.literal("unless"), false))
                        .then(Commands.literal("as").then(Commands.argument("targets", EntityArgument.entities()).fork(literalcommandnode, commandcontext -> {
                            List<CommandSourceStack> list = Lists.newArrayList();

                            for (Entity entity : EntityArgument.getOptionalEntities(commandcontext, "targets")) {
                                list.add(commandcontext.getSource().withEntity(entity));
                            }

                            return list;
                        })))
                        .then(
                                Commands.literal("at")
                                        .then(
                                                Commands.argument("targets", EntityArgument.entities())
                                                        .fork(
                                                                literalcommandnode,
                                                                commandcontext -> {
                                                                    List<CommandSourceStack> list = Lists.newArrayList();

                                                                    for (Entity entity : EntityArgument.getOptionalEntities(commandcontext, "targets")) {
                                                                        list.add(
                                                                                commandcontext.getSource()
                                                                                        .withLevel((ServerLevel) entity.level)
                                                                                        .withPosition(entity.position())
                                                                                        .withRotation(entity.getRotationVector())
                                                                        );
                                                                    }

                                                                    return list;
                                                                }
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("store")
                                        .then(wrapStores(literalcommandnode, Commands.literal("result"), true))
                                        .then(wrapStores(literalcommandnode, Commands.literal("success"), false))
                        )
                        .then(
                                Commands.literal("positioned")
                                        .then(
                                                Commands.argument("pos", Vec3Argument.vec3())
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> commandcontext.getSource()
                                                                        .withPosition(Vec3Argument.getVec3(commandcontext, "pos"))
                                                                        .withAnchor(EntityAnchorArgument.Anchor.FEET)
                                                        )
                                        )
                                        .then(Commands.literal("as").then(Commands.argument("targets", EntityArgument.entities()).fork(literalcommandnode, commandcontext -> {
                                            List<CommandSourceStack> list = Lists.newArrayList();

                                            for (Entity entity : EntityArgument.getOptionalEntities(commandcontext, "targets")) {
                                                list.add(commandcontext.getSource().withPosition(entity.position()));
                                            }

                                            return list;
                                        })))
                        )
                        .then(
                                Commands.literal("rotated")
                                        .then(
                                                Commands.argument("rot", RotationArgument.rotation())
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> commandcontext.getSource()
                                                                        .withRotation(RotationArgument.getRotation(commandcontext, "rot").getRotation(commandcontext.getSource()))
                                                        )
                                        )
                                        .then(Commands.literal("as").then(Commands.argument("targets", EntityArgument.entities()).fork(literalcommandnode, commandcontext -> {
                                            List<CommandSourceStack> list = Lists.newArrayList();

                                            for (Entity entity : EntityArgument.getOptionalEntities(commandcontext, "targets")) {
                                                list.add(commandcontext.getSource().withRotation(entity.getRotationVector()));
                                            }

                                            return list;
                                        })))
                        )
                        .then(
                                Commands.literal("facing")
                                        .then(
                                                Commands.literal("entity")
                                                        .then(
                                                                Commands.argument("targets", EntityArgument.entities())
                                                                        .then(Commands.argument("anchor", EntityAnchorArgument.anchor()).fork(literalcommandnode, commandcontext -> {
                                                                            List<CommandSourceStack> list = Lists.newArrayList();
                                                                            EntityAnchorArgument.Anchor entityanchorargument$anchor = EntityAnchorArgument.getAnchor(commandcontext, "anchor");

                                                                            for (Entity entity : EntityArgument.getOptionalEntities(commandcontext, "targets")) {
                                                                                list.add(commandcontext.getSource().facing(entity, entityanchorargument$anchor));
                                                                            }

                                                                            return list;
                                                                        }))
                                                        )
                                        )
                                        .then(
                                                Commands.argument("pos", Vec3Argument.vec3())
                                                        .redirect(literalcommandnode, commandcontext -> commandcontext.getSource().facing(Vec3Argument.getVec3(commandcontext, "pos")))
                                        )
                        )
                        .then(
                                Commands.literal("align")
                                        .then(
                                                Commands.argument("axes", SwizzleArgument.swizzle())
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> commandcontext.getSource()
                                                                        .withPosition(commandcontext.getSource().getPosition().align(SwizzleArgument.getSwizzle(commandcontext, "axes")))
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("anchored")
                                        .then(
                                                Commands.argument("anchor", EntityAnchorArgument.anchor())
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> commandcontext.getSource().withAnchor(EntityAnchorArgument.getAnchor(commandcontext, "anchor"))
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("in")
                                        .then(
                                                Commands.argument("dimension", DimensionArgument.dimension())
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> commandcontext.getSource().withLevel(DimensionArgument.getDimension(commandcontext, "dimension"))
                                                        )
                                        )
                        )
        );
    }

    private static ArgumentBuilder<CommandSourceStack, ?> wrapStores(
            LiteralCommandNode<CommandSourceStack> literalcommandnode, LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder, boolean flag
    ) {
        literalargumentbuilder.then(
                Commands.literal("score")
                        .then(
                                Commands.argument("targets", ScoreHolderArgument.scoreHolders())
                                        .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                        .then(
                                                Commands.argument("objective", ObjectiveArgument.objective())
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> storeValue(
                                                                        commandcontext.getSource(),
                                                                        ScoreHolderArgument.getNamesWithDefaultWildcard(commandcontext, "targets"),
                                                                        ObjectiveArgument.getObjective(commandcontext, "objective"),
                                                                        flag
                                                                )
                                                        )
                                        )
                        )
        );
        literalargumentbuilder.then(
                Commands.literal("bossbar")
                        .then(
                                Commands.argument("id", ResourceLocationArgument.id())
                                        .suggests(BossBarCommands.SUGGEST_BOSS_BAR)
                                        .then(
                                                Commands.literal("value")
                                                        .redirect(
                                                                literalcommandnode, commandcontext -> storeValue(commandcontext.getSource(), BossBarCommands.getBossBar(commandcontext), true, flag)
                                                        )
                                        )
                                        .then(
                                                Commands.literal("max")
                                                        .redirect(
                                                                literalcommandnode,
                                                                commandcontext -> storeValue(commandcontext.getSource(), BossBarCommands.getBossBar(commandcontext), false, flag)
                                                        )
                                        )
                        )
        );

        for (DataCommands.DataProvider datacommands$dataprovider : DataCommands.TARGET_PROVIDERS) {
            datacommands$dataprovider.wrap(
                    literalargumentbuilder,
                    argumentbuilder -> argumentbuilder.then(
                            Commands.argument("path", NbtPathArgument.nbtPath())
                                    .then(
                                            Commands.literal("int")
                                                    .then(
                                                            Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                    .redirect(
                                                                            literalcommandnode,
                                                                            commandcontext -> storeData(
                                                                                    commandcontext.getSource(),
                                                                                    datacommands$dataprovider.access(commandcontext),
                                                                                    NbtPathArgument.getPath(commandcontext, "path"),
                                                                                    i -> IntTag.valueOf((int) (i * DoubleArgumentType.getDouble(commandcontext, "scale"))),
                                                                                    flag
                                                                            )
                                                                    )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("float")
                                                    .then(
                                                            Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                    .redirect(
                                                                            literalcommandnode,
                                                                            commandcontext -> storeData(
                                                                                    commandcontext.getSource(),
                                                                                    datacommands$dataprovider.access(commandcontext),
                                                                                    NbtPathArgument.getPath(commandcontext, "path"),
                                                                                    i -> FloatTag.valueOf((float) (i * DoubleArgumentType.getDouble(commandcontext, "scale"))),
                                                                                    flag
                                                                            )
                                                                    )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("short")
                                                    .then(
                                                            Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                    .redirect(
                                                                            literalcommandnode,
                                                                            commandcontext -> storeData(
                                                                                    commandcontext.getSource(),
                                                                                    datacommands$dataprovider.access(commandcontext),
                                                                                    NbtPathArgument.getPath(commandcontext, "path"),
                                                                                    i -> ShortTag.valueOf((short) (i * DoubleArgumentType.getDouble(commandcontext, "scale"))),
                                                                                    flag
                                                                            )
                                                                    )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("long")
                                                    .then(
                                                            Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                    .redirect(
                                                                            literalcommandnode,
                                                                            commandcontext -> storeData(
                                                                                    commandcontext.getSource(),
                                                                                    datacommands$dataprovider.access(commandcontext),
                                                                                    NbtPathArgument.getPath(commandcontext, "path"),
                                                                                    i -> LongTag.valueOf((long) (i * DoubleArgumentType.getDouble(commandcontext, "scale"))),
                                                                                    flag
                                                                            )
                                                                    )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("double")
                                                    .then(
                                                            Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                    .redirect(
                                                                            literalcommandnode,
                                                                            commandcontext -> storeData(
                                                                                    commandcontext.getSource(),
                                                                                    datacommands$dataprovider.access(commandcontext),
                                                                                    NbtPathArgument.getPath(commandcontext, "path"),
                                                                                    i -> DoubleTag.valueOf(i * DoubleArgumentType.getDouble(commandcontext, "scale")),
                                                                                    flag
                                                                            )
                                                                    )
                                                    )
                                    )
                                    .then(
                                            Commands.literal("byte")
                                                    .then(
                                                            Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                    .redirect(
                                                                            literalcommandnode,
                                                                            commandcontext -> storeData(
                                                                                    commandcontext.getSource(),
                                                                                    datacommands$dataprovider.access(commandcontext),
                                                                                    NbtPathArgument.getPath(commandcontext, "path"),
                                                                                    i -> ByteTag.valueOf((byte) (i * DoubleArgumentType.getDouble(commandcontext, "scale"))),
                                                                                    flag
                                                                            )
                                                                    )
                                                    )
                                    )
                    )
            );
        }

        return literalargumentbuilder;
    }

    private static CommandSourceStack storeValue(CommandSourceStack commandsourcestack, Collection<String> collection, Objective objective, boolean flag) {
        Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();
        return commandsourcestack.withCallback((commandcontext, flag2, i) -> {
            for (String s : collection) {
                Score score = scoreboard.getOrCreatePlayerScore(s, objective);
                int j = flag ? i : (flag2 ? 1 : 0);
                score.setScore(j);
            }
        }, CALLBACK_CHAINER);
    }

    private static CommandSourceStack storeValue(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, boolean flag, boolean flag1) {
        return commandsourcestack.withCallback((commandcontext, flag4, i) -> {
            int j = flag1 ? i : (flag4 ? 1 : 0);
            if (flag) {
                custombossevent.setValue(j);
            } else {
                custombossevent.setMax(j);
            }
        }, CALLBACK_CHAINER);
    }

    private static CommandSourceStack storeData(
            CommandSourceStack commandsourcestack,
            DataAccessor dataaccessor,
            NbtPathArgument.NbtPath nbtpathargument$nbtpath,
            IntFunction<Tag> intfunction,
            boolean flag
    ) {
        return commandsourcestack.withCallback((commandcontext, flag2, i) -> {
            try {
                CompoundTag compoundtag = dataaccessor.getData();
                int j = flag ? i : (flag2 ? 1 : 0);
                nbtpathargument$nbtpath.set(compoundtag, () -> intfunction.apply(j));
                dataaccessor.setData(compoundtag);
            } catch (CommandSyntaxException commandsyntaxexception) {
                // empty catch
            }
        }, CALLBACK_CHAINER);
    }

    private static ArgumentBuilder<CommandSourceStack, ?> addConditionals(
            CommandNode<CommandSourceStack> commandnode, LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder, boolean flag
    ) {
        literalargumentbuilder.then(
                        Commands.literal("block")
                                .then(
                                        Commands.argument("pos", BlockPosArgument.blockPos())
                                                .then(
                                                        addConditional(
                                                                commandnode,
                                                                Commands.argument("block", BlockPredicateArgument.blockPredicate()),
                                                                flag,
                                                                commandcontext -> BlockPredicateArgument.getBlockPredicate(commandcontext, "block")
                                                                        .test(new BlockInWorld(commandcontext.getSource().getLevel(), BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"), true))
                                                        )
                                                )
                                )
                )
                .then(
                        Commands.literal("score")
                                .then(
                                        Commands.argument("target", ScoreHolderArgument.scoreHolder())
                                                .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                .then(
                                                        Commands.argument("targetObjective", ObjectiveArgument.objective())
                                                                .then(
                                                                        Commands.literal("=")
                                                                                .then(
                                                                                        Commands.argument("source", ScoreHolderArgument.scoreHolder())
                                                                                                .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                                                                .then(
                                                                                                        addConditional(
                                                                                                                commandnode,
                                                                                                                Commands.argument("sourceObjective", ObjectiveArgument.objective()),
                                                                                                                flag,
                                                                                                                commandcontext -> checkScore(commandcontext, Integer::equals)
                                                                                                        )
                                                                                                )
                                                                                )
                                                                )
                                                                .then(
                                                                        Commands.literal("<")
                                                                                .then(
                                                                                        Commands.argument("source", ScoreHolderArgument.scoreHolder())
                                                                                                .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                                                                .then(
                                                                                                        addConditional(
                                                                                                                commandnode,
                                                                                                                Commands.argument("sourceObjective", ObjectiveArgument.objective()),
                                                                                                                flag,
                                                                                                                commandcontext -> checkScore(commandcontext, (integer, integer1) -> integer < integer1)
                                                                                                        )
                                                                                                )
                                                                                )
                                                                )
                                                                .then(
                                                                        Commands.literal("<=")
                                                                                .then(
                                                                                        Commands.argument("source", ScoreHolderArgument.scoreHolder())
                                                                                                .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                                                                .then(
                                                                                                        addConditional(
                                                                                                                commandnode,
                                                                                                                Commands.argument("sourceObjective", ObjectiveArgument.objective()),
                                                                                                                flag,
                                                                                                                commandcontext -> checkScore(commandcontext, (integer, integer1) -> integer <= integer1)
                                                                                                        )
                                                                                                )
                                                                                )
                                                                )
                                                                .then(
                                                                        Commands.literal(">")
                                                                                .then(
                                                                                        Commands.argument("source", ScoreHolderArgument.scoreHolder())
                                                                                                .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                                                                .then(
                                                                                                        addConditional(
                                                                                                                commandnode,
                                                                                                                Commands.argument("sourceObjective", ObjectiveArgument.objective()),
                                                                                                                flag,
                                                                                                                commandcontext -> checkScore(commandcontext, (integer, integer1) -> integer > integer1)
                                                                                                        )
                                                                                                )
                                                                                )
                                                                )
                                                                .then(
                                                                        Commands.literal(">=")
                                                                                .then(
                                                                                        Commands.argument("source", ScoreHolderArgument.scoreHolder())
                                                                                                .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                                                                .then(
                                                                                                        addConditional(
                                                                                                                commandnode,
                                                                                                                Commands.argument("sourceObjective", ObjectiveArgument.objective()),
                                                                                                                flag,
                                                                                                                commandcontext -> checkScore(commandcontext, (integer, integer1) -> integer >= integer1)
                                                                                                        )
                                                                                                )
                                                                                )
                                                                )
                                                                .then(
                                                                        Commands.literal("matches")
                                                                                .then(
                                                                                        addConditional(
                                                                                                commandnode,
                                                                                                Commands.argument("range", RangeArgument.intRange()),
                                                                                                flag,
                                                                                                commandcontext -> checkScore(commandcontext, RangeArgument.Ints.getRange(commandcontext, "range"))
                                                                                        )
                                                                                )
                                                                )
                                                )
                                )
                )
                .then(
                        Commands.literal("blocks")
                                .then(
                                        Commands.argument("start", BlockPosArgument.blockPos())
                                                .then(
                                                        Commands.argument("end", BlockPosArgument.blockPos())
                                                                .then(
                                                                        Commands.argument("destination", BlockPosArgument.blockPos())
                                                                                .then(addIfBlocksConditional(commandnode, Commands.literal("all"), flag, false))
                                                                                .then(addIfBlocksConditional(commandnode, Commands.literal("masked"), flag, true))
                                                                )
                                                )
                                )
                )
                .then(
                        Commands.literal("entity")
                                .then(
                                        Commands.argument("entities", EntityArgument.entities())
                                                .fork(
                                                        commandnode, commandcontext -> expect(commandcontext, flag, !EntityArgument.getOptionalEntities(commandcontext, "entities").isEmpty())
                                                )
                                                .executes(createNumericConditionalHandler(flag, commandcontext -> EntityArgument.getOptionalEntities(commandcontext, "entities").size()))
                                )
                )
                .then(
                        Commands.literal("predicate")
                                .then(
                                        addConditional(
                                                commandnode,
                                                Commands.argument("predicate", ResourceLocationArgument.id()).suggests(SUGGEST_PREDICATE),
                                                flag,
                                                commandcontext -> checkCustomPredicate(commandcontext.getSource(), ResourceLocationArgument.getPredicate(commandcontext, "predicate"))
                                        )
                                )
                );

        for (DataCommands.DataProvider datacommands$dataprovider : DataCommands.SOURCE_PROVIDERS) {
            literalargumentbuilder.then(
                    datacommands$dataprovider.wrap(
                            Commands.literal("data"),
                            argumentbuilder -> argumentbuilder.then(
                                    Commands.argument("path", NbtPathArgument.nbtPath())
                                            .fork(
                                                    commandnode,
                                                    commandcontext -> expect(
                                                            commandcontext,
                                                            flag,
                                                            checkMatchingData(datacommands$dataprovider.access(commandcontext), NbtPathArgument.getPath(commandcontext, "path")) > 0
                                                    )
                                            )
                                            .executes(
                                                    createNumericConditionalHandler(
                                                            flag,
                                                            commandcontext -> checkMatchingData(
                                                                    datacommands$dataprovider.access(commandcontext), NbtPathArgument.getPath(commandcontext, "path")
                                                            )
                                                    )
                                            )
                            )
                    )
            );
        }

        return literalargumentbuilder;
    }

    private static Command<CommandSourceStack> createNumericConditionalHandler(
            boolean flag, CommandNumericPredicate executecommand$commandnumericpredicate
    ) {
        return flag ? commandcontext -> {
            int i = executecommand$commandnumericpredicate.test(commandcontext);
            if (i > 0) {
                commandcontext.getSource().sendSuccess(new TranslatableComponent("commands.execute.conditional.pass_count", i), false);
                return i;
            } else {
                throw ERROR_CONDITIONAL_FAILED.create();
            }
        } : commandcontext -> {
            int i = executecommand$commandnumericpredicate.test(commandcontext);
            if (i == 0) {
                commandcontext.getSource().sendSuccess(new TranslatableComponent("commands.execute.conditional.pass"), false);
                return 1;
            } else {
                throw ERROR_CONDITIONAL_FAILED_COUNT.create(i);
            }
        };
    }

    private static int checkMatchingData(DataAccessor dataaccessor, NbtPathArgument.NbtPath nbtpathargument$nbtpath) throws CommandSyntaxException {
        return nbtpathargument$nbtpath.countMatching(dataaccessor.getData());
    }

    private static boolean checkScore(CommandContext<CommandSourceStack> commandcontext, BiPredicate<Integer, Integer> bipredicate) throws CommandSyntaxException {
        String s = ScoreHolderArgument.getName(commandcontext, "target");
        Objective objective = ObjectiveArgument.getObjective(commandcontext, "targetObjective");
        String s1 = ScoreHolderArgument.getName(commandcontext, "source");
        Objective objective1 = ObjectiveArgument.getObjective(commandcontext, "sourceObjective");
        Scoreboard scoreboard = commandcontext.getSource().getServer().getScoreboard();
        if (scoreboard.hasPlayerScore(s, objective) && scoreboard.hasPlayerScore(s1, objective1)) {
            Score score = scoreboard.getOrCreatePlayerScore(s, objective);
            Score score1 = scoreboard.getOrCreatePlayerScore(s1, objective1);
            return bipredicate.test(score.getScore(), score1.getScore());
        } else {
            return false;
        }
    }

    private static boolean checkScore(CommandContext<CommandSourceStack> commandcontext, MinMaxBounds.Ints minmaxbounds$ints) throws CommandSyntaxException {
        String s = ScoreHolderArgument.getName(commandcontext, "target");
        Objective objective = ObjectiveArgument.getObjective(commandcontext, "targetObjective");
        Scoreboard scoreboard = commandcontext.getSource().getServer().getScoreboard();
        return !scoreboard.hasPlayerScore(s, objective) ? false : minmaxbounds$ints.matches(scoreboard.getOrCreatePlayerScore(s, objective).getScore());
    }

    private static boolean checkCustomPredicate(CommandSourceStack commandsourcestack, LootItemCondition lootitemcondition) {
        ServerLevel serverlevel = commandsourcestack.getLevel();
        LootContext.Builder lootcontext$builder = new LootContext.Builder(serverlevel)
                .withParameter(LootContextParams.ORIGIN, commandsourcestack.getPosition())
                .withOptionalParameter(LootContextParams.THIS_ENTITY, commandsourcestack.getEntity());
        return lootitemcondition.test(lootcontext$builder.create(LootContextParamSets.COMMAND));
    }

    private static Collection<CommandSourceStack> expect(CommandContext<CommandSourceStack> commandcontext, boolean flag, boolean flag1) {
        return /*(Collection<CommandSourceStack>) */(flag1 == flag ? Collections.singleton(commandcontext.getSource()) : Collections.emptyList());
    }

    private static ArgumentBuilder<CommandSourceStack, ?> addConditional(
            CommandNode<CommandSourceStack> commandnode,
            ArgumentBuilder<CommandSourceStack, ?> argumentbuilder,
            boolean flag,
            CommandPredicate executecommand$commandpredicate
    ) {
        return argumentbuilder.fork(commandnode, commandcontext -> expect(commandcontext, flag, executecommand$commandpredicate.test(commandcontext)))
                .executes(commandcontext -> {
                    if (flag == executecommand$commandpredicate.test(commandcontext)) {
                        commandcontext.getSource().sendSuccess(new TranslatableComponent("commands.execute.conditional.pass"), false);
                        return 1;
                    } else {
                        throw ERROR_CONDITIONAL_FAILED.create();
                    }
                });
    }

    private static ArgumentBuilder<CommandSourceStack, ?> addIfBlocksConditional(
            CommandNode<CommandSourceStack> commandnode, ArgumentBuilder<CommandSourceStack, ?> argumentbuilder, boolean flag, boolean flag1
    ) {
        return argumentbuilder.fork(commandnode, commandcontext -> expect(commandcontext, flag, checkRegions(commandcontext, flag1).isPresent()))
                .executes(flag ? commandcontext -> checkIfRegions(commandcontext, flag1) : commandcontext -> checkUnlessRegions(commandcontext, flag1));
    }

    private static int checkIfRegions(CommandContext<CommandSourceStack> commandcontext, boolean flag) throws CommandSyntaxException {
        OptionalInt optionalint = checkRegions(commandcontext, flag);
        if (optionalint.isPresent()) {
            commandcontext.getSource().sendSuccess(new TranslatableComponent("commands.execute.conditional.pass_count", optionalint.getAsInt()), false);
            return optionalint.getAsInt();
        } else {
            throw ERROR_CONDITIONAL_FAILED.create();
        }
    }

    private static int checkUnlessRegions(CommandContext<CommandSourceStack> commandcontext, boolean flag) throws CommandSyntaxException {
        OptionalInt optionalint = checkRegions(commandcontext, flag);
        if (optionalint.isPresent()) {
            throw ERROR_CONDITIONAL_FAILED_COUNT.create(optionalint.getAsInt());
        } else {
            commandcontext.getSource().sendSuccess(new TranslatableComponent("commands.execute.conditional.pass"), false);
            return 1;
        }
    }

    private static OptionalInt checkRegions(CommandContext<CommandSourceStack> commandcontext, boolean flag) throws CommandSyntaxException {
        return checkRegions(
                commandcontext.getSource().getLevel(),
                BlockPosArgument.getLoadedBlockPos(commandcontext, "start"),
                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                flag
        );
    }

    private static OptionalInt checkRegions(ServerLevel serverlevel, BlockPos blockpos, BlockPos blockpos1, BlockPos blockpos2, boolean flag) throws CommandSyntaxException {
        BoundingBox boundingbox = new BoundingBox(blockpos, blockpos1);
        BoundingBox boundingbox1 = new BoundingBox(blockpos2, blockpos2.offset(boundingbox.getLength()));
        BlockPos blockpos3 = new BlockPos(boundingbox1.x0 - boundingbox.x0, boundingbox1.y0 - boundingbox.y0, boundingbox1.z0 - boundingbox.z0);
        int i = boundingbox.getXSpan() * boundingbox.getYSpan() * boundingbox.getZSpan();
        if (i > 32768) {
            throw ERROR_AREA_TOO_LARGE.create(32768, i);
        } else {
            int j = 0;

            for (int k = boundingbox.z0; k <= boundingbox.z1; k++) {
                for (int l = boundingbox.y0; l <= boundingbox.y1; l++) {
                    for (int i1 = boundingbox.x0; i1 <= boundingbox.x1; i1++) {
                        BlockPos blockpos4 = new BlockPos(i1, l, k);
                        BlockPos blockpos5 = blockpos4.offset(blockpos3);
                        BlockState blockstate = serverlevel.getBlockState(blockpos4);
                        if (!flag || !blockstate.is(Blocks.AIR)) {
                            if (blockstate != serverlevel.getBlockState(blockpos5)) {
                                return OptionalInt.empty();
                            }

                            BlockEntity blockentity = serverlevel.getBlockEntity(blockpos4);
                            BlockEntity blockentity1 = serverlevel.getBlockEntity(blockpos5);
                            if (blockentity != null) {
                                if (blockentity1 == null) {
                                    return OptionalInt.empty();
                                }

                                CompoundTag compoundtag = blockentity.save(new CompoundTag());
                                compoundtag.remove("x");
                                compoundtag.remove("y");
                                compoundtag.remove("z");
                                CompoundTag compoundtag1 = blockentity1.save(new CompoundTag());
                                compoundtag1.remove("x");
                                compoundtag1.remove("y");
                                compoundtag1.remove("z");
                                if (!compoundtag.equals(compoundtag1)) {
                                    return OptionalInt.empty();
                                }
                            }

                            j++;
                        }
                    }
                }
            }

            return OptionalInt.of(j);
        }
    }

    @FunctionalInterface
    interface CommandNumericPredicate {
        int test(CommandContext<CommandSourceStack> commandcontext) throws CommandSyntaxException;
    }

    @FunctionalInterface
    interface CommandPredicate {
        boolean test(CommandContext<CommandSourceStack> commandcontext) throws CommandSyntaxException;
    }
}
