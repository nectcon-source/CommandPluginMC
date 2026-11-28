package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;

public class WeatherCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("weather")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("clear")
                  .executes(commandcontext -> setClear(commandcontext.getSource(), 6000))
                  .then(
                     Commands.argument("duration", IntegerArgumentType.integer(0, 1000000))
                        .executes(commandcontext -> setClear(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "duration") * 20))
                  )
            )
            .then(
               Commands.literal("rain")
                  .executes(commandcontext -> setRain(commandcontext.getSource(), 6000))
                  .then(
                     Commands.argument("duration", IntegerArgumentType.integer(0, 1000000))
                        .executes(commandcontext -> setRain(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "duration") * 20))
                  )
            )
            .then(
               Commands.literal("thunder")
                  .executes(commandcontext -> setThunder(commandcontext.getSource(), 6000))
                  .then(
                     Commands.argument("duration", IntegerArgumentType.integer(0, 1000000))
                        .executes(commandcontext -> setThunder(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "duration") * 20))
                  )
            )
      );
   }

   private static int setClear(CommandSourceStack commandsourcestack, int i) {
      commandsourcestack.getLevel().setWeatherParameters(i, 0, false, false);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.weather.set.clear"), true);
      return i;
   }

   private static int setRain(CommandSourceStack commandsourcestack, int i) {
      commandsourcestack.getLevel().setWeatherParameters(0, i, true, false);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.weather.set.rain"), true);
      return i;
   }

   private static int setThunder(CommandSourceStack commandsourcestack, int i) {
      commandsourcestack.getLevel().setWeatherParameters(0, i, true, true);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.weather.set.thunder"), true);
      return i;
   }
}
