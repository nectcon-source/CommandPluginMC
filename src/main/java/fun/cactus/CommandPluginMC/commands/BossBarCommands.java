package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.bossevents.CustomBossEvent;
import net.minecraft.server.bossevents.CustomBossEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.player.Player;

import java.util.Collection;
import java.util.Collections;

public class BossBarCommands {
   private static final DynamicCommandExceptionType ERROR_ALREADY_EXISTS = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.bossbar.create.failed", object)
   );
   private static final DynamicCommandExceptionType ERROR_DOESNT_EXIST = new DynamicCommandExceptionType(
      object -> new TranslatableComponent("commands.bossbar.unknown", object)
   );
   private static final SimpleCommandExceptionType ERROR_NO_PLAYER_CHANGE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.players.unchanged")
   );
   private static final SimpleCommandExceptionType ERROR_NO_NAME_CHANGE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.name.unchanged")
   );
   private static final SimpleCommandExceptionType ERROR_NO_COLOR_CHANGE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.color.unchanged")
   );
   private static final SimpleCommandExceptionType ERROR_NO_STYLE_CHANGE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.style.unchanged")
   );
   private static final SimpleCommandExceptionType ERROR_NO_VALUE_CHANGE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.value.unchanged")
   );
   private static final SimpleCommandExceptionType ERROR_NO_MAX_CHANGE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.max.unchanged")
   );
   private static final SimpleCommandExceptionType ERROR_ALREADY_HIDDEN = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.visibility.unchanged.hidden")
   );
   private static final SimpleCommandExceptionType ERROR_ALREADY_VISIBLE = new SimpleCommandExceptionType(
      new TranslatableComponent("commands.bossbar.set.visibility.unchanged.visible")
   );
   public static final SuggestionProvider<CommandSourceStack> SUGGEST_BOSS_BAR = (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggestResource(
      commandcontext.getSource().getServer().getCustomBossEvents().getIds(), suggestionsbuilder
   );

   public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
      commanddispatcher.register(
         Commands.literal("bossbar")
            .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
            .then(
               Commands.literal("add")
                  .then(
                     Commands.argument("id", ResourceLocationArgument.id())
                        .then(
                           Commands.argument("name", ComponentArgument.textComponent())
                              .executes(
                                 commandcontext -> createBar(
                                    commandcontext.getSource(),
                                    ResourceLocationArgument.getId(commandcontext, "id"),
                                    ComponentArgument.getComponent(commandcontext, "name")
                                 )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("remove")
                  .then(
                     Commands.argument("id", ResourceLocationArgument.id())
                        .suggests(SUGGEST_BOSS_BAR)
                        .executes(commandcontext -> removeBar(commandcontext.getSource(), getBossBar(commandcontext)))
                  )
            )
            .then(Commands.literal("list").executes(commandcontext -> listBars(commandcontext.getSource())))
            .then(
               Commands.literal("set")
                  .then(
                     Commands.argument("id", ResourceLocationArgument.id())
                        .suggests(SUGGEST_BOSS_BAR)
                        .then(
                           Commands.literal("name")
                              .then(
                                 Commands.argument("name", ComponentArgument.textComponent())
                                    .executes(
                                       commandcontext -> setName(
                                          commandcontext.getSource(), getBossBar(commandcontext), ComponentArgument.getComponent(commandcontext, "name")
                                       )
                                    )
                              )
                        )
                        .then(
                           Commands.literal("color")
                              .then(
                                 Commands.literal("pink")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.PINK))
                              )
                              .then(
                                 Commands.literal("blue")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.BLUE))
                              )
                              .then(
                                 Commands.literal("red")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.RED))
                              )
                              .then(
                                 Commands.literal("green")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.GREEN))
                              )
                              .then(
                                 Commands.literal("yellow")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.YELLOW))
                              )
                              .then(
                                 Commands.literal("purple")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.PURPLE))
                              )

                              .then(
                                 Commands.literal("white")
                                    .executes(commandcontext -> setColor(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarColor.WHITE))
                              )
                        )
                        .then(
                           Commands.literal("style")
                              .then(
                                 Commands.literal("progress")
                                    .executes(
                                       commandcontext -> setStyle(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarOverlay.PROGRESS)
                                    )
                              )
                              .then(
                                 Commands.literal("notched_6")
                                    .executes(
                                       commandcontext -> setStyle(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarOverlay.NOTCHED_6)
                                    )
                              )
                              .then(
                                 Commands.literal("notched_10")
                                    .executes(
                                       commandcontext -> setStyle(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarOverlay.NOTCHED_10)
                                    )
                              )
                              .then(
                                 Commands.literal("notched_12")
                                    .executes(
                                       commandcontext -> setStyle(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarOverlay.NOTCHED_12)
                                    )
                              )
                              .then(
                                 Commands.literal("notched_20")
                                    .executes(
                                       commandcontext -> setStyle(commandcontext.getSource(), getBossBar(commandcontext), BossEvent.BossBarOverlay.NOTCHED_20)
                                    )
                              )
                        )
                        .then(
                           Commands.literal("value")
                              .then(
                                 Commands.argument("value", IntegerArgumentType.integer(0))
                                    .executes(
                                       commandcontext -> setValue(
                                          commandcontext.getSource(), getBossBar(commandcontext), IntegerArgumentType.getInteger(commandcontext, "value")
                                       )
                                    )
                              )
                        )
                        .then(
                           Commands.literal("max")
                              .then(
                                 Commands.argument("max", IntegerArgumentType.integer(1))
                                    .executes(
                                       commandcontext -> setMax(
                                          commandcontext.getSource(), getBossBar(commandcontext), IntegerArgumentType.getInteger(commandcontext, "max")
                                       )
                                    )
                              )
                        )
                        .then(
                           Commands.literal("visible")
                              .then(
                                 Commands.argument("visible", BoolArgumentType.bool())
                                    .executes(
                                       commandcontext -> setVisible(
                                          commandcontext.getSource(), getBossBar(commandcontext), BoolArgumentType.getBool(commandcontext, "visible")
                                       )
                                    )
                              )
                        )
                        .then(
                           Commands.literal("players")
                              .executes(commandcontext -> setPlayers(commandcontext.getSource(), getBossBar(commandcontext), Collections.emptyList()))
                              .then(
                                 Commands.argument("targets", EntityArgument.players())
                                    .executes(
                                       commandcontext -> setPlayers(
                                          commandcontext.getSource(), getBossBar(commandcontext), EntityArgument.getOptionalPlayers(commandcontext, "targets")
                                       )
                                    )
                              )
                        )
                  )
            )
            .then(
               Commands.literal("get")
                  .then(
                     Commands.argument("id", ResourceLocationArgument.id())
                        .suggests(SUGGEST_BOSS_BAR)
                        .then(Commands.literal("value").executes(commandcontext -> getValue(commandcontext.getSource(), getBossBar(commandcontext))))
                        .then(Commands.literal("max").executes(commandcontext -> getMax(commandcontext.getSource(), getBossBar(commandcontext))))
                        .then(Commands.literal("visible").executes(commandcontext -> getVisible(commandcontext.getSource(), getBossBar(commandcontext))))
                        .then(Commands.literal("players").executes(commandcontext -> getPlayers(commandcontext.getSource(), getBossBar(commandcontext))))
                  )
            )
      );
   }

   private static int getValue(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent) {
      commandsourcestack.sendSuccess(
         new TranslatableComponent("commands.bossbar.get.value", custombossevent.getDisplayName(), custombossevent.getValue()), true
      );
      return custombossevent.getValue();
   }

   private static int getMax(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent) {
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.get.max", custombossevent.getDisplayName(), custombossevent.getMax()), true);
      return custombossevent.getMax();
   }

   private static int getVisible(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent) {
      if (custombossevent.isVisible()) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.get.visible.visible", custombossevent.getDisplayName()), true);
         return 1;
      } else {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.get.visible.hidden", custombossevent.getDisplayName()), true);
         return 0;
      }
   }

   private static int getPlayers(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent) {
      if (custombossevent.getPlayers().isEmpty()) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.get.players.none", custombossevent.getDisplayName()), true);
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.bossbar.get.players.some",
               custombossevent.getDisplayName(),
               custombossevent.getPlayers().size(),
               ComponentUtils.formatList(custombossevent.getPlayers(), Player::getDisplayName)
            ),
            true
         );
      }

      return custombossevent.getPlayers().size();
   }

   private static int setVisible(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, boolean flag) throws CommandSyntaxException {
      if (custombossevent.isVisible() == flag) {
         if (flag) {
            throw ERROR_ALREADY_VISIBLE.create();
         } else {
            throw ERROR_ALREADY_HIDDEN.create();
         }
      } else {
         custombossevent.setVisible(flag);
         if (flag) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.visible.success.visible", custombossevent.getDisplayName()), true);
         } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.visible.success.hidden", custombossevent.getDisplayName()), true);
         }

         return 0;
      }
   }

   private static int setValue(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, int i) throws CommandSyntaxException {
      if (custombossevent.getValue() == i) {
         throw ERROR_NO_VALUE_CHANGE.create();
      } else {
         custombossevent.setValue(i);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.value.success", custombossevent.getDisplayName(), i), true);
         return i;
      }
   }

   private static int setMax(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, int i) throws CommandSyntaxException {
      if (custombossevent.getMax() == i) {
         throw ERROR_NO_MAX_CHANGE.create();
      } else {
         custombossevent.setMax(i);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.max.success", custombossevent.getDisplayName(), i), true);
         return i;
      }
   }

   private static int setColor(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, BossEvent.BossBarColor bossevent$bossbarcolor) throws CommandSyntaxException {
      if (custombossevent.getColor().equals(bossevent$bossbarcolor)) {
         throw ERROR_NO_COLOR_CHANGE.create();
      } else {
         custombossevent.setColor(bossevent$bossbarcolor);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.color.success", custombossevent.getDisplayName()), true);
         return 0;
      }
   }

   private static int setStyle(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, BossEvent.BossBarOverlay bossevent$bossbaroverlay) throws CommandSyntaxException {
      if (custombossevent.getOverlay().equals(bossevent$bossbaroverlay)) {
         throw ERROR_NO_STYLE_CHANGE.create();
      } else {
         custombossevent.setOverlay(bossevent$bossbaroverlay);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.style.success", custombossevent.getDisplayName()), true);
         return 0;
      }
   }

   private static int setName(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, Component component) throws CommandSyntaxException {
      Component component1 = ComponentUtils.updateForEntity(commandsourcestack, component, null, 0);
      if (custombossevent.getName().equals(component1)) {
         throw ERROR_NO_NAME_CHANGE.create();
      } else {
         custombossevent.setName(component1);
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.name.success", custombossevent.getDisplayName()), true);
         return 0;
      }
   }

   private static int setPlayers(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent, Collection<ServerPlayer> collection) throws CommandSyntaxException {
      boolean flag = custombossevent.setPlayers(collection);
      if (!flag) {
         throw ERROR_NO_PLAYER_CHANGE.create();
      } else {
         if (custombossevent.getPlayers().isEmpty()) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.set.players.success.none", custombossevent.getDisplayName()), true);
         } else {
            commandsourcestack.sendSuccess(
               new TranslatableComponent(
                  "commands.bossbar.set.players.success.some",
                  custombossevent.getDisplayName(),
                  collection.size(),
                  ComponentUtils.formatList(collection, Player::getDisplayName)
               ),
               true
            );
         }

         return custombossevent.getPlayers().size();
      }
   }

   private static int listBars(CommandSourceStack commandsourcestack) {
      Collection<CustomBossEvent> collection = commandsourcestack.getServer().getCustomBossEvents().getEvents();
      if (collection.isEmpty()) {
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.list.bars.none"), false);
      } else {
         commandsourcestack.sendSuccess(
            new TranslatableComponent(
               "commands.bossbar.list.bars.some", collection.size(), ComponentUtils.formatList(collection, CustomBossEvent::getDisplayName)
            ),
            false
         );
      }

      return collection.size();
   }

   private static int createBar(CommandSourceStack commandsourcestack, ResourceLocation resourcelocation, Component component) throws CommandSyntaxException {
      CustomBossEvents custombossevents = commandsourcestack.getServer().getCustomBossEvents();
      if (custombossevents.get(resourcelocation) != null) {
         throw ERROR_ALREADY_EXISTS.create(resourcelocation.toString());
      } else {
         CustomBossEvent custombossevent = custombossevents.create(resourcelocation, ComponentUtils.updateForEntity(commandsourcestack, component, null, 0));
         commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.create.success", custombossevent.getDisplayName()), true);
         return custombossevents.getEvents().size();
      }
   }

   private static int removeBar(CommandSourceStack commandsourcestack, CustomBossEvent custombossevent) {
      CustomBossEvents custombossevents = commandsourcestack.getServer().getCustomBossEvents();
      custombossevent.removeAllPlayers();
      custombossevents.remove(custombossevent);
      commandsourcestack.sendSuccess(new TranslatableComponent("commands.bossbar.remove.success", custombossevent.getDisplayName()), true);
      return custombossevents.getEvents().size();
   }

   public static CustomBossEvent getBossBar(CommandContext<CommandSourceStack> commandcontext) throws CommandSyntaxException {
      ResourceLocation resourcelocation = ResourceLocationArgument.getId(commandcontext, "id");
      CustomBossEvent custombossevent = commandcontext.getSource().getServer().getCustomBossEvents().get(resourcelocation);
      if (custombossevent == null) {
         throw ERROR_DOESNT_EXIST.create(resourcelocation.toString());
      } else {
         return custombossevent;
      }
   }
}
