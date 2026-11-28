package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.ImmutableMap;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.SharedConstants;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.utils.Dumper;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfileResults;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import javax.annotation.Nullable;
import java.io.File;
import java.io.IOException;
import java.nio.file.FileSystem;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.spi.FileSystemProvider;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class DebugCommand {
   private static final Logger LOGGER = LogManager.getLogger();
   private static final SimpleCommandExceptionType ERROR_NOT_RUNNING = new SimpleCommandExceptionType(new TranslatableComponent("commands.debug.notRunning"));
   private static final SimpleCommandExceptionType ERROR_ALREADY_RUNNING = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.debug.alreadyRunning")
   );
   @Nullable
   private static final FileSystemProvider ZIP_FS_PROVIDER = FileSystemProvider.installedProviders()
      .stream()
      .filter(filesystemprovider -> filesystemprovider.getScheme().equalsIgnoreCase("jar"))
      .findFirst()
      .orElse(null);

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("debug")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(3))
            .then(Commands.literal("start").executes(commandcontext -> start(commandcontext.getSource())))
            .then(Commands.literal("stop").executes(commandcontext -> stop(commandcontext.getSource())))
            .then(Commands.literal("report").executes(commandcontext -> report(commandcontext.getSource())))
      );
   }

   private static int start(CommandSourceStack commandsourcestack) throws CommandSyntaxException {
      MinecraftServer minecraftserver = commandsourcestack.getServer();
      if (minecraftserver.isProfiling()) {
         throw ERROR_ALREADY_RUNNING.create();
      } else {
         minecraftserver.startProfiling();
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.debug.started", "Started the debug profiler. Type '/debug stop' to stop it."), true);
         return 0;
      }
   }

   private static int stop(CommandSourceStack commandsourcestack) throws CommandSyntaxException {
      MinecraftServer minecraftserver = commandsourcestack.getServer();
      if (!minecraftserver.isProfiling()) {
         throw ERROR_NOT_RUNNING.create();
      } else {
         ProfileResults profileresults = minecraftserver.finishProfiling();
         File file1 = new File(minecraftserver.getFile("debug"), "profile-results-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date()) + ".txt");
         profileresults.saveResults(file1);
         float f = (float)profileresults.getNanoDuration() / 1.0E9F;
         float f1 = profileresults.getTickDuration() / f;
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.debug.stopped", String.format(Locale.ROOT, "%.2f", f), profileresults.getTickDuration(), String.format("%.2f", f1)
            ),
            true
         );
         return Mth.floor(f1);
      }
   }

   private static int report(CommandSourceStack commandsourcestack) {
      MinecraftServer minecraftserver = commandsourcestack.getServer();
      String s = "debug-report-" + new SimpleDateFormat("yyyy-MM-dd_HH.mm.ss").format(new Date());

      try {
         Path path1 = minecraftserver.getFile("debug").toPath();
         Files.createDirectories(path1);
         Dumper dumper = new Dumper(minecraftserver);
         if (!SharedConstants.IS_RUNNING_IN_IDE && ZIP_FS_PROVIDER != null) {
            Path path2 = path1.resolve(s + ".zip");

            try (FileSystem filesystem = ZIP_FS_PROVIDER.newFileSystem(path2, ImmutableMap.of("create", "true"))) {
               dumper.saveDebugReport(filesystem.getPath("/"));
            }
         } else {
            Path path = path1.resolve(s);
            dumper.saveDebugReport(path);
         }

         commandsourcestack.sendSuccess(new TranslatableComponent("commands.debug.reportSaved", s), false);
         return 1;
      } catch (IOException ioexception) {
         LOGGER.error("Failed to save debug dump", (Throwable)ioexception);
         commandsourcestack.sendFailure(new TranslatableComponent("commands.debug.reportFailed"));
         return 0;
      }
   }
}
