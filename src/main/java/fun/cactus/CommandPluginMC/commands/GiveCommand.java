package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.item.ItemArgument;
import net.minecraft.commands.arguments.item.ItemInput;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

import java.util.Collection;

public class GiveCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("give")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("targets", EntityArgument.players())
                  .then(
                     Commands.argument("item", ItemArgument.item())
                        .executes(
                           commandcontext -> giveItem(
                              commandcontext.getSource(), ItemArgument.getItem(commandcontext, "item"), EntityArgument.getPlayers(commandcontext, "targets"), 1
                           )
                        )
                        .then(
                           Commands.argument("count", IntegerArgumentType.integer(1))
                              .executes(
                                 commandcontext -> giveItem(
                                    commandcontext.getSource(),
                                    ItemArgument.getItem(commandcontext, "item"),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    IntegerArgumentType.getInteger(commandcontext, "count")
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static int giveItem(CommandSourceStack commandsourcestack, ItemInput iteminput, Collection<ServerPlayer> collection, int i) throws CommandSyntaxException {
      for (ServerPlayer serverplayer : collection) {
         int j = i;

         while (j > 0) {
            int k = Math.min(iteminput.getItem().getMaxStackSize(), j);
            j -= k;
            ItemStack itemstack = iteminput.createItemStack(k, false);
            boolean flag = serverplayer.inventory.add(itemstack);
            if (flag && itemstack.isEmpty()) {
               itemstack.setCount(1);
               ItemEntity itementity1 = serverplayer.drop(itemstack, false);
               if (itementity1 != null) {
                  itementity1.makeFakeItem();
               }

               serverplayer.level
                  .playSound(
                     null,
                     serverplayer.getX(),
                     serverplayer.getY(),
                     serverplayer.getZ(),
                     SoundEvents.ITEM_PICKUP,
                     SoundSource.PLAYERS,
                     0.2F,
                     ((serverplayer.getRandom().nextFloat() - serverplayer.getRandom().nextFloat()) * 0.7F + 1.0F) * 2.0F
                  );
               serverplayer.inventoryMenu.broadcastChanges();
            } else {
               ItemEntity itementity = serverplayer.drop(itemstack, false);
               if (itementity != null) {
                  itementity.setNoPickUpDelay();
                  itementity.setOwner(serverplayer.getUUID());
               }
            }
         }
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.give.success.single", i, iteminput.createItemStack(i, false).getDisplayName(), collection.iterator().next().getDisplayName()
            ),
            true
         );
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.give.success.single", i, iteminput.createItemStack(i, false).getDisplayName(), collection.size()), true
         );
      }

      return collection.size();
   }
}
