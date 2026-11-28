package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.commands.LocateCommand;
import net.minecraft.world.level.biome.Biome;

public class LocateBiomeCommand {
   public static final DynamicCommandExceptionType ERROR_INVALID_BIOME = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.locatebiome.invalid", object)
   );
   private static final DynamicCommandExceptionType ERROR_BIOME_NOT_FOUND = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.locatebiome.notFound", object)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("locatebiome")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("biome", ResourceLocationArgument.id())
                  .suggests(SuggestionProviders.AVAILABLE_BIOMES)
                  .executes(commandcontext -> locateBiome(commandcontext.getSource(), commandcontext.getArgument("biome", ResourceLocation.class)))
            )
      );
   }

   private static int locateBiome(CommandSourceStack commandsourcestack, ResourceLocation resourcelocation) throws CommandSyntaxException {
      Biome biome = commandsourcestack.getServer()
         .registryAccess()
         .registryOrThrow(Registry.BIOME_REGISTRY)
         .getOptional(resourcelocation)
         .orElseThrow(() -> ERROR_INVALID_BIOME.create(resourcelocation));
      BlockPos blockpos = new BlockPos(commandsourcestack.getPosition());
      BlockPos blockpos1 = commandsourcestack.getLevel().findNearestBiome(biome, blockpos, 6400, 8);
      String s = resourcelocation.toString();
      if (blockpos1 == null) {
         throw ERROR_BIOME_NOT_FOUND.create(s);
      } else {
         return LocateCommand.showLocateResult(commandsourcestack, s, blockpos, blockpos1, "commands.locatebiome.success");
      }
   }
}
