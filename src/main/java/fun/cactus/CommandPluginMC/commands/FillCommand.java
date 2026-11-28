package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockInput;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.commands.arguments.blocks.BlockStateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.commands.SetBlockCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.Collections;
import java.util.List;
import java.util.function.Predicate;

public class FillCommand {
    private static final Dynamic2CommandExceptionType ERROR_AREA_TOO_LARGE = new Dynamic2CommandExceptionType(
            (object, object1) -> new TranslatableComponent("commands.fill.toobig", object, object1)
    );
    private static final BlockInput HOLLOW_CORE = new BlockInput(Blocks.AIR.defaultBlockState(), Collections.emptySet(), null);
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.fill.failed"));

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(
                Commands.literal("fill")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(
                                Commands.argument("from", BlockPosArgument.blockPos())
                                        .then(
                                                Commands.argument("to", BlockPosArgument.blockPos())
                                                        .then(
                                                                Commands.argument("block", BlockStateArgument.block())
                                                                        .executes(
                                                                                commandcontext -> fillBlocks(
                                                                                        commandcontext.getSource(),
                                                                                        new BoundingBox(
                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"), BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                        ),
                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                        Mode.REPLACE,
                                                                                        null
                                                                                )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("replace")
                                                                                        .executes(
                                                                                                commandcontext -> fillBlocks(
                                                                                                        commandcontext.getSource(),
                                                                                                        new BoundingBox(
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"),
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                                        ),
                                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                                        Mode.REPLACE,
                                                                                                        null
                                                                                                )
                                                                                        )
                                                                                        .then(
                                                                                                Commands.argument("filter", BlockPredicateArgument.blockPredicate())
                                                                                                        .executes(
                                                                                                                commandcontext -> fillBlocks(
                                                                                                                        commandcontext.getSource(),
                                                                                                                        new BoundingBox(
                                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"),
                                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                                                        ),
                                                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                                                        Mode.REPLACE,
                                                                                                                        BlockPredicateArgument.getBlockPredicate(commandcontext, "filter")
                                                                                                                )
                                                                                                        )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("keep")
                                                                                        .executes(
                                                                                                commandcontext -> fillBlocks(
                                                                                                        commandcontext.getSource(),
                                                                                                        new BoundingBox(
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"),
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                                        ),
                                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                                        Mode.REPLACE,
                                                                                                        blockinworld -> blockinworld.getLevel().isEmptyBlock(blockinworld.getPos())
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("outline")
                                                                                        .executes(
                                                                                                commandcontext -> fillBlocks(
                                                                                                        commandcontext.getSource(),
                                                                                                        new BoundingBox(
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"),
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                                        ),
                                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                                        Mode.OUTLINE,
                                                                                                        null
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("hollow")
                                                                                        .executes(
                                                                                                commandcontext -> fillBlocks(
                                                                                                        commandcontext.getSource(),
                                                                                                        new BoundingBox(
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"),
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                                        ),
                                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                                        Mode.HOLLOW,
                                                                                                        null
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("destroy")
                                                                                        .executes(
                                                                                                commandcontext -> fillBlocks(
                                                                                                        commandcontext.getSource(),
                                                                                                        new BoundingBox(
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "from"),
                                                                                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "to")
                                                                                                        ),
                                                                                                        BlockStateArgument.getBlock(commandcontext, "block"),
                                                                                                        Mode.DESTROY,
                                                                                                        null
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                        )
                        )
        );
    }

    private static int fillBlocks(
            CommandSourceStack commandsourcestack,
            BoundingBox boundingbox,
            BlockInput blockinput,
            Mode fillcommand$mode,
            @Nullable Predicate<BlockInWorld> predicate
    ) throws CommandSyntaxException {
        int i = boundingbox.getXSpan() * boundingbox.getYSpan() * boundingbox.getZSpan();
        if (i > 32768) {
            throw ERROR_AREA_TOO_LARGE.create(32768, i);
        } else {
            List<BlockPos> list = Lists.newArrayList();
            ServerLevel serverlevel = commandsourcestack.getLevel();
            int j = 0;

            for (BlockPos blockpos : BlockPos.betweenClosed(boundingbox.x0, boundingbox.y0, boundingbox.z0, boundingbox.x1, boundingbox.y1, boundingbox.z1)) {
                if (predicate == null || predicate.test(new BlockInWorld(serverlevel, blockpos, true))) {
                    BlockInput blockinput1 = fillcommand$mode.filter.filter(boundingbox, blockpos, blockinput, serverlevel);
                    if (blockinput1 != null) {
                        BlockEntity blockentity = serverlevel.getBlockEntity(blockpos);
                        Clearable.tryClear(blockentity);
                        if (blockinput1.place(serverlevel, blockpos, 2)) {
                            list.add(blockpos.immutable());
                            j++;
                        }
                    }
                }
            }

            for (BlockPos blockpos1 : list) {
                Block block = serverlevel.getBlockState(blockpos1).getBlock();
                serverlevel.blockUpdated(blockpos1, block);
            }

            if (j == 0) {
                throw ERROR_FAILED.create();
            } else {
                commandsourcestack.sendSuccess(new TranslatableComponent("commands.fill.success", j), true);
                return j;
            }
        }
    }

    static enum Mode {
        REPLACE((boundingbox, blockpos, blockinput, serverlevel) -> blockinput),
        OUTLINE(
                (boundingbox, blockpos, blockinput, serverlevel) -> blockpos.getX() != boundingbox.x0
                        && blockpos.getX() != boundingbox.x1
                        && blockpos.getY() != boundingbox.y0
                        && blockpos.getY() != boundingbox.y1
                        && blockpos.getZ() != boundingbox.z0
                        && blockpos.getZ() != boundingbox.z1
                        ? null
                        : blockinput
        ),
        HOLLOW(
                (boundingbox, blockpos, blockinput, serverlevel) -> blockpos.getX() != boundingbox.x0
                        && blockpos.getX() != boundingbox.x1
                        && blockpos.getY() != boundingbox.y0
                        && blockpos.getY() != boundingbox.y1
                        && blockpos.getZ() != boundingbox.z0
                        && blockpos.getZ() != boundingbox.z1
                        ? FillCommand.HOLLOW_CORE
                        : blockinput
        ),
        DESTROY((boundingbox, blockpos, blockinput, serverlevel) -> {
            serverlevel.destroyBlock(blockpos, true);
            return blockinput;
        });

        public final net.minecraft.server.commands.SetBlockCommand.Filter filter;

        private Mode(SetBlockCommand.Filter setblockcommand$filter) {
            this.filter = setblockcommand$filter;
        }
    }
}
