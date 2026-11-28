package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.SlotArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Collection;
import java.util.List;

public class ReplaceItemCommand {
   public static final SimpleCommandExceptionType ERROR_NOT_A_CONTAINER = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.replaceitem.block.failed")
   );
   public static final DynamicCommandExceptionType ERROR_INAPPLICABLE_SLOT = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.replaceitem.slot.inapplicable", object)
   );
   public static final Dynamic2CommandExceptionType ERROR_ENTITY_SLOT = new Dynamic2CommandExceptionType(
      (object, object1) -> new TranslatableComponent("commands.replaceitem.entity.failed", object, object1)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("replaceitem")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("block")
                  .then(
                     Commands.argument("pos", BlockPosArgument.blockPos())
                        .then(
                           Commands.argument("slot", SlotArgument.slot())
                              .then(
                                 Commands.argument("item", ItemArgument.item())
                                    .executes(
                                       commandcontext -> setBlockItem(
                                          commandcontext.getSource(),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                          SlotArgument.getSlot(commandcontext, "slot"),
                                          ItemArgument.getItem(commandcontext, "item").createItemStack(1, false)
                                       )
                                    )
                                    .then(
                                       Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                          .executes(
                                             commandcontext -> setBlockItem(
                                                commandcontext.getSource(),
                                                BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                                SlotArgument.getSlot(commandcontext, "slot"),
                                                ItemArgument.getItem(commandcontext, "item")
                                                   .createItemStack(IntegerArgumentType.getInteger(commandcontext, "count"), true)
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("entity")
                  .then(
                     Commands.argument("targets", EntityArgument.entities())
                        .then(
                           Commands.argument("slot", SlotArgument.slot())
                              .then(
                                 Commands.argument("item", ItemArgument.item())
                                    .executes(
                                       commandcontext -> setEntityItem(
                                          commandcontext.getSource(),
                                          EntityArgument.getEntities(commandcontext, "targets"),
                                          SlotArgument.getSlot(commandcontext, "slot"),
                                          ItemArgument.getItem(commandcontext, "item").createItemStack(1, false)
                                       )
                                    )
                                    .then(
                                       Commands.argument("count", IntegerArgumentType.integer(1, 64))
                                          .executes(
                                             commandcontext -> setEntityItem(
                                                commandcontext.getSource(),
                                                EntityArgument.getEntities(commandcontext, "targets"),
                                                SlotArgument.getSlot(commandcontext, "slot"),
                                                ItemArgument.getItem(commandcontext, "item")
                                                   .createItemStack(IntegerArgumentType.getInteger(commandcontext, "count"), true)
                                             )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static int setBlockItem(CommandSourceStack commandsourcestack, BlockPos blockpos, int i, ItemStack itemstack) throws CommandSyntaxException {
      BlockEntity blockentity = commandsourcestack.getLevel().getBlockEntity(blockpos);
      if (!(blockentity instanceof Container)) {
         throw ERROR_NOT_A_CONTAINER.create();
      } else {
         Container container = (Container)blockentity;
         if (i >= 0 && i < container.getContainerSize()) {
            container.setItem(i, itemstack);
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.replaceitem.block.success", blockpos.getX(), blockpos.getY(), blockpos.getZ(), itemstack.getDisplayName()),
               true
            );
            return 1;
         } else {
            throw ERROR_INAPPLICABLE_SLOT.create(i);
         }
      }
   }

   private static int setEntityItem(CommandSourceStack commandsourcestack, Collection<? extends Entity> collection, int i, ItemStack itemstack) throws CommandSyntaxException {
      List<Entity> list = Lists.newArrayListWithCapacity(collection.size());

      for (Entity entity : collection) {
         if (entity instanceof ServerPlayer) {
            ((ServerPlayer)entity).inventoryMenu.broadcastChanges();
         }

         if (entity.setSlot(i, itemstack.copy())) {
            list.add(entity);
            if (entity instanceof ServerPlayer) {
               ((ServerPlayer)entity).inventoryMenu.broadcastChanges();
            }
         }
      }

      if (list.isEmpty()) {
         throw ERROR_ENTITY_SLOT.create(itemstack.getDisplayName(), i);
      } else {
         if (list.size() == 1) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.replaceitem.entity.success.single", list.iterator().next().getDisplayName(), itemstack.getDisplayName()),
               true
            );
         } else {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.replaceitem.entity.success.multiple", list.size(), itemstack.getDisplayName()), true
            );
         }

         return list.size();
      }
   }
}
