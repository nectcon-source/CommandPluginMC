package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ObjectiveArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.Score;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public class TriggerCommand {
   private static final SimpleCommandExceptionType ERROR_NOT_PRIMED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.trigger.failed.unprimed")
   );
   private static final SimpleCommandExceptionType ERROR_INVALID_OBJECTIVE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.trigger.failed.invalid")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("trigger")
            .then(
               Commands.argument("objective", ObjectiveArgument.objective())
                  .suggests((commandcontext, suggestionsbuilder) -> suggestObjectives(commandcontext.getSource(), suggestionsbuilder))
                  .executes(
                     commandcontext -> simpleTrigger(
                        commandcontext.getSource(),
                        getScore(commandcontext.getSource().getPlayerOrException(), ObjectiveArgument.getObjective(commandcontext, "objective"))
                     )
                  )
                  .then(
                     Commands.literal("add")
                        .then(
                           Commands.argument("value", IntegerArgumentType.integer())
                              .executes(
                                 commandcontext -> addValue(
                                    commandcontext.getSource(),
                                    getScore(commandcontext.getSource().getPlayerOrException(), ObjectiveArgument.getObjective(commandcontext, "objective")),
                                    IntegerArgumentType.getInteger(commandcontext, "value")
                                 )
                              )
                        )
                  )
                  .then(
                     Commands.literal("set")
                        .then(
                           Commands.argument("value", IntegerArgumentType.integer())
                              .executes(
                                 commandcontext -> setValue(
                                    commandcontext.getSource(),
                                    getScore(commandcontext.getSource().getPlayerOrException(), ObjectiveArgument.getObjective(commandcontext, "objective")),
                                    IntegerArgumentType.getInteger(commandcontext, "value")
                                 )
                              )
                        )
                  )
            )
      );
   }

   public static CompletableFuture<Suggestions> suggestObjectives(CommandSourceStack commandsourcestack, SuggestionsBuilder suggestionsbuilder) {
      Entity entity = commandsourcestack.getEntity();
      List<String> list = Lists.newArrayList();
      if (entity != null) {
         Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();
         String s = entity.getScoreboardName();

         for (Objective objective : scoreboard.getObjectives()) {
            if (objective.getCriteria() == ObjectiveCriteria.TRIGGER && scoreboard.hasPlayerScore(s, objective)) {
               Score score = scoreboard.getOrCreatePlayerScore(s, objective);
               if (!score.isLocked()) {
                  list.add(objective.getName());
               }
            }
         }
      }

      return SharedSuggestionProvider.suggest(list, suggestionsbuilder);
   }

   private static int addValue(CommandSourceStack commandsourcestack, Score score, int i) {
      score.add(i);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.trigger.add.success", score.getObjective().getFormattedDisplayName(), i), true);
      return score.getScore();
   }

   private static int setValue(CommandSourceStack commandsourcestack, Score score, int i) {
      score.setScore(i);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.trigger.set.success", score.getObjective().getFormattedDisplayName(), i), true);
      return i;
   }

   private static int simpleTrigger(CommandSourceStack commandsourcestack, Score score) {
      score.add(1);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.trigger.simple.success", score.getObjective().getFormattedDisplayName()), true);
      return score.getScore();
   }

   private static Score getScore(ServerPlayer serverplayer, Objective objective) throws CommandSyntaxException {
      if (objective.getCriteria() != ObjectiveCriteria.TRIGGER) {
         throw ERROR_INVALID_OBJECTIVE.create();
      } else {
         Scoreboard scoreboard = serverplayer.getScoreboard();
         String s = serverplayer.getScoreboardName();
         if (!scoreboard.hasPlayerScore(s, objective)) {
            throw ERROR_NOT_PRIMED.create();
         } else {
            Score score = scoreboard.getOrCreatePlayerScore(s, objective);
            if (score.isLocked()) {
               throw ERROR_NOT_PRIMED.create();
            } else {
               score.setLocked(true);
               return score;
            }
         }
      }
   }
}
