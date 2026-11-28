package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic2CommandExceptionType;
import com.mojang.brigadier.exceptions.Dynamic3CommandExceptionType;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.UuidArgument;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

import java.util.UUID;

public class AttributeCommand {
   private static final SuggestionProvider<CommandSourceStack> AVAILABLE_ATTRIBUTES = (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggestResource(
      Registry.ATTRIBUTE.keySet(), suggestionsbuilder
   );
   private static final DynamicCommandExceptionType ERROR_NOT_LIVING_ENTITY = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.attribute.failed.entity", object)
   );
   private static final Dynamic2CommandExceptionType ERROR_NO_SUCH_ATTRIBUTE = new Dynamic2CommandExceptionType(
      (object, object1) -> new TranslatableComponent("commands.attribute.failed.no_attribute", object, object1)
   );
   private static final Dynamic3CommandExceptionType ERROR_NO_SUCH_MODIFIER = new Dynamic3CommandExceptionType(
      (object, object1, object2) -> new TranslatableComponent("commands.attribute.failed.no_modifier", object1, object, object2)
   );
   private static final Dynamic3CommandExceptionType ERROR_MODIFIER_ALREADY_PRESENT = new Dynamic3CommandExceptionType(
      (object, object1, object2) -> new TranslatableComponent("commands.attribute.failed.modifier_already_present", object2, object1, object)
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("attribute")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.argument("target", EntityArgument.entity())
                  .then(
                     Commands.argument("attribute", ResourceLocationArgument.id())
                        .suggests(AVAILABLE_ATTRIBUTES)
                        .then(
                           Commands.literal("get")
                              .executes(
                                 commandcontext -> getAttributeValue(
                                    commandcontext.getSource(),
                                    EntityArgument.getEntity(commandcontext, "target"),
                                    ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                    1.0
                                 )
                              )
                              .then(
                                 Commands.argument("scale", DoubleArgumentType.doubleArg())
                                    .executes(
                                       commandcontext -> getAttributeValue(
                                          commandcontext.getSource(),
                                          EntityArgument.getEntity(commandcontext, "target"),
                                          ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                          DoubleArgumentType.getDouble(commandcontext, "scale")
                                       )
                                    )
                              )
                        )
                        .then(
                           Commands.literal("base")
                              .then(
                                 Commands.literal("set")
                                    .then(
                                       Commands.argument("value", DoubleArgumentType.doubleArg())
                                          .executes(
                                             commandcontext -> setAttributeBase(
                                                commandcontext.getSource(),
                                                EntityArgument.getEntity(commandcontext, "target"),
                                                ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                DoubleArgumentType.getDouble(commandcontext, "value")
                                             )
                                          )
                                    )
                              )
                              .then(
                                 Commands.literal("get")
                                    .executes(
                                       commandcontext -> getAttributeBase(
                                          commandcontext.getSource(),
                                          EntityArgument.getEntity(commandcontext, "target"),
                                          ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                          1.0
                                       )
                                    )
                                    .then(
                                       Commands.argument("scale", DoubleArgumentType.doubleArg())
                                          .executes(
                                             commandcontext -> getAttributeBase(
                                                commandcontext.getSource(),
                                                EntityArgument.getEntity(commandcontext, "target"),
                                                ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                DoubleArgumentType.getDouble(commandcontext, "scale")
                                             )
                                          )
                                    )
                              )
                        )
                        .then(
                           Commands.literal("modifier")
                              .then(
                                 Commands.literal("add")
                                    .then(
                                       Commands.argument("uuid", UuidArgument.uuid())
                                          .then(
                                             Commands.argument("name", StringArgumentType.string())
                                                .then(
                                                   Commands.argument("value", DoubleArgumentType.doubleArg())
                                                      .then(
                                                         Commands.literal("add")
                                                            .executes(
                                                               commandcontext -> addModifier(
                                                                  commandcontext.getSource(),
                                                                  EntityArgument.getEntity(commandcontext, "target"),
                                                                  ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                                  UuidArgument.getUuid(commandcontext, "uuid"),
                                                                  StringArgumentType.getString(commandcontext, "name"),
                                                                  DoubleArgumentType.getDouble(commandcontext, "value"),
                                                                  AttributeModifier.Operation.ADDITION
                                                               )
                                                            )
                                                      )
                                                      .then(
                                                         Commands.literal("multiply")
                                                            .executes(
                                                               commandcontext -> addModifier(
                                                                  commandcontext.getSource(),
                                                                  EntityArgument.getEntity(commandcontext, "target"),
                                                                  ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                                  UuidArgument.getUuid(commandcontext, "uuid"),
                                                                  StringArgumentType.getString(commandcontext, "name"),
                                                                  DoubleArgumentType.getDouble(commandcontext, "value"),
                                                                  AttributeModifier.Operation.MULTIPLY_TOTAL
                                                               )
                                                            )
                                                      )
                                                      .then(
                                                         Commands.literal("multiply_base")
                                                            .executes(
                                                               commandcontext -> addModifier(
                                                                  commandcontext.getSource(),
                                                                  EntityArgument.getEntity(commandcontext, "target"),
                                                                  ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                                  UuidArgument.getUuid(commandcontext, "uuid"),
                                                                  StringArgumentType.getString(commandcontext, "name"),
                                                                  DoubleArgumentType.getDouble(commandcontext, "value"),
                                                                  AttributeModifier.Operation.MULTIPLY_BASE
                                                               )
                                                            )
                                                      )
                                                )
                                          )
                                    )
                              )
                              .then(
                                 Commands.literal("remove")
                                    .then(
                                       Commands.argument("uuid", UuidArgument.uuid())
                                          .executes(
                                             commandcontext -> removeModifier(
                                                commandcontext.getSource(),
                                                EntityArgument.getEntity(commandcontext, "target"),
                                                ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                UuidArgument.getUuid(commandcontext, "uuid")
                                             )
                                          )
                                    )
                              )
                              .then(
                                 Commands.literal("value")
                                    .then(
                                       Commands.literal("get")
                                          .then(
                                             Commands.argument("uuid", UuidArgument.uuid())
                                                .executes(
                                                   commandcontext -> getAttributeModifier(
                                                      commandcontext.getSource(),
                                                      EntityArgument.getEntity(commandcontext, "target"),
                                                      ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                      UuidArgument.getUuid(commandcontext, "uuid"),
                                                      1.0
                                                   )
                                                )
                                                .then(
                                                   Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                      .executes(
                                                         commandcontext -> getAttributeModifier(
                                                            commandcontext.getSource(),
                                                            EntityArgument.getEntity(commandcontext, "target"),
                                                            ResourceLocationArgument.getAttribute(commandcontext, "attribute"),
                                                            UuidArgument.getUuid(commandcontext, "uuid"),
                                                            DoubleArgumentType.getDouble(commandcontext, "scale")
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

   private static AttributeInstance getAttributeInstance(Entity entity, Attribute attribute) throws CommandSyntaxException {
      AttributeInstance attributeinstance = getLivingEntity(entity).getAttributes().getInstance(attribute);
      if (attributeinstance == null) {
         throw ERROR_NO_SUCH_ATTRIBUTE.create(entity.getName(), new TranslatableComponent(attribute.getDescriptionId()));
      } else {
         return attributeinstance;
      }
   }

   private static LivingEntity getLivingEntity(Entity entity) throws CommandSyntaxException {
      if (!(entity instanceof LivingEntity)) {
         throw ERROR_NOT_LIVING_ENTITY.create(entity.getName());
      } else {
         return (LivingEntity)entity;
      }
   }

   private static LivingEntity getEntityWithAttribute(Entity entity, Attribute attribute) throws CommandSyntaxException {
      LivingEntity livingentity = getLivingEntity(entity);
      if (!livingentity.getAttributes().hasAttribute(attribute)) {
         throw ERROR_NO_SUCH_ATTRIBUTE.create(entity.getName(), new TranslatableComponent(attribute.getDescriptionId()));
      } else {
         return livingentity;
      }
   }

   private static int getAttributeValue(CommandSourceStack commandsourcestack, Entity entity, Attribute attribute, double d0) throws CommandSyntaxException {
      LivingEntity livingentity = getEntityWithAttribute(entity, attribute);
      double d1 = livingentity.getAttributeValue(attribute);
      commandsourcestack.sendSuccess(
         new TranslatableComponent("commands.attribute.value.get.success", new TranslatableComponent(attribute.getDescriptionId()), entity.getName(), d1),
         false
      );
      return (int)(d1 * d0);
   }

   private static int getAttributeBase(CommandSourceStack commandsourcestack, Entity entity, Attribute attribute, double d0) throws CommandSyntaxException {
      LivingEntity livingentity = getEntityWithAttribute(entity, attribute);
      double d1 = livingentity.getAttributeBaseValue(attribute);
      commandsourcestack.sendSuccess(
         new TranslatableComponent("commands.attribute.base_value.get.success", new TranslatableComponent(attribute.getDescriptionId()), entity.getName(), d1),
         false
      );
      return (int)(d1 * d0);
   }

   private static int getAttributeModifier(CommandSourceStack commandsourcestack, Entity entity, Attribute attribute, UUID uuid, double d0) throws CommandSyntaxException {
      LivingEntity livingentity = getEntityWithAttribute(entity, attribute);
      AttributeMap attributemap = livingentity.getAttributes();
      if (!attributemap.hasModifier(attribute, uuid)) {
         throw ERROR_NO_SUCH_MODIFIER.create(entity.getName(), new TranslatableComponent(attribute.getDescriptionId()), uuid);
      } else {
         double d1 = attributemap.getModifierValue(attribute, uuid);
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.attribute.modifier.value.get.success", uuid, new TranslatableComponent(attribute.getDescriptionId()), entity.getName(), d1
            ),
            false
         );
         return (int)(d1 * d0);
      }
   }

   private static int setAttributeBase(CommandSourceStack commandsourcestack, Entity entity, Attribute attribute, double d0) throws CommandSyntaxException {
      getAttributeInstance(entity, attribute).setBaseValue(d0);
      commandsourcestack.sendSuccess(
         new TranslatableComponent("commands.attribute.base_value.set.success", new TranslatableComponent(attribute.getDescriptionId()), entity.getName(), d0),
         false
      );
      return 1;
   }

   private static int addModifier(
      CommandSourceStack commandsourcestack,
      Entity entity,
      Attribute attribute,
      UUID uuid,
      String s,
      double d0,
      AttributeModifier.Operation attributemodifier$operation
   ) throws CommandSyntaxException {
      AttributeInstance attributeinstance = getAttributeInstance(entity, attribute);
      AttributeModifier attributemodifier = new AttributeModifier(uuid, s, d0, attributemodifier$operation);
      if (attributeinstance.hasModifier(attributemodifier)) {
         throw ERROR_MODIFIER_ALREADY_PRESENT.create(entity.getName(), new TranslatableComponent(attribute.getDescriptionId()), uuid);
      } else {
         attributeinstance.addPermanentModifier(attributemodifier);
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.attribute.modifier.add.success", uuid, new TranslatableComponent(attribute.getDescriptionId()), entity.getName()
            ),
            false
         );
         return 1;
      }
   }

   private static int removeModifier(CommandSourceStack commandsourcestack, Entity entity, Attribute attribute, UUID uuid) throws CommandSyntaxException {
      AttributeInstance attributeinstance = getAttributeInstance(entity, attribute);
      if (attributeinstance.removePermanentModifier(uuid)) {
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.attribute.modifier.remove.success", uuid, new TranslatableComponent(attribute.getDescriptionId()), entity.getName()
            ),
            false
         );
         return 1;
      } else {
         throw ERROR_NO_SUCH_MODIFIER.create(entity.getName(), new TranslatableComponent(attribute.getDescriptionId()), uuid);
      }
   }
}
