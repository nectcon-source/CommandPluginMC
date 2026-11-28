package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;

public class SaveAllCommand {
   private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.save.failed"));

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("save-all")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(4))
            .executes(commandcontext -> saveAll(commandcontext.getSource(), false))
            .then(Commands.literal("flush").executes(commandcontext -> saveAll(commandcontext.getSource(), true)))
      );
   }

   private static int saveAll(CommandSourceStack commandsourcestack, boolean flag) throws CommandSyntaxException {
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.save.saving"), false);
      MinecraftServer minecraftserver = commandsourcestack.getServer();
      minecraftserver.getPlayerList().saveAll();
      boolean flag1 = minecraftserver.saveAllChunks(true, flag, true);
      if (!flag1) {
         throw ERROR_FAILED.create();
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.save.success"), true);
         return 1;
      }
   }
}
