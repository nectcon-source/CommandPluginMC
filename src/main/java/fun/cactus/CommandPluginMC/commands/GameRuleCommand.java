package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.level.GameRules;

public class GameRuleCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      final LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("gamerule").requires(commandsourcestack -> commandsourcestack.hasPermission(2));
      GameRules.visitGameRuleTypes(
         new GameRules.GameRuleTypeVisitor() {
            @Override
            public <T extends GameRules.Value<T>> void visit(GameRules.Key<T> key, GameRules.Type<T> type) {
               literalargumentbuilder.then(
                  Commands.literal(key.getId())
                     .executes(commandcontext -> GameRuleCommand.queryRule(commandcontext.getSource(), key))
                     .then(type.createArgument("value").executes(commandcontext -> GameRuleCommand.setRule(commandcontext, key)))
               );
            }
         }
      );
      commanddispatcher.register(literalargumentbuilder);
   }

   private static <T extends GameRules.Value<T>> int setRule(CommandContext<CommandSourceStack> commandcontext, GameRules.Key<T> key) {
      CommandSourceStack commandsourcestack = commandcontext.getSource();
      GameRules.Value<T> t = commandsourcestack.getServer().getGameRules().getRule(key);
      t.setFromArgument(commandcontext, "value");
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.gamerule.set", key.getId(), t.toString()), true);
      return t.getCommandResult();
   }

   private static <T extends GameRules.Value<T>> int queryRule(CommandSourceStack commandsourcestack, GameRules.Key<T> key) {
      GameRules.Value<T> t = commandsourcestack.getServer().getGameRules().getRule(key);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.gamerule.query", key.getId(), t.toString()), false);
      return t.getCommandResult();
   }
}
