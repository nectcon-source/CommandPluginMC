package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Coordinates;
import net.minecraft.commands.arguments.coordinates.RotationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.arguments.coordinates.WorldCoordinates;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.game.clientbound.player.ClientboundPlayerPositionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nullable;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

public class TeleportCommand {
   private static final SimpleCommandExceptionType INVALID_POSITION = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.teleport.invalidPosition")
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      LiteralCommandNode<CommandSourceStack> literalcommandnode = commanddispatcher.register(
         Commands.literal("teleport")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("targets", EntityArgument.entities())
                  .then(
                     Commands.argument("location", Vec3Argument.vec3())
                        .executes(
                           commandcontext -> teleportToPos(
                              commandcontext.getSource(),
                              EntityArgument.getEntities(commandcontext, "targets"),
                              commandcontext.getSource().getLevel(),
                              Vec3Argument.getCoordinates(commandcontext, "location"),
                              null,
                              null
                           )
                        )
                        .then(
                           Commands.argument("rotation", RotationArgument.rotation())
                              .executes(
                                 commandcontext -> teleportToPos(
                                    commandcontext.getSource(),
                                    EntityArgument.getEntities(commandcontext, "targets"),
                                    commandcontext.getSource().getLevel(),
                                    Vec3Argument.getCoordinates(commandcontext, "location"),
                                    RotationArgument.getRotation(commandcontext, "rotation"),
                                    null
                                 )
                              )
                        )
                        .then(
                           Commands.literal("facing")
                              .then(
                                 Commands.literal("entity")
                                    .then(
                                       Commands.argument("facingEntity", EntityArgument.entity())
                                          .executes(
                                             commandcontext -> teleportToPos(
                                                commandcontext.getSource(),
                                                EntityArgument.getEntities(commandcontext, "targets"),
                                                commandcontext.getSource().getLevel(),
                                                Vec3Argument.getCoordinates(commandcontext, "location"),
                                                null,
                                                new LookAt(
                                                   EntityArgument.getEntity(commandcontext, "facingEntity"), EntityAnchorArgument.Anchor.FEET
                                                )
                                             )
                                          )
                                          .then(
                                             Commands.argument("facingAnchor", EntityAnchorArgument.anchor())
                                                .executes(
                                                   commandcontext -> teleportToPos(
                                                      commandcontext.getSource(),
                                                      EntityArgument.getEntities(commandcontext, "targets"),
                                                      commandcontext.getSource().getLevel(),
                                                      Vec3Argument.getCoordinates(commandcontext, "location"),
                                                      null,
                                                      new LookAt(
                                                         EntityArgument.getEntity(commandcontext, "facingEntity"),
                                                         EntityAnchorArgument.getAnchor(commandcontext, "facingAnchor")
                                                      )
                                                   )
                                                )
                                          )
                                    )
                              )
                              .then(
                                 Commands.argument("facingLocation", Vec3Argument.vec3())
                                    .executes(
                                       commandcontext -> teleportToPos(
                                          commandcontext.getSource(),
                                          EntityArgument.getEntities(commandcontext, "targets"),
                                          commandcontext.getSource().getLevel(),
                                          Vec3Argument.getCoordinates(commandcontext, "location"),
                                          null,
                                          new LookAt(Vec3Argument.getVec3(commandcontext, "facingLocation"))
                                       )
                                    )
                              )
                        )
                  )
                  .then(
                     Commands.argument("destination", EntityArgument.entity())
                        .executes(
                           commandcontext -> teleportToEntity(
                              commandcontext.getSource(),
                              EntityArgument.getEntities(commandcontext, "targets"),
                              EntityArgument.getEntity(commandcontext, "destination")
                           )
                        )
                  )
            )
            .then(
               Commands.argument("location", Vec3Argument.vec3())
                  .executes(
                     commandcontext -> teleportToPos(
                        commandcontext.getSource(),
                        Collections.singleton(commandcontext.getSource().getEntityOrException()),
                        commandcontext.getSource().getLevel(),
                        Vec3Argument.getCoordinates(commandcontext, "location"),
                        WorldCoordinates.current(),
                        null
                     )
                  )
            )
            .then(
               Commands.argument("destination", EntityArgument.entity())
                  .executes(
                     commandcontext -> teleportToEntity(
                        commandcontext.getSource(),
                        Collections.singleton(commandcontext.getSource().getEntityOrException()),
                        EntityArgument.getEntity(commandcontext, "destination")
                     )
                  )
            )
      );
      commanddispatcher.register(Commands.literal("tp").requires(commandsourcestack -> commandsourcestack.hasPermission(2)).redirect(literalcommandnode));
   }

   private static int teleportToEntity(CommandSourceStack commandsourcestack, Collection<? extends Entity> collection, Entity entity) throws CommandSyntaxException {
      for (Entity entity1 : collection) {
         performTeleport(
            commandsourcestack,
            entity1,
            (ServerLevel)entity.level,
            entity.getX(),
            entity.getY(),
            entity.getZ(),
            EnumSet.noneOf(ClientboundPlayerPositionPacket.RelativeArgument.class),
            entity.yRot,
            entity.xRot,
            null
         );
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.teleport.success.entity.single", collection.iterator().next().getDisplayName(), entity.getDisplayName()), true
         );
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.teleport.success.entity.multiple", collection.size(), entity.getDisplayName()), true
         );
      }

      return collection.size();
   }

   private static int teleportToPos(
      CommandSourceStack commandsourcestack,
      Collection<? extends Entity> collection,
      ServerLevel serverlevel,
      Coordinates coordinates,
      @Nullable Coordinates coordinates1,
      @Nullable LookAt teleportcommand$lookat
   ) throws CommandSyntaxException {
      Vec3 vec3 = coordinates.getPosition(commandsourcestack);
      Vec2 vec2 = coordinates1 == null ? null : coordinates1.getRotation(commandsourcestack);
      Set<ClientboundPlayerPositionPacket.RelativeArgument> set = EnumSet.noneOf(ClientboundPlayerPositionPacket.RelativeArgument.class);
      if (coordinates.isXRelative()) {
         set.add(ClientboundPlayerPositionPacket.RelativeArgument.X);
      }

      if (coordinates.isYRelative()) {
         set.add(ClientboundPlayerPositionPacket.RelativeArgument.Y);
      }

      if (coordinates.isZRelative()) {
         set.add(ClientboundPlayerPositionPacket.RelativeArgument.Z);
      }

      if (coordinates1 == null) {
         set.add(ClientboundPlayerPositionPacket.RelativeArgument.X_ROT);
         set.add(ClientboundPlayerPositionPacket.RelativeArgument.Y_ROT);
      } else {
         if (coordinates1.isXRelative()) {
            set.add(ClientboundPlayerPositionPacket.RelativeArgument.X_ROT);
         }

         if (coordinates1.isYRelative()) {
            set.add(ClientboundPlayerPositionPacket.RelativeArgument.Y_ROT);
         }
      }

      for (Entity entity : collection) {
         if (coordinates1 == null) {
            performTeleport(commandsourcestack, entity, serverlevel, vec3.x, vec3.y, vec3.z, set, entity.yRot, entity.xRot, teleportcommand$lookat);
         } else {
            performTeleport(commandsourcestack, entity, serverlevel, vec3.x, vec3.y, vec3.z, set, vec2.y, vec2.x, teleportcommand$lookat);
         }
      }

      if (collection.size() == 1) {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.teleport.success.location.single", collection.iterator().next().getDisplayName(), vec3.x, vec3.y, vec3.z), true
         );
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent("commands.teleport.success.location.multiple", collection.size(), vec3.x, vec3.y, vec3.z), true
         );
      }

      return collection.size();
   }

   private static void performTeleport(
      CommandSourceStack commandsourcestack,
      Entity entity,
      ServerLevel serverlevel,
      double d0,
      double d1,
      double d2,
      Set<ClientboundPlayerPositionPacket.RelativeArgument> set,
      float f,
      float f1,
      @Nullable LookAt teleportcommand$lookat
   ) throws CommandSyntaxException {
      BlockPos blockpos = new BlockPos(d0, d1, d2);
      if (!Level.isInSpawnableBounds(blockpos)) {
         throw INVALID_POSITION.create();
      } else {
         if (entity instanceof ServerPlayer) {
            ChunkPos chunkpos = new ChunkPos(new BlockPos(d0, d1, d2));
            serverlevel.getChunkSource().addRegionTicket(TicketType.POST_TELEPORT, chunkpos, 1, entity.getId());
            entity.stopRiding();
            if (((ServerPlayer)entity).isSleeping()) {
               ((ServerPlayer)entity).stopSleepInBed(true, true);
            }

            if (serverlevel == entity.level) {
               ((ServerPlayer)entity).connection.teleport(d0, d1, d2, f, f1, set);
            } else {
               ((ServerPlayer)entity).teleportTo(serverlevel, d0, d1, d2, f, f1);
            }

            entity.setYHeadRot(f);
         } else {
            float f3 = Mth.wrapDegrees(f);
            float f2 = Mth.wrapDegrees(f1);
            f2 = Mth.clamp(f2, -90.0F, 90.0F);
            if (serverlevel == entity.level) {
               entity.moveTo(d0, d1, d2, f3, f2);
               entity.setYHeadRot(f3);
            } else {
               entity.unRide();
               Entity entity1 = entity;
               entity = entity.getType().create(serverlevel);
               if (entity == null) {
                  return;
               }

               entity.restoreFrom(entity1);
               entity.moveTo(d0, d1, d2, f3, f2);
               entity.setYHeadRot(f3);
               serverlevel.addFromAnotherDimension(entity);
               entity1.removed = true;
            }
         }

         if (teleportcommand$lookat != null) {
            teleportcommand$lookat.perform(commandsourcestack, entity);
         }

         if (!(entity instanceof LivingEntity) || !((LivingEntity)entity).isFallFlying()) {
            entity.setDeltaMovement(entity.getDeltaMovement().multiply(1.0, 0.0, 1.0));
            entity.setOnGround(true);
         }

         if (entity instanceof PathfinderMob) {
            ((PathfinderMob)entity).getNavigation().stop();
         }
      }
   }

   static class LookAt {
      private final Vec3 position;
      private final Entity entity;
      private final EntityAnchorArgument.Anchor anchor;

      public LookAt(Entity entity, EntityAnchorArgument.Anchor entityanchorargument$anchor) {
         this.entity = entity;
         this.anchor = entityanchorargument$anchor;
         this.position = entityanchorargument$anchor.apply(entity);
      }

      public LookAt(Vec3 vec3) {
         this.entity = null;
         this.position = vec3;
         this.anchor = null;
      }

      public void perform(CommandSourceStack commandsourcestack, Entity entity) {
         if (this.entity != null) {
            if (entity instanceof ServerPlayer) {
               ((ServerPlayer)entity).lookAt(commandsourcestack.getAnchor(), this.entity, this.anchor);
            } else {
               entity.lookAt(commandsourcestack.getAnchor(), this.position);
            }
         } else {
            entity.lookAt(commandsourcestack.getAnchor(), this.position);
         }
      }
   }
}
