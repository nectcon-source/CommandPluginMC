package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.EntitySummonArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class SummonCommand {
   private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.summon.failed"));
   private static final SimpleCommandExceptionType ERROR_DUPLICATE_UUID = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.summon.failed.uuid")
   );
   private static final SimpleCommandExceptionType INVALID_POSITION = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.summon.invalidPosition")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("summon")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("entity", EntitySummonArgument.id())
                  .suggests(SuggestionProviders.SUMMONABLE_ENTITIES)
                  .executes(
                     commandcontext -> spawnEntity(
                        commandcontext.getSource(),
                        EntitySummonArgument.getSummonableEntity(commandcontext, "entity"),
                        commandcontext.getSource().getPosition(),
                        new CompoundTag(),
                        true
                     )
                  )
                  .then(
                     Commands.argument("pos", Vec3Argument.vec3())
                        .executes(
                           commandcontext -> spawnEntity(
                              commandcontext.getSource(),
                              EntitySummonArgument.getSummonableEntity(commandcontext, "entity"),
                              Vec3Argument.getVec3(commandcontext, "pos"),
                              new CompoundTag(),
                              true
                           )
                        )
                        .then(
                           Commands.argument("nbt", CompoundTagArgument.compoundTag())
                              .executes(
                                 commandcontext -> spawnEntity(
                                    commandcontext.getSource(),
                                    EntitySummonArgument.getSummonableEntity(commandcontext, "entity"),
                                    Vec3Argument.getVec3(commandcontext, "pos"),
                                    CompoundTagArgument.getCompoundTag(commandcontext, "nbt"),
                                    false
                                 )
                              )
                        )
                  )
            )
      );
   }

   private static int spawnEntity(CommandSourceStack commandsourcestack, ResourceLocation resourcelocation, Vec3 vec3, CompoundTag compoundtag, boolean flag) throws CommandSyntaxException {
      BlockPos blockpos = new BlockPos(vec3);
      if (!Level.isInSpawnableBounds(blockpos)) {
         throw INVALID_POSITION.create();
      } else {
         CompoundTag compoundtag1 = compoundtag.copy();
         compoundtag1.putString("id", resourcelocation.toString());
         ServerLevel serverlevel = commandsourcestack.getLevel();
         Entity entity = EntityType.loadEntityRecursive(compoundtag1, serverlevel, entity1 -> {
            entity1.moveTo(vec3.x, vec3.y, vec3.z, entity1.yRot, entity1.xRot);
            return entity1;
         });
         if (entity == null) {
            throw ERROR_FAILED.create();
         } else {
            if (flag && entity instanceof Mob) {
               ((Mob)entity)
                  .finalizeSpawn(
                     commandsourcestack.getLevel(),
                     commandsourcestack.getLevel().getCurrentDifficultyAt(entity.blockPosition()),
                     MobSpawnType.COMMAND,
                     null,
                     null
                  );
            }

            if (!serverlevel.tryAddFreshEntityWithPassengers(entity)) {
               throw ERROR_DUPLICATE_UUID.create();
            } else {
               commandsourcestack.sendSuccess(new TranslatableComponent("commands.summon.success", entity.getDisplayName()), true);
               return 1;
            }
         }
      }
   }
}
