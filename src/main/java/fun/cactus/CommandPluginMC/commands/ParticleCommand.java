package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ParticleArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

public class ParticleCommand {
   private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.particle.failed"));

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("particle")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("name", ParticleArgument.particle())
                  .executes(
                     commandcontext -> sendParticles(
                        commandcontext.getSource(),
                        ParticleArgument.getParticle(commandcontext, "name"),
                        commandcontext.getSource().getPosition(),
                        Vec3.ZERO,
                        0.0F,
                        0,
                        false,
                        commandcontext.getSource().getServer().getPlayerList().getPlayers()
                     )
                  )
                  .then(
                     Commands.argument("pos", Vec3Argument.vec3())
                        .executes(
                           commandcontext -> sendParticles(
                              commandcontext.getSource(),
                              ParticleArgument.getParticle(commandcontext, "name"),
                              Vec3Argument.getVec3(commandcontext, "pos"),
                              Vec3.ZERO,
                              0.0F,
                              0,
                              false,
                              commandcontext.getSource().getServer().getPlayerList().getPlayers()
                           )
                        )
                        .then(
                           Commands.argument("delta", Vec3Argument.vec3(false))
                              .then(
                                 Commands.argument("speed", FloatArgumentType.floatArg(0.0F))
                                    .then(
                                       Commands.argument("count", IntegerArgumentType.integer(0))
                                          .executes(
                                             commandcontext -> sendParticles(
                                                commandcontext.getSource(),
                                                ParticleArgument.getParticle(commandcontext, "name"),
                                                Vec3Argument.getVec3(commandcontext, "pos"),
                                                Vec3Argument.getVec3(commandcontext, "delta"),
                                                FloatArgumentType.getFloat(commandcontext, "speed"),
                                                IntegerArgumentType.getInteger(commandcontext, "count"),
                                                false,
                                                commandcontext.getSource().getServer().getPlayerList().getPlayers()
                                             )
                                          )
                                          .then(
                                             Commands.literal("force")
                                                .executes(
                                                   commandcontext -> sendParticles(
                                                      commandcontext.getSource(),
                                                      ParticleArgument.getParticle(commandcontext, "name"),
                                                      Vec3Argument.getVec3(commandcontext, "pos"),
                                                      Vec3Argument.getVec3(commandcontext, "delta"),
                                                      FloatArgumentType.getFloat(commandcontext, "speed"),
                                                      IntegerArgumentType.getInteger(commandcontext, "count"),
                                                      true,
                                                      commandcontext.getSource().getServer().getPlayerList().getPlayers()
                                                   )
                                                )
                                                .then(
                                                   Commands.argument("viewers", EntityArgument.players())
                                                      .executes(
                                                         commandcontext -> sendParticles(
                                                            commandcontext.getSource(),
                                                            ParticleArgument.getParticle(commandcontext, "name"),
                                                            Vec3Argument.getVec3(commandcontext, "pos"),
                                                            Vec3Argument.getVec3(commandcontext, "delta"),
                                                            FloatArgumentType.getFloat(commandcontext, "speed"),
                                                            IntegerArgumentType.getInteger(commandcontext, "count"),
                                                            true,
                                                            EntityArgument.getPlayers(commandcontext, "viewers")
                                                         )
                                                      )
                                                )
                                          )
                                          .then(
                                             Commands.literal("normal")
                                                .executes(
                                                   commandcontext -> sendParticles(
                                                      commandcontext.getSource(),
                                                      ParticleArgument.getParticle(commandcontext, "name"),
                                                      Vec3Argument.getVec3(commandcontext, "pos"),
                                                      Vec3Argument.getVec3(commandcontext, "delta"),
                                                      FloatArgumentType.getFloat(commandcontext, "speed"),
                                                      IntegerArgumentType.getInteger(commandcontext, "count"),
                                                      false,
                                                      commandcontext.getSource().getServer().getPlayerList().getPlayers()
                                                   )
                                                )
                                                .then(
                                                   Commands.argument("viewers", EntityArgument.players())
                                                      .executes(
                                                         commandcontext -> sendParticles(
                                                            commandcontext.getSource(),
                                                            ParticleArgument.getParticle(commandcontext, "name"),
                                                            Vec3Argument.getVec3(commandcontext, "pos"),
                                                            Vec3Argument.getVec3(commandcontext, "delta"),
                                                            FloatArgumentType.getFloat(commandcontext, "speed"),
                                                            IntegerArgumentType.getInteger(commandcontext, "count"),
                                                            false,
                                                            EntityArgument.getPlayers(commandcontext, "viewers")
                                                         )
                                                      )
                                                )
                                          )
                                    )
                              )
                        )
                  )
            )
      );
   }

   private static int sendParticles(
      CommandSourceStack commandsourcestack,
      ParticleOptions particleoptions,
      Vec3 vec3,
      Vec3 vec31,
      float f,
      int i,
      boolean overrideLimiter,
      Collection<ServerPlayer> collection
   ) throws CommandSyntaxException {
      int j = 0;

      for (ServerPlayer serverplayer : collection) {
         if (commandsourcestack.getLevel().sendParticles(serverplayer, particleoptions, overrideLimiter, vec3.x, vec3.y, vec3.z, i, vec31.x, vec31.y, vec31.z, f)) {
            j++;
         }
      }

      if (j == 0) {
         throw ERROR_FAILED.create();
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.particle.success", Registry.PARTICLE_TYPE.getKey(particleoptions.getType()).toString()), true
         );
         return j;
      }
   }
}
