package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.crafting.Recipe;

import java.util.Collection;
import java.util.Collections;

public class RecipeCommand {
   private static final SimpleCommandExceptionType ERROR_GIVE_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.recipe.give.failed"));
   private static final SimpleCommandExceptionType ERROR_TAKE_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.recipe.take.failed"));

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("recipe")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("give")
                  .then(
                     Commands.argument("targets", EntityArgument.players())
                        .then(
                           Commands.argument("recipe", ResourceLocationArgument.id())
                              .suggests(SuggestionProviders.ALL_RECIPES)
                              .executes(
                                 commandcontext -> giveRecipes(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    Collections.singleton(ResourceLocationArgument.getRecipe(commandcontext, "recipe"))
                                 )
                              )
                        )
                        .then(
                           Commands.literal("*")
                              .executes(
                                 commandcontext -> giveRecipes(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    commandcontext.getSource().getServer().getRecipeManager().getRecipes()
                                 )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("take")
                  .then(
                     Commands.argument("targets", EntityArgument.players())
                        .then(
                           Commands.argument("recipe", ResourceLocationArgument.id())
                              .suggests(SuggestionProviders.ALL_RECIPES)
                              .executes(
                                 commandcontext -> takeRecipes(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    Collections.singleton(ResourceLocationArgument.getRecipe(commandcontext, "recipe"))
                                 )
                              )
                        )
                        .then(
                           Commands.literal("*")
                              .executes(
                                 commandcontext -> takeRecipes(
                                    commandcontext.getSource(),
                                    EntityArgument.getPlayers(commandcontext, "targets"),
                                    commandcontext.getSource().getServer().getRecipeManager().getRecipes()
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static int giveRecipes(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection, Collection<Recipe<?>> collection1) throws CommandSyntaxException {
      int i = 0;

      for (ServerPlayer serverplayer : collection) {
         i += serverplayer.awardRecipes(collection1);
      }

      if (i == 0) {
         throw ERROR_GIVE_FAILED.create();
      } else {
         if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.recipe.give.success.single", collection1.size(), collection.iterator().next().getDisplayName()), true
            );
         } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.recipe.give.success.multiple", collection1.size(), collection.size()), true);
         }

         return i;
      }
   }

   private static int takeRecipes(CommandSourceStack commandsourcestack, Collection<ServerPlayer> collection, Collection<Recipe<?>> collection1) throws CommandSyntaxException {
      int i = 0;

      for (ServerPlayer serverplayer : collection) {
         i += serverplayer.resetRecipes(collection1);
      }

      if (i == 0) {
         throw ERROR_TAKE_FAILED.create();
      } else {
         if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.recipe.take.success.single", collection1.size(), collection.iterator().next().getDisplayName()), true
            );
         } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.recipe.take.success.multiple", collection1.size(), collection.size()), true);
         }

         return i;
      }
   }
}
