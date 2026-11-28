package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.Vec2Argument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.Vec2;

import java.util.Locale;

public class WorldBorderCommand {
   private static final SimpleCommandExceptionType ERROR_SAME_CENTER = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.center.failed")
   );
   private static final SimpleCommandExceptionType ERROR_SAME_SIZE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.set.failed.nochange")
   );
   private static final SimpleCommandExceptionType ERROR_TOO_SMALL = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.set.failed.small.")
   );
   private static final SimpleCommandExceptionType ERROR_TOO_BIG = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.set.failed.big.")
   );
   private static final SimpleCommandExceptionType ERROR_SAME_WARNING_TIME = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.warning.time.failed")
   );
   private static final SimpleCommandExceptionType ERROR_SAME_WARNING_DISTANCE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.warning.distance.failed")
   );
   private static final SimpleCommandExceptionType ERROR_SAME_DAMAGE_BUFFER = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.damage.buffer.failed")
   );
   private static final SimpleCommandExceptionType ERROR_SAME_DAMAGE_AMOUNT = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.worldborder.damage.amount.failed")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("worldborder")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("add")
                  .then(
                     Commands.argument("distance", FloatArgumentType.floatArg(-6.0E7F, 6.0E7F))
                        .executes(
                           commandcontext -> setSize(
                              commandcontext.getSource(),
                              commandcontext.getSource().getLevel().getWorldBorder().getSize() + FloatArgumentType.getFloat(commandcontext, "distance"),
                              0L
                           )
                        )
                        .then(
                           Commands.argument("time", IntegerArgumentType.integer(0))
                              .executes(
                                 commandcontext -> setSize(
                                    commandcontext.getSource(),
                                    commandcontext.getSource().getLevel().getWorldBorder().getSize() + FloatArgumentType.getFloat(commandcontext, "distance"),
                                    commandcontext.getSource().getLevel().getWorldBorder().getLerpRemainingTime()
                                       + IntegerArgumentType.getInteger(commandcontext, "time") * 1000L
                                 )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("distance", FloatArgumentType.floatArg(-6.0E7F, 6.0E7F))
                        .executes(commandcontext -> setSize(commandcontext.getSource(), FloatArgumentType.getFloat(commandcontext, "distance"), 0L))
                        .then(
                           Commands.argument("time", IntegerArgumentType.integer(0))
                              .executes(
                                 commandcontext -> setSize(
                                    commandcontext.getSource(),
                                    FloatArgumentType.getFloat(commandcontext, "distance"),
                                    IntegerArgumentType.getInteger(commandcontext, "time") * 1000L
                                 )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("center")
                  .then(
                     Commands.argument("pos", Vec2Argument.vec2())
                        .executes(commandcontext -> setCenter(commandcontext.getSource(), Vec2Argument.getVec2(commandcontext, "pos")))
                  )
            )
            .then(
               Commands.literal("damage")
                  .then(
                     Commands.literal("amount")
                        .then(
                           Commands.argument("damagePerBlock", FloatArgumentType.floatArg(0.0F))
                              .executes(
                                 commandcontext -> setDamageAmount(commandcontext.getSource(), FloatArgumentType.getFloat(commandcontext, "damagePerBlock"))
                              )
                        )
                  )
                  .then(
                     Commands.literal("buffer")
                        .then(
                           Commands.argument("distance", FloatArgumentType.floatArg(0.0F))
                              .executes(commandcontext -> setDamageBuffer(commandcontext.getSource(), FloatArgumentType.getFloat(commandcontext, "distance")))
                        )
                  )
            )
            .then(Commands.literal("get").executes(commandcontext -> getSize(commandcontext.getSource())))
            .then(
               Commands.literal("warning")
                  .then(
                     Commands.literal("distance")
                        .then(
                           Commands.argument("distance", IntegerArgumentType.integer(0))
                              .executes(
                                 commandcontext -> setWarningDistance(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "distance"))
                              )
                        )
                  )
                  .then(
                     Commands.literal("time")
                        .then(
                           Commands.argument("time", IntegerArgumentType.integer(0))
                              .executes(commandcontext -> setWarningTime(commandcontext.getSource(), IntegerArgumentType.getInteger(commandcontext, "time")))
                        )
                  )
            )
      );
   }

   private static int setDamageBuffer(CommandSourceStack commandsourcestack, float f) throws CommandSyntaxException {
      WorldBorder worldborder = commandsourcestack.getLevel().getWorldBorder();
      if (worldborder.getDamageSafeZone() == f) {
         throw ERROR_SAME_DAMAGE_BUFFER.create();
      } else {
         worldborder.setDamageSafeZone(f);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.worldborder.damage.buffer.success", String.format(Locale.ROOT, "%.2f", f)), true);
         return (int)f;
      }
   }

   private static int setDamageAmount(CommandSourceStack commandsourcestack, float f) throws CommandSyntaxException {
      WorldBorder worldborder = commandsourcestack.getLevel().getWorldBorder();
      if (worldborder.getDamagePerBlock() == f) {
         throw ERROR_SAME_DAMAGE_AMOUNT.create();
      } else {
         worldborder.setDamagePerBlock(f);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.worldborder.damage.amount.success", String.format(Locale.ROOT, "%.2f", f)), true);
         return (int)f;
      }
   }

   private static int setWarningTime(CommandSourceStack commandsourcestack, int i) throws CommandSyntaxException {
      WorldBorder worldborder = commandsourcestack.getLevel().getWorldBorder();
      if (worldborder.getWarningTime() == i) {
         throw ERROR_SAME_WARNING_TIME.create();
      } else {
         worldborder.setWarningTime(i);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.worldborder.warning.time.success", i), true);
         return i;
      }
   }

   private static int setWarningDistance(CommandSourceStack commandsourcestack, int i) throws CommandSyntaxException {
      WorldBorder worldborder = commandsourcestack.getLevel().getWorldBorder();
      if (worldborder.getWarningBlocks() == i) {
         throw ERROR_SAME_WARNING_DISTANCE.create();
      } else {
         worldborder.setWarningBlocks(i);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.worldborder.warning.distance.success", i), true);
         return i;
      }
   }

   private static int getSize(CommandSourceStack commandsourcestack) {
      double d0 = commandsourcestack.getLevel().getWorldBorder().getSize();
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.worldborder.get", String.format(Locale.ROOT, "%.0f", d0)), false);
      return Mth.floor(d0 + 0.5);
   }

   private static int setCenter(CommandSourceStack commandsourcestack, Vec2 vec2) throws CommandSyntaxException {
      WorldBorder worldborder = commandsourcestack.getLevel().getWorldBorder();
      if (worldborder.getCenterX() == vec2.x && worldborder.getCenterZ() == vec2.y) {
         throw ERROR_SAME_CENTER.create();
      } else {
         worldborder.setCenter(vec2.x, vec2.y);
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.worldborder.center.success", String.format(Locale.ROOT, "%.2f", vec2.x), String.format("%.2f", vec2.y)), true
         );
         return 0;
      }
   }

   private static int setSize(CommandSourceStack commandsourcestack, double d0, long i) throws CommandSyntaxException {
      WorldBorder worldborder = commandsourcestack.getLevel().getWorldBorder();
      double d1 = worldborder.getSize();
      if (d1 == d0) {
         throw ERROR_SAME_SIZE.create();
      } else if (d0 < 1.0) {
         throw ERROR_TOO_SMALL.create();
      } else if (d0 > 6.0E7) {
         throw ERROR_TOO_BIG.create();
      } else {
         if (i > 0L) {
            worldborder.lerpSizeBetween(d1, d0, i);
            if (d0 > d1) {
               commandsourcestack.sendSuccess(
                  new TranslatableComponent("commands.worldborder.set.grow", String.format(Locale.ROOT, "%.1f", d0), Long.toString(i / 1000L)), true
               );
            } else {
               commandsourcestack.sendSuccess(
                  new TranslatableComponent("commands.worldborder.set.shrink", String.format(Locale.ROOT, "%.1f", d0), Long.toString(i / 1000L)), true
               );
            }
         } else {
            worldborder.setSize(d0);
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.worldborder.set.immediate", String.format(Locale.ROOT, "%.1f", d0)), true);
         }

         return (int)(d0 - d1);
      }
   }
}
