package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemPredicateArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;
import java.util.Collections;
import java.util.function.Predicate;

public class ClearInventoryCommands {
   private static final DynamicCommandExceptionType ERROR_SINGLE = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("clear.failed.single", object)
   );
   private static final DynamicCommandExceptionType ERROR_MULTIPLE = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("clear.failed.multiple", object)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("clear")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .executes(
               commandcontext -> clearInventory(
                  commandcontext.getSource(), Collections.singleton(commandcontext.getSource().getPlayerOrException()), itemstack -> true, -1
               )
            )
            .then(
               Commands.argument("targets", EntityArgument.players())
                  .executes(
                     commandcontext -> clearInventory(commandcontext.getSource(), EntityArgument.getPlayers(commandcontext, "targets"), itemstack -> true, -1)
                  )
                  .then(
                     Commands.argument("item", ItemPredicateArgument.itemPredicate())
                        .executes(
                           commandcontext -> clearInventory(
                              commandcontext.getSource(),
                              EntityArgument.getPlayers(commandcontext, "targets"),
                              ItemPredicateArgument.getItemPredicate(commandcontext, "item"),
                              -1
                           )
                        )
                        .then(
                           Commands.argument("maxCount", IntegerArgumentType.integer(0))
                              .executes(
                                 commandcontext -> clearInventory(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    ItemPredicateArgument.getItemPredicate(commandcontext, "item"),
                                    IntegerArgumentType.getInteger(commandcontext, "maxCount")
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static int clearInventory(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection, Predicate<ItemStack> predicate, int i) throws CommandSyntaxException {
      int j = 0;

      for (ServerPlayer serverplayer : collection) {
         j += serverplayer.inventory.clearOrCountMatchingItems(predicate, i, serverplayer.inventoryMenu.getCraftSlots());
         serverplayer.containerMenu.broadcastChanges();
         serverplayer.inventoryMenu.slotsChanged(serverplayer.inventory);
         serverplayer.broadcastCarriedItem();
      }

      if (j == 0) {
         if (collection.size() == 1) {
            throw ERROR_SINGLE.create(collection.iterator().next().getName());
         } else {
            throw ERROR_MULTIPLE.create(collection.size());
         }
      } else {
         if (i == 0) {
            if (collection.size() == 1) {
               commandsourcestack.sendSuccess(new TranslatableComponent("commands.clear.test.single", j, collection.iterator().next().getDisplayName()), true);
            } else {
               commandsourcestack.sendSuccess(new TranslatableComponent("commands.clear.test.multiple", j, collection.size()), true);
            }
         } else if (collection.size() == 1) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.clear.success.single", j, collection.iterator().next().getDisplayName()), true);
         } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.clear.success.multiple", j, collection.size()), true);
         }

         return j;
      }
   }
}
