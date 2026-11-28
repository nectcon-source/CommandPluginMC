package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.blocks.BlockPredicateArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.Clearable;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.pattern.BlockInWorld;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import javax.annotation.Nullable;
import java.util.Deque;
import java.util.List;
import java.util.function.Predicate;

public class CloneCommands {
   private static final SimpleCommandExceptionType ERROR_OVERLAP = new SimpleCommandExceptionType(new TranslatableComponent("commands.clone.overlap"));
   private static final Dynamic2CommandExceptionType ERROR_AREA_TOO_LARGE = new Dynamic2CommandExceptionType(
      (object, object1) -> new TranslatableComponent("commands.clone.toobig", object, object1)
   );
   private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.clone.failed"));
   public static final Predicate<BlockInWorld> FILTER_AIR = blockinworld -> !blockinworld.getState().isAir();

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("clone")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("begin", BlockPosArgument.blockPos())
                  .then(
                     Commands.argument("end", BlockPosArgument.blockPos())
                        .then(
                           Commands.argument("destination", BlockPosArgument.blockPos())
                              .executes(
                                 commandcontext -> clone(
                                    commandcontext.getSource(),
                                    BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                    BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                    BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                    blockinworld -> true,
                                    Mode.NORMAL
                                 )
                              )
                              .then(
                                 Commands.literal("replace")
                                    .executes(
                                       commandcontext -> clone(
                                          commandcontext.getSource(),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                          blockinworld -> true,
                                          Mode.NORMAL
                                       )
                                    )
                                    .then(
                                       Commands.literal("force")
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                blockinworld -> true,
                                                Mode.FORCE
                                             )
                                          )
                                    )
                                    .then(
                                       Commands.literal("move")
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                blockinworld -> true,
                                                Mode.MOVE
                                             )
                                          )
                                    )
                                    .then(
                                       Commands.literal("normal")
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                blockinworld -> true,
                                                Mode.NORMAL
                                             )
                                          )
                                    )
                              )
                              .then(
                                 Commands.literal("masked")
                                    .executes(
                                       commandcontext -> clone(
                                          commandcontext.getSource(),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                          FILTER_AIR,
                                          Mode.NORMAL
                                       )
                                    )
                                    .then(
                                       Commands.literal("force")
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                FILTER_AIR,
                                                Mode.FORCE
                                             )
                                          )
                                    )
                                    .then(
                                       Commands.literal("move")
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                FILTER_AIR,
                                                Mode.MOVE
                                             )
                                          )
                                    )
                                    .then(
                                       Commands.literal("normal")
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                FILTER_AIR,
                                                Mode.NORMAL
                                             )
                                          )
                                    )
                              )
                              .then(
                                 Commands.literal("filtered")
                                    .then(
                                       Commands.argument("filter", BlockPredicateArgument.blockPredicate())
                                          .executes(
                                             commandcontext -> clone(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                BlockPredicateArgument.getBlockPredicate(commandcontext, "filter"),
                                                Mode.NORMAL
                                             )
                                          )
                                          .then(
                                             Commands.literal("force")
                                                .executes(
                                                   commandcontext -> clone(
                                                      commandcontext.getSource(),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                      BlockPredicateArgument.getBlockPredicate(commandcontext, "filter"),
                                                      Mode.FORCE
                                                   )
                                                )
                                          )
                                          .then(
                                             Commands.literal("move")
                                                .executes(
                                                   commandcontext -> clone(
                                                      commandcontext.getSource(),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                      BlockPredicateArgument.getBlockPredicate(commandcontext, "filter"),
                                                      Mode.MOVE
                                                   )
                                                )
                                          )
                                          .then(
                                             Commands.literal("normal")
                                                .executes(
                                                   commandcontext -> clone(
                                                      commandcontext.getSource(),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "begin"),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "end"),
                                                      BlockPosArgument.getLoadedBlockPos(commandcontext, "destination"),
                                                      BlockPredicateArgument.getBlockPredicate(commandcontext, "filter"),
                                                      Mode.NORMAL
                                                   )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static int clone(
      CommandSourceStack commandsourcestack,
      BlockPos blockpos,
      BlockPos blockpos1,
      BlockPos blockpos2,
      Predicate<BlockInWorld> predicate,
      Mode clonecommands$mode
   ) throws CommandSyntaxException {
      BoundingBox boundingbox = new BoundingBox(blockpos, blockpos1);
      BlockPos blockpos3 = blockpos2.offset(boundingbox.getLength());
      BoundingBox boundingbox1 = new BoundingBox(blockpos2, blockpos3);
      if (!clonecommands$mode.canOverlap() && boundingbox1.intersects(boundingbox)) {
         throw ERROR_OVERLAP.create();
      } else {
         int i = boundingbox.getXSpan() * boundingbox.getYSpan() * boundingbox.getZSpan();
         if (i > 32768) {
            throw ERROR_AREA_TOO_LARGE.create(32768, i);
         } else {
            ServerLevel serverlevel = commandsourcestack.getLevel();
            if (serverlevel.hasChunksAt(blockpos, blockpos1) && serverlevel.hasChunksAt(blockpos2, blockpos3)) {
               List<CloneBlockInfo> list = Lists.newArrayList();
               List<CloneBlockInfo> list1 = Lists.newArrayList();
               List<CloneBlockInfo> list2 = Lists.newArrayList();
               Deque<BlockPos> deque = Lists.newLinkedList();
               BlockPos blockpos4 = new BlockPos(boundingbox1.x0 - boundingbox.x0, boundingbox1.y0 - boundingbox.y0, boundingbox1.z0 - boundingbox.z0);

               for (int j = boundingbox.z0; j <= boundingbox.z1; j++) {
                  for (int k = boundingbox.y0; k <= boundingbox.y1; k++) {
                     for (int l = boundingbox.x0; l <= boundingbox.x1; l++) {
                        BlockPos blockpos5 = new BlockPos(l, k, j);
                        BlockPos blockpos6 = blockpos5.offset(blockpos4);
                        BlockInWorld blockinworld = new BlockInWorld(serverlevel, blockpos5, false);
                        BlockState blockstate = blockinworld.getState();
                        if (predicate.test(blockinworld)) {
                           BlockEntity blockentity = serverlevel.getBlockEntity(blockpos5);
                           if (blockentity != null) {
                              CompoundTag compoundtag = blockentity.save(new CompoundTag());
                              list1.add(new CloneBlockInfo(blockpos6, blockstate, compoundtag));
                              deque.addLast(blockpos5);
                           } else if (!blockstate.isSolidRender(serverlevel, blockpos5) && !blockstate.isCollisionShapeFullBlock(serverlevel, blockpos5)) {
                              list2.add(new CloneBlockInfo(blockpos6, blockstate, null));
                              deque.addFirst(blockpos5);
                           } else {
                              list.add(new CloneBlockInfo(blockpos6, blockstate, null));
                              deque.addLast(blockpos5);
                           }
                        }
                     }
                  }
               }

               if (clonecommands$mode == Mode.MOVE) {
                  for (BlockPos blockpos7 : deque) {
                     BlockEntity blockentity1 = serverlevel.getBlockEntity(blockpos7);
                     Clearable.tryClear(blockentity1);
                     serverlevel.setBlock(blockpos7, Blocks.BARRIER.defaultBlockState(), 2);
                  }

                  for (BlockPos blockpos8 : deque) {
                     serverlevel.setBlock(blockpos8, Blocks.AIR.defaultBlockState(), 3);
                  }
               }

               List<CloneBlockInfo> list3 = Lists.newArrayList();
               list3.addAll(list);
               list3.addAll(list1);
               list3.addAll(list2);
               List<CloneBlockInfo> list4 = Lists.reverse(list3);

               for (CloneBlockInfo clonecommands$cloneblockinfo : list4) {
                  BlockEntity blockentity2 = serverlevel.getBlockEntity(clonecommands$cloneblockinfo.pos);
                  Clearable.tryClear(blockentity2);
                  serverlevel.setBlock(clonecommands$cloneblockinfo.pos, Blocks.BARRIER.defaultBlockState(), 2);
               }

               int i1 = 0;

               for (CloneBlockInfo clonecommands$cloneblockinfo1 : list3) {
                  if (serverlevel.setBlock(clonecommands$cloneblockinfo1.pos, clonecommands$cloneblockinfo1.state, 2)) {
                     i1++;
                  }
               }

               for (CloneBlockInfo clonecommands$cloneblockinfo2 : list1) {
                  BlockEntity blockentity3 = serverlevel.getBlockEntity(clonecommands$cloneblockinfo2.pos);
                  if (clonecommands$cloneblockinfo2.tag != null && blockentity3 != null) {
                     clonecommands$cloneblockinfo2.tag.putInt("x", clonecommands$cloneblockinfo2.pos.getX());
                     clonecommands$cloneblockinfo2.tag.putInt("y", clonecommands$cloneblockinfo2.pos.getY());
                     clonecommands$cloneblockinfo2.tag.putInt("z", clonecommands$cloneblockinfo2.pos.getZ());
                     blockentity3.load(clonecommands$cloneblockinfo2.state, clonecommands$cloneblockinfo2.tag);
                     blockentity3.setChanged();
                  }

                  serverlevel.setBlock(clonecommands$cloneblockinfo2.pos, clonecommands$cloneblockinfo2.state, 2);
               }

               for (CloneBlockInfo clonecommands$cloneblockinfo3 : list4) {
                  serverlevel.blockUpdated(clonecommands$cloneblockinfo3.pos, clonecommands$cloneblockinfo3.state.getBlock());
               }

               serverlevel.getBlockTicks().copy(boundingbox, blockpos4);
               if (i1 == 0) {
                  throw ERROR_FAILED.create();
               } else {
                  commandsourcestack.sendSuccess(new TranslatableComponent("commands.clone.success", i1), true);
                  return i1;
               }
            } else {
               throw BlockPosArgument.ERROR_NOT_LOADED.create();
            }
         }
      }
   }

   static class CloneBlockInfo {
      public final BlockPos pos;
      public final BlockState state;
      @Nullable
      public final CompoundTag tag;

      public CloneBlockInfo(BlockPos blockpos, BlockState blockstate, @Nullable CompoundTag compoundtag) {
         this.pos = blockpos;
         this.state = blockstate;
         this.tag = compoundtag;
      }
   }

   static enum Mode {
      FORCE(true),
      MOVE(true),
      NORMAL(false);

      private final boolean canOverlap;

      private Mode(boolean flag) {
         this.canOverlap = flag;
      }

      public boolean canOverlap() {
         return this.canOverlap;
      }
   }
}
