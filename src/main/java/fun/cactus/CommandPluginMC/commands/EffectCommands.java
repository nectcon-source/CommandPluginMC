package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.ImmutableList;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.MobEffectArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nullable;
import java.util.Collection;

public class EffectCommands {
   private static final SimpleCommandExceptionType ERROR_GIVE_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.effect.give.failed"));
   private static final SimpleCommandExceptionType ERROR_CLEAR_EVERYTHING_FAILED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.effect.clear.everything.failed")
   );
   private static final SimpleCommandExceptionType ERROR_CLEAR_SPECIFIC_FAILED = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.effect.clear.specific.failed")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("effect")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("clear")
                  .executes(commandcontext -> clearEffects(commandcontext.getSource(), ImmutableList.of(commandcontext.getSource().getEntityOrException())))
                  .then(
                     Commands.argument("targets", EntityArgument.entities())
                        .executes(commandcontext -> clearEffects(commandcontext.getSource(), EntityArgument.getEntities(commandcontext, "targets")))
                        .then(
                           Commands.argument("effect", MobEffectArgument.effect())
                              .executes(
                                 commandcontext -> clearEffect(
                                    commandcontext.getSource(),
                                    EntityArgument.getEntities(commandcontext, "targets"),
                                    MobEffectArgument.getEffect(commandcontext, "effect")
                                 )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("give")
                  .then(
                     Commands.argument("targets", EntityArgument.entities())
                        .then(
                           Commands.argument("effect", MobEffectArgument.effect())
                              .executes(
                                 commandcontext -> giveEffect(
                                    commandcontext.getSource(),
                                    EntityArgument.getEntities(commandcontext, "targets"),
                                    MobEffectArgument.getEffect(commandcontext, "effect"),
                                    null,
                                    0,
                                    true
                                 )
                              )
                              .then(
                                 Commands.argument("seconds", IntegerArgumentType.integer(1, 1000000))
                                    .executes(
                                       commandcontext -> giveEffect(
                                          commandcontext.getSource(),
                                          EntityArgument.getEntities(commandcontext, "targets"),
                                          MobEffectArgument.getEffect(commandcontext, "effect"),
                                          IntegerArgumentType.getInteger(commandcontext, "seconds"),
                                          0,
                                          true
                                       )
                                    )
                                    .then(
                                       Commands.argument("amplifier", IntegerArgumentType.integer(0, 255))
                                          .executes(
                                             commandcontext -> giveEffect(
                                                commandcontext.getSource(),
                                                EntityArgument.getEntities(commandcontext, "targets"),
                                                MobEffectArgument.getEffect(commandcontext, "effect"),
                                                IntegerArgumentType.getInteger(commandcontext, "seconds"),
                                                IntegerArgumentType.getInteger(commandcontext, "amplifier"),
                                                true
                                             )
                                          )
                                          .then(
                                             Commands.argument("hideParticles", BoolArgumentType.bool())
                                                .executes(
                                                   commandcontext -> giveEffect(
                                                      commandcontext.getSource(),
                                                      EntityArgument.getEntities(commandcontext, "targets"),
                                                      MobEffectArgument.getEffect(commandcontext, "effect"),
                                                      IntegerArgumentType.getInteger(commandcontext, "seconds"),
                                                      IntegerArgumentType.getInteger(commandcontext, "amplifier"),
                                                      !BoolArgumentType.getBool(commandcontext, "hideParticles")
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

   private static int giveEffect(
      CommandSourceStack commandsourcestack, Collection<? extends Entity> collection, MobEffect mobeffect, @Nullable Integer integer, int i, boolean flag
   ) throws CommandSyntaxException {
      int j = 0;
      int k;
      if (integer != null) {
         if (mobeffect.isInstantenous()) {
            k = integer;
         } else {
            k = integer * 20;
         }
      } else if (mobeffect.isInstantenous()) {
         k = 1;
      } else {
         k = 600;
      }

      for (Entity entity : collection) {
         if (entity instanceof LivingEntity) {
            MobEffectInstance mobeffectinstance = new MobEffectInstance(mobeffect, k, i, false, flag);
            if (((LivingEntity)entity).addEffect(mobeffectinstance)) {
               j++;
            }
         }
      }

      if (j == 0) {
         throw ERROR_GIVE_FAILED.create();
      } else {
         if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent(
                  "commands.effect.give.success.single", mobeffect.getDisplayName(), collection.iterator().next().getDisplayName(), k / 20
               ),
               true
            );
         } else {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.effect.give.success.multiple", mobeffect.getDisplayName(), collection.size(), k / 20), true
            );
         }

         return j;
      }
   }

   private static int clearEffects(CommandSourceStack commandsourcestack, Collection<? extends Entity> collection) throws CommandSyntaxException {
      int i = 0;

      for (Entity entity : collection) {
         if (entity instanceof LivingEntity && ((LivingEntity)entity).removeAllEffects()) {
            i++;
         }
      }

      if (i == 0) {
         throw ERROR_CLEAR_EVERYTHING_FAILED.create();
      } else {
         if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.effect.clear.everything.success.single", collection.iterator().next().getDisplayName()), true
            );
         } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.effect.clear.everything.success.multiple", collection.size()), true);
         }

         return i;
      }
   }

   private static int clearEffect(CommandSourceStack commandsourcestack, Collection<? extends Entity> collection, MobEffect mobeffect) throws CommandSyntaxException {
      int i = 0;

      for (Entity entity : collection) {
         if (entity instanceof LivingEntity && ((LivingEntity)entity).removeEffect(mobeffect)) {
            i++;
         }
      }

      if (i == 0) {
         throw ERROR_CLEAR_SPECIFIC_FAILED.create();
      } else {
         if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
               new TranslatableComponent(
                  "commands.effect.clear.specific.success.single", mobeffect.getDisplayName(), collection.iterator().next().getDisplayName()
               ),
               true
            );
         } else {
            commandsourcestack.sendSuccess(
               new TranslatableComponent("commands.effect.clear.specific.success.multiple", mobeffect.getDisplayName(), collection.size()), true
            );
         }

         return i;
      }
   }
}
