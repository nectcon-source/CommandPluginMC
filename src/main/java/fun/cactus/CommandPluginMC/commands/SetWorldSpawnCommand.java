package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.AngleArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;

public class SetWorldSpawnCommand {
   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("setworldspawn")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .executes(commandcontext -> setSpawn(commandcontext.getSource(), new BlockPos(commandcontext.getSource().getPosition()), 0.0F))
            .then(
               Commands.argument("pos", BlockPosArgument.blockPos())
                  .executes(commandcontext -> setSpawn(commandcontext.getSource(), BlockPosArgument.getOrLoadBlockPos(commandcontext, "pos"), 0.0F))
                  .then(
                     Commands.argument("angle", AngleArgument.angle())
                        .executes(
                           commandcontext -> setSpawn(
                              commandcontext.getSource(),
                              BlockPosArgument.getOrLoadBlockPos(commandcontext, "pos"),
                              AngleArgument.getAngle(commandcontext, "angle")
                           )
                        )
                  )
            )
      );
   }

   private static int setSpawn(CommandSourceStack commandsourcestack, BlockPos blockpos, float f) {
      commandsourcestack.getLevel().setDefaultSpawnPos(blockpos, f);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.setworldspawn.success", blockpos.getX(), blockpos.getY(), blockpos.getZ(), f), true);
      return 1;
   }
}
