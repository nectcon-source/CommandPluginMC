package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.SlotArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.ReplaceItemCommand;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.LootTables;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

public class LootCommand {
   public static final SuggestionProvider<CommandSourceStack> SUGGEST_LOOT_TABLE = (commandcontext, suggestionsbuilder) -> {
      LootTables loottables = commandcontext.getSource().getServer().getLootTables();
      return SharedSuggestionProvider.suggestResource(loottables.getIds(), suggestionsbuilder);
   };
   private static final DynamicCommandExceptionType ERROR_NO_HELD_ITEMS = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.drop.no_held_items", object)
   );
   private static final DynamicCommandExceptionType ERROR_NO_LOOT_TABLE = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.drop.no_loot_table", object)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         addTargets(
            Commands.literal("loot").requires(commandsourcestack -> commandsourcestack.hasPermission(2)),
            (argumentbuilder, lootcommand$dropconsumer) -> argumentbuilder.then(
                  Commands.literal("fish")
                     .then(
                        Commands.argument("loot_table", ResourceLocationArgument.id())
                           .suggests(SUGGEST_LOOT_TABLE)
                           .then(
                              Commands.argument("pos", BlockPosArgument.blockPos())
                                 .executes(
                                    commandcontext -> dropFishingLoot(
                                       commandcontext,
                                       ResourceLocationArgument.getId(commandcontext, "loot_table"),
                                       BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                       ItemStack.EMPTY,
                                       lootcommand$dropconsumer
                                    )
                                 )
                                 .then(
                                    Commands.argument("tool", ItemArgument.item())
                                       .executes(
                                          commandcontext -> dropFishingLoot(
                                             commandcontext,
                                             ResourceLocationArgument.getId(commandcontext, "loot_table"),
                                             BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                             ItemArgument.getItem(commandcontext, "tool").createItemStack(1, false),
                                             lootcommand$dropconsumer
                                          )
                                       )
                                 )
                                 .then(
                                    Commands.literal("mainhand")
                                       .executes(
                                          commandcontext -> dropFishingLoot(
                                             commandcontext,
                                             ResourceLocationArgument.getId(commandcontext, "loot_table"),
                                             BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                             getSourceHandItem(commandcontext.getSource(), EquipmentSlot.MAINHAND),
                                             lootcommand$dropconsumer
                                          )
                                       )
                                 )
                                 .then(
                                    Commands.literal("offhand")
                                       .executes(
                                          commandcontext -> dropFishingLoot(
                                             commandcontext,
                                             ResourceLocationArgument.getId(commandcontext, "loot_table"),
                                             BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                             getSourceHandItem(commandcontext.getSource(), EquipmentSlot.OFFHAND),
                                             lootcommand$dropconsumer
                                          )
                                       )
                                 )
                           )
                     )
               )
               .then(
                  Commands.literal("loot")
                     .then(
                        Commands.argument("loot_table", ResourceLocationArgument.id())
                           .suggests(SUGGEST_LOOT_TABLE)
                           .executes(
                              commandcontext -> dropChestLoot(
                                 commandcontext, ResourceLocationArgument.getId(commandcontext, "loot_table"), lootcommand$dropconsumer
                              )
                           )
                     )
               )
               .then(
                  Commands.literal("kill")
                     .then(
                        Commands.argument("target", EntityArgument.entity())
                           .executes(
                              commandcontext -> dropKillLoot(commandcontext, EntityArgument.getEntity(commandcontext, "target"), lootcommand$dropconsumer)
                           )
                     )
               )
               .then(
                  Commands.literal("mine")
                     .then(
                        Commands.argument("pos", BlockPosArgument.blockPos())
                           .executes(
                              commandcontext -> dropBlockLoot(
                                 commandcontext, BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"), ItemStack.EMPTY, lootcommand$dropconsumer
                              )
                           )
                           .then(
                              Commands.argument("tool", ItemArgument.item())
                                 .executes(
                                    commandcontext -> dropBlockLoot(
                                       commandcontext,
                                       BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                       ItemArgument.getItem(commandcontext, "tool").createItemStack(1, false),
                                       lootcommand$dropconsumer
                                    )
                                 )
                           )
                           .then(
                              Commands.literal("mainhand")
                                 .executes(
                                    commandcontext -> dropBlockLoot(
                                       commandcontext,
                                       BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                       getSourceHandItem(commandcontext.getSource(), EquipmentSlot.MAINHAND),
                                       lootcommand$dropconsumer
                                    )
                                 )
                           )
                           .then(
                              Commands.literal("offhand")
                                 .executes(
                                    commandcontext -> dropBlockLoot(
                                       commandcontext,
                                       BlockPosArgument.getLoadedBlockPos(commandcontext, "pos"),
                                       getSourceHandItem(commandcontext.getSource(), EquipmentSlot.OFFHAND),
                                       lootcommand$dropconsumer
                                    )
                                 )
                           )
                     )
               )
         )
      );
   }

   private static <T extends ArgumentBuilder<CommandSourceStack, T>> T addTargets(T t, TailProvider lootcommand$tailprovider) {
      return t.then(
            Commands.literal("replace")
               .then(
                  Commands.literal("entity")
                     .then(
                        Commands.argument("entities", EntityArgument.entities())
                           .then(
                              lootcommand$tailprovider.construct(
                                    Commands.argument("slot", SlotArgument.slot()),
                                    (commandcontext, list, lootcommand$callback) -> entityReplace(
                                       EntityArgument.getEntities(commandcontext, "entities"),
                                       SlotArgument.getSlot(commandcontext, "slot"),
                                       list.size(),
                                       list,
                                       lootcommand$callback
                                    )
                                 )
                                 .then(
                                    lootcommand$tailprovider.construct(
                                       Commands.argument("count", IntegerArgumentType.integer(0)),
                                       (commandcontext, list, lootcommand$callback) -> entityReplace(
                                          EntityArgument.getEntities(commandcontext, "entities"),
                                          SlotArgument.getSlot(commandcontext, "slot"),
                                          IntegerArgumentType.getInteger(commandcontext, "count"),
                                          list,
                                          lootcommand$callback
                                       )
                                    )
                                 )
                           )
                     )
               )
               .then(
                  Commands.literal("block")
                     .then(
                        Commands.argument("targetPos", BlockPosArgument.blockPos())
                           .then(
                              lootcommand$tailprovider.construct(
                                    Commands.argument("slot", SlotArgument.slot()),
                                    (commandcontext, list, lootcommand$callback) -> blockReplace(
                                       commandcontext.getSource(),
                                       BlockPosArgument.getLoadedBlockPos(commandcontext, "targetPos"),
                                       SlotArgument.getSlot(commandcontext, "slot"),
                                       list.size(),
                                       list,
                                       lootcommand$callback
                                    )
                                 )
                                 .then(
                                    lootcommand$tailprovider.construct(
                                       Commands.argument("count", IntegerArgumentType.integer(0)),
                                       (commandcontext, list, lootcommand$callback) -> blockReplace(
                                          commandcontext.getSource(),
                                          BlockPosArgument.getLoadedBlockPos(commandcontext, "targetPos"),
                                          IntegerArgumentType.getInteger(commandcontext, "slot"),
                                          IntegerArgumentType.getInteger(commandcontext, "count"),
                                          list,
                                          lootcommand$callback
                                       )
                                    )
                                 )
                           )
                     )
               )
         )
         .then(
            Commands.literal("insert")
               .then(
                  lootcommand$tailprovider.construct(
                     Commands.argument("targetPos", BlockPosArgument.blockPos()),
                     (commandcontext, list, lootcommand$callback) -> blockDistribute(
                        commandcontext.getSource(), BlockPosArgument.getLoadedBlockPos(commandcontext, "targetPos"), list, lootcommand$callback
                     )
                  )
               )
         )
         .then(
            Commands.literal("give")
               .then(
                  lootcommand$tailprovider.construct(
                     Commands.argument("players", EntityArgument.players()),
                     (commandcontext, list, lootcommand$callback) -> playerGive(
                        EntityArgument.getPlayers(commandcontext, "players"), list, lootcommand$callback
                     )
                  )
               )
         )
         .then(
            Commands.literal("spawn")
               .then(
                  lootcommand$tailprovider.construct(
                     Commands.argument("targetPos", Vec3Argument.vec3()),
                     (commandcontext, list, lootcommand$callback) -> dropInWorld(
                        commandcontext.getSource(), Vec3Argument.getVec3(commandcontext, "targetPos"), list, lootcommand$callback
                     )
                  )
               )
         );
   }

   private static Container getContainer(CommandSourceStack commandsourcestack, BlockPos blockpos) throws CommandSyntaxException {
      BlockEntity blockentity = commandsourcestack.getLevel().getBlockEntity(blockpos);
      if (!(blockentity instanceof Container)) {
         throw ReplaceItemCommand.ERROR_NOT_A_CONTAINER.create();
      } else {
         return (Container)blockentity;
      }
   }

   private static int blockDistribute(CommandSourceStack commandsourcestack, BlockPos blockpos, List<ItemStack> list, Callback lootcommand$callback) throws CommandSyntaxException {
      Container container = getContainer(commandsourcestack, blockpos);
      List<ItemStack> list1 = Lists.newArrayListWithCapacity(list.size());

      for (ItemStack itemstack : list) {
         if (distributeToContainer(container, itemstack.copy())) {
            container.setChanged();
            list1.add(itemstack);
         }
      }

      lootcommand$callback.accept(list1);
      return list1.size();
   }

   private static boolean distributeToContainer(Container container, ItemStack itemstack) {
      boolean flag = false;

      for (int i = 0; i < container.getContainerSize() && !itemstack.isEmpty(); i++) {
         ItemStack itemstack1 = container.getItem(i);
         if (container.canPlaceItem(i, itemstack)) {
            if (itemstack1.isEmpty()) {
               container.setItem(i, itemstack);
               flag = true;
               break;
            }

            if (canMergeItems(itemstack1, itemstack)) {
               int j = itemstack.getMaxStackSize() - itemstack1.getCount();
               int k = Math.min(itemstack.getCount(), j);
               itemstack.shrink(k);
               itemstack1.grow(k);
               flag = true;
            }
         }
      }

      return flag;
   }

   private static int blockReplace(
      CommandSourceStack commandsourcestack, BlockPos blockpos, int i, int j, List<ItemStack> list, Callback lootcommand$callback
   ) throws CommandSyntaxException {
      Container container = getContainer(commandsourcestack, blockpos);
      int k = container.getContainerSize();
      if (i >= 0 && i < k) {
         List<ItemStack> list1 = Lists.newArrayListWithCapacity(list.size());

         for (int l = 0; l < j; l++) {
            int i1 = i + l;
            ItemStack itemstack = l < list.size() ? list.get(l) : ItemStack.EMPTY;
            if (container.canPlaceItem(i1, itemstack)) {
               container.setItem(i1, itemstack);
               list1.add(itemstack);
            }
         }

         lootcommand$callback.accept(list1);
         return list1.size();
      } else {
         throw ReplaceItemCommand.ERROR_INAPPLICABLE_SLOT.create(i);
      }
   }

   private static boolean canMergeItems(ItemStack itemstack, ItemStack itemstack1) {
      return itemstack.getItem() == itemstack1.getItem()
         && itemstack.getDamageValue() == itemstack1.getDamageValue()
         && itemstack.getCount() <= itemstack.getMaxStackSize()
         && Objects.equals(itemstack.getTag(), itemstack1.getTag());
   }

   private static int playerGive(Collection<ServerPlayer> collection, List<ItemStack> list, Callback lootcommand$callback) throws CommandSyntaxException {
      List<ItemStack> list1 = Lists.newArrayListWithCapacity(list.size());

      for (ItemStack itemstack : list) {
         for (ServerPlayer serverplayer : collection) {
            if (serverplayer.inventory.add(itemstack.copy())) {
               list1.add(itemstack);
            }
         }
      }

      lootcommand$callback.accept(list1);
      return list1.size();
   }

   private static void setSlots(Entity entity, List<ItemStack> list, int i, int j, List<ItemStack> list1) {
      for (int k = 0; k < j; k++) {
         ItemStack itemstack = k < list.size() ? list.get(k) : ItemStack.EMPTY;
         if (entity.setSlot(i + k, itemstack.copy())) {
            list1.add(itemstack);
         }
      }
   }

   private static int entityReplace(Collection<? extends Entity> collection, int i, int j, List<ItemStack> list, Callback lootcommand$callback) throws CommandSyntaxException {
      List<ItemStack> list1 = Lists.newArrayListWithCapacity(list.size());

      for (Entity entity : collection) {
         if (entity instanceof ServerPlayer) {
            ServerPlayer serverplayer = (ServerPlayer)entity;
            serverplayer.inventoryMenu.broadcastChanges();
            setSlots(entity, list, i, j, list1);
            serverplayer.inventoryMenu.broadcastChanges();
         } else {
            setSlots(entity, list, i, j, list1);
         }
      }

      lootcommand$callback.accept(list1);
      return list1.size();
   }

   private static int dropInWorld(CommandSourceStack commandsourcestack, Vec3 vec3, List<ItemStack> list, Callback lootcommand$callback) throws CommandSyntaxException {
      ServerLevel serverlevel = commandsourcestack.getLevel();
      list.forEach(itemstack -> {
         ItemEntity itementity = new ItemEntity(serverlevel, vec3.x, vec3.y, vec3.z, itemstack.copy());
         itementity.setDefaultPickUpDelay();
         serverlevel.addFreshEntity(itementity);
      });
      lootcommand$callback.accept(list);
      return list.size();
   }

   private static void callback(CommandSourceStack commandsourcestack, List<ItemStack> list) {
      if (list.size() == 1) {
         ItemStack itemstack = list.get(0);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.drop.success.single", itemstack.getCount(), itemstack.getDisplayName()), false);
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.drop.success.multiple", list.size()), false);
      }
   }

   private static void callback(CommandSourceStack commandsourcestack, List<ItemStack> list, ResourceLocation resourcelocation) {
      if (list.size() == 1) {
         ItemStack itemstack = list.get(0);
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.drop.success.single_with_table", itemstack.getCount(), itemstack.getDisplayName(), resourcelocation), false
         );
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.drop.success.multiple_with_table", list.size(), resourcelocation), false);
      }
   }

   private static ItemStack getSourceHandItem(CommandSourceStack commandsourcestack, EquipmentSlot equipmentslot) throws CommandSyntaxException {
      Entity entity = commandsourcestack.getEntityOrException();
      if (entity instanceof LivingEntity) {
         return ((LivingEntity)entity).getItemBySlot(equipmentslot);
      } else {
         throw ERROR_NO_HELD_ITEMS.create(entity.getDisplayName());
      }
   }

   private static int dropBlockLoot(
      CommandContext<CommandSourceStack> commandcontext, BlockPos blockpos, ItemStack itemstack, DropConsumer lootcommand$dropconsumer
   ) throws CommandSyntaxException {
      CommandSourceStack commandsourcestack = commandcontext.getSource();
      ServerLevel serverlevel = commandsourcestack.getLevel();
      BlockState blockstate = serverlevel.getBlockState(blockpos);
      BlockEntity blockentity = serverlevel.getBlockEntity(blockpos);
      LootContext.Builder lootcontext$builder = new LootContext.Builder(serverlevel)
         .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(blockpos))
         .withParameter(LootContextParams.BLOCK_STATE, blockstate)
         .withOptionalParameter(LootContextParams.BLOCK_ENTITY, blockentity)
         .withOptionalParameter(LootContextParams.THIS_ENTITY, commandsourcestack.getEntity())
         .withParameter(LootContextParams.TOOL, itemstack);
      List<ItemStack> list = blockstate.getDrops(lootcontext$builder);
      return lootcommand$dropconsumer.accept(commandcontext, list, list1 -> callback(commandsourcestack, list1, blockstate.getBlock().getLootTable()));
   }

   private static int dropKillLoot(CommandContext<CommandSourceStack> commandcontext, Entity entity, DropConsumer lootcommand$dropconsumer) throws CommandSyntaxException {
      if (!(entity instanceof LivingEntity)) {
         throw ERROR_NO_LOOT_TABLE.create(entity.getDisplayName());
      } else {
         ResourceLocation resourcelocation = ((LivingEntity)entity).getLootTable();
         CommandSourceStack commandsourcestack = commandcontext.getSource();
         LootContext.Builder lootcontext$builder = new LootContext.Builder(commandsourcestack.getLevel());
         Entity entity1 = commandsourcestack.getEntity();
         if (entity1 instanceof Player) {
            lootcontext$builder.withParameter(LootContextParams.LAST_DAMAGE_PLAYER, (Player)entity1);
         }

         lootcontext$builder.withParameter(LootContextParams.DAMAGE_SOURCE, DamageSource.MAGIC);
         lootcontext$builder.withOptionalParameter(LootContextParams.DIRECT_KILLER_ENTITY, entity1);
         lootcontext$builder.withOptionalParameter(LootContextParams.KILLER_ENTITY, entity1);
         lootcontext$builder.withParameter(LootContextParams.THIS_ENTITY, entity);
         lootcontext$builder.withParameter(LootContextParams.ORIGIN, commandsourcestack.getPosition());
         LootTable loottable = commandsourcestack.getServer().getLootTables().get(resourcelocation);
         List<ItemStack> list = loottable.getRandomItems(lootcontext$builder.create(LootContextParamSets.ENTITY));
         return lootcommand$dropconsumer.accept(commandcontext, list, list1 -> callback(commandsourcestack, list1, resourcelocation));
      }
   }

   private static int dropChestLoot(
      CommandContext<CommandSourceStack> commandcontext, ResourceLocation resourcelocation, DropConsumer lootcommand$dropconsumer
   ) throws CommandSyntaxException {
      CommandSourceStack commandsourcestack = commandcontext.getSource();
      LootContext.Builder lootcontext$builder = new LootContext.Builder(commandsourcestack.getLevel())
         .withOptionalParameter(LootContextParams.THIS_ENTITY, commandsourcestack.getEntity())
         .withParameter(LootContextParams.ORIGIN, commandsourcestack.getPosition());
      return drop(commandcontext, resourcelocation, lootcontext$builder.create(LootContextParamSets.CHEST), lootcommand$dropconsumer);
   }

   private static int dropFishingLoot(
      CommandContext<CommandSourceStack> commandcontext,
      ResourceLocation resourcelocation,
      BlockPos blockpos,
      ItemStack itemstack,
      DropConsumer lootcommand$dropconsumer
   ) throws CommandSyntaxException {
      CommandSourceStack commandsourcestack = commandcontext.getSource();
      LootContext lootcontext = new LootContext.Builder(commandsourcestack.getLevel())
         .withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(blockpos))
         .withParameter(LootContextParams.TOOL, itemstack)
         .withOptionalParameter(LootContextParams.THIS_ENTITY, commandsourcestack.getEntity())
         .create(LootContextParamSets.FISHING);
      return drop(commandcontext, resourcelocation, lootcontext, lootcommand$dropconsumer);
   }

   private static int drop(
      CommandContext<CommandSourceStack> commandcontext,
      ResourceLocation resourcelocation,
      LootContext lootcontext,
      DropConsumer lootcommand$dropconsumer
   ) throws CommandSyntaxException {
      CommandSourceStack commandsourcestack = commandcontext.getSource();
      LootTable loottable = commandsourcestack.getServer().getLootTables().get(resourcelocation);
      List<ItemStack> list = loottable.getRandomItems(lootcontext);
      return lootcommand$dropconsumer.accept(commandcontext, list, list1 -> callback(commandsourcestack, list1));
   }

   @FunctionalInterface
   interface Callback {
      void accept(List<ItemStack> list) throws CommandSyntaxException;
   }

   @FunctionalInterface
   interface DropConsumer {
      int accept(CommandContext<CommandSourceStack> commandcontext, List<ItemStack> list, Callback callback) throws CommandSyntaxException;
   }

   @FunctionalInterface
   interface TailProvider {
      ArgumentBuilder<CommandSourceStack, ?> construct(ArgumentBuilder<CommandSourceStack, ?> argumentbuilder, DropConsumer dropconsumer);
   }
}
