package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.TimeArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;

public class TimeCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("time")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("set")
                  .then(Commands.literal("day").executes(commandcontext -> setTime(commandcontext.getSource(), 1000)))
                  .then(Commands.literal("noon").executes(commandcontext -> setTime(commandcontext.getSource(), 6000)))
                  .then(Commands.literal("night").executes(commandcontext -> setTime(commandcontext.getSource(), 13000)))
                  .then(Commands.literal("midnight").executes(commandcontext -> setTime(commandcontext.getSource(), 18000)))
                  .then(
                     Commands.argument("time", TimeArgument.time())
                        .executes(commandcontext -> setTime(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "time")))
                  )
            )
            .then(
               Commands.literal("add")
                  .then(
                     Commands.argument("time", TimeArgument.time())
                        .executes(commandcontext -> addTime(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "time")))
                  )
            )
            .then(
               Commands.literal("query")
                  .then(
                     Commands.literal("daytime")
                        .executes(commandcontext -> queryTime(commandcontext.getSource(), getDayTime(commandcontext.getSource().getLevel())))
                  )
                  .then(
                     Commands.literal("gametime")
                        .executes(
                           commandcontext -> queryTime(commandcontext.getSource(), (int)(commandcontext.getSource().getLevel().getGameTime() % 2147483647L))
                        )
                  )
                  .then(
                     Commands.literal("day")
                        .executes(
                           commandcontext -> queryTime(
                              commandcontext.getSource(), (int)(commandcontext.getSource().getLevel().getDayTime() / 24000L % 2147483647L)
                           )
                        )
                  )
            )
      );
   }

   private static int getDayTime(ServerLevel serverlevel) {
      return (int)(serverlevel.getDayTime() % 24000L);
   }

   private static int queryTime(CommandSourceStack commandsourcestack, int i) {
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.time.query", i), false);
      return i;
   }

   public static int setTime(CommandSourceStack commandsourcestack, int i) {
      for (ServerLevel serverlevel : commandsourcestack.getServer().getAllLevels()) {
         serverlevel.setDayTime(i);
      }

      commandsourcestack.sendSuccess(new TranslatableComponent("commands.time.set", i), true);
      return getDayTime(commandsourcestack.getLevel());
   }

   public static int addTime(CommandSourceStack commandsourcestack, int i) {
      for (ServerLevel serverlevel : commandsourcestack.getServer().getAllLevels()) {
         serverlevel.setDayTime(serverlevel.getDayTime() + i);
      }

      int j = getDayTime(commandsourcestack.getLevel());
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.time.set", j), true);
      return j;
   }
}
