package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.commands.CommandRuntimeException;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;

import java.util.Collection;
import java.util.List;

public class AdvancementCommands {
    private static final SuggestionProvider<CommandSourceStack> SUGGEST_ADVANCEMENTS = (commandcontext, suggestionsbuilder) -> {
        Collection<Advancement> collection = commandcontext.getSource().getServer().getAdvancements().getAllAdvancements();
        return SharedSuggestionProvider.suggestResource(collection.stream().map(Advancement::getId), suggestionsbuilder);
    };

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(
                Commands.literal("advancement")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(
                                Commands.literal("grant")
                                        .then(
                                                Commands.argument("targets", EntityArgument.players())
                                                        .then(
                                                                Commands.literal("only")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.GRANT,
                                                                                                        getAdvancements(ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.ONLY)
                                                                                                )
                                                                                        )
                                                                                        .then(
                                                                                                Commands.argument("criterion", StringArgumentType.greedyString())
                                                                                                        .suggests(
                                                                                                                (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggest(
                                                                                                                        ResourceLocationArgument.getAdvancement(commandcontext, "advancement").getCriteria().keySet(),
                                                                                                                        suggestionsbuilder
                                                                                                                )
                                                                                                        )
                                                                                                        .executes(
                                                                                                                commandcontext -> performCriterion(
                                                                                                                        commandcontext.getSource(),
                                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                                        Action.GRANT,
                                                                                                                        ResourceLocationArgument.getAdvancement(commandcontext, "advancement"),
                                                                                                                        StringArgumentType.getString(commandcontext, "criterion")
                                                                                                                )
                                                                                                        )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("from")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.GRANT,
                                                                                                        getAdvancements(ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.FROM)
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("until")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.GRANT,
                                                                                                        getAdvancements(
                                                                                                                ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.UNTIL
                                                                                                        )
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("through")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.GRANT,
                                                                                                        getAdvancements(
                                                                                                                ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.THROUGH
                                                                                                        )
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("everything")
                                                                        .executes(
                                                                                commandcontext -> perform(
                                                                                        commandcontext.getSource(),
                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                        Action.GRANT,
                                                                                        commandcontext.getSource().getServer().getAdvancements().getAllAdvancements()
                                                                                )
                                                                        )
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("revoke")
                                        .then(
                                                Commands.argument("targets", EntityArgument.players())
                                                        .then(
                                                                Commands.literal("only")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.REVOKE,
                                                                                                        getAdvancements(ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.ONLY)
                                                                                                )
                                                                                        )
                                                                                        .then(
                                                                                                Commands.argument("criterion", StringArgumentType.greedyString())
                                                                                                        .suggests(
                                                                                                                (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggest(
                                                                                                                        ResourceLocationArgument.getAdvancement(commandcontext, "advancement").getCriteria().keySet(),
                                                                                                                        suggestionsbuilder
                                                                                                                )
                                                                                                        )
                                                                                                        .executes(
                                                                                                                commandcontext -> performCriterion(
                                                                                                                        commandcontext.getSource(),
                                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                                        Action.REVOKE,
                                                                                                                        ResourceLocationArgument.getAdvancement(commandcontext, "advancement"),
                                                                                                                        StringArgumentType.getString(commandcontext, "criterion")
                                                                                                                )
                                                                                                        )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("from")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.REVOKE,
                                                                                                        getAdvancements(ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.FROM)
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("until")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.REVOKE,
                                                                                                        getAdvancements(
                                                                                                                ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.UNTIL
                                                                                                        )
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("through")
                                                                        .then(
                                                                                Commands.argument("advancement", ResourceLocationArgument.id())
                                                                                        .suggests(SUGGEST_ADVANCEMENTS)
                                                                                        .executes(
                                                                                                commandcontext -> perform(
                                                                                                        commandcontext.getSource(),
                                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                        Action.REVOKE,
                                                                                                        getAdvancements(
                                                                                                                ResourceLocationArgument.getAdvancement(commandcontext, "advancement"), Mode.THROUGH
                                                                                                        )
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("everything")
                                                                        .executes(
                                                                                commandcontext -> perform(
                                                                                        commandcontext.getSource(),
                                                                                        EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                        Action.REVOKE,
                                                                                        commandcontext.getSource().getServer().getAdvancements().getAllAdvancements()
                                                                                )
                                                                        )
                                                        )
                                        )
                        )
        );
    }

    private static int perform(
            CommandSourceStack commandsourcestack,
            Collection<ServerPlayer> collection,
            Action advancementcommands$action,
            Collection<Advancement> collection1
    ) {
        int i = 0;

        for (ServerPlayer serverplayer : collection) {
            i += advancementcommands$action.perform(serverplayer, collection1);
        }

        if (i == 0) {
            if (collection1.size() == 1) {
                if (collection.size() == 1) {
                    throw new CommandRuntimeException(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".one.to.one.failure",
                                    collection1.iterator().next().getChatComponent(),
                                    collection.iterator().next().getDisplayName()
                            )
                    );
                } else {
                    throw new CommandRuntimeException(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".one.to.many.failure", collection1.iterator().next().getChatComponent(), collection.size()
                            )
                    );
                }
            } else if (collection.size() == 1) {
                throw new CommandRuntimeException(
                        new TranslatableComponent(
                                advancementcommands$action.getKey() + ".many.to.one.failure", collection1.size(), collection.iterator().next().getDisplayName()
                        )
                );
            } else {
                throw new CommandRuntimeException(
                        new TranslatableComponent(advancementcommands$action.getKey() + ".many.to.many.failure", collection1.size(), collection.size())
                );
            }
        } else {
            if (collection1.size() == 1) {
                if (collection.size() == 1) {
                    commandsourcestack.sendSuccess(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".one.to.one.success",
                                    collection1.iterator().next().getChatComponent(),
                                    collection.iterator().next().getDisplayName()
                            ),
                            true
                    );
                } else {
                    commandsourcestack.sendSuccess(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".one.to.many.success", collection1.iterator().next().getChatComponent(), collection.size()
                            ),
                            true
                    );
                }
            } else if (collection.size() == 1) {
                commandsourcestack.sendSuccess(
                        new TranslatableComponent(
                                advancementcommands$action.getKey() + ".many.to.one.success", collection1.size(), collection.iterator().next().getDisplayName()
                        ),
                        true
                );
            } else {
                commandsourcestack.sendSuccess(
                        new TranslatableComponent(advancementcommands$action.getKey() + ".many.to.many.success", collection1.size(), collection.size()), true
                );
            }

            return i;
        }
    }

    private static int performCriterion(
            CommandSourceStack commandsourcestack,
            Collection<ServerPlayer> collection,
            Action advancementcommands$action,
            Advancement advancement,
            String s
    ) {
        int i = 0;
        if (!advancement.getCriteria().containsKey(s)) {
            throw new CommandRuntimeException(new TranslatableComponent("commands.advancement.criterionNotFound", advancement.getChatComponent(), s));
        } else {
            for (ServerPlayer serverplayer : collection) {
                if (advancementcommands$action.performCriterion(serverplayer, advancement, s)) {
                    i++;
                }
            }

            if (i == 0) {
                if (collection.size() == 1) {
                    throw new CommandRuntimeException(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".criterion.to.one.failure",
                                    s,
                                    advancement.getChatComponent(),
                                    collection.iterator().next().getDisplayName()
                            )
                    );
                } else {
                    throw new CommandRuntimeException(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".criterion.to.many.failure", s, advancement.getChatComponent(), collection.size()
                            )
                    );
                }
            } else {
                if (collection.size() == 1) {
                    commandsourcestack.sendSuccess(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".criterion.to.one.success",
                                    s,
                                    advancement.getChatComponent(),
                                    collection.iterator().next().getDisplayName()
                            ),
                            true
                    );
                } else {
                    commandsourcestack.sendSuccess(
                            new TranslatableComponent(
                                    advancementcommands$action.getKey() + ".criterion.to.many.success", s, advancement.getChatComponent(), collection.size()
                            ),
                            true
                    );
                }

                return i;
            }
        }
    }

    private static List<Advancement> getAdvancements(Advancement advancement, Mode advancementcommands$mode) {
        List<Advancement> list = Lists.newArrayList();
        if (advancementcommands$mode.parents) {
            for (Advancement advancement1 = advancement.getParent(); advancement1 != null; advancement1 = advancement1.getParent()) {
                list.add(advancement1);
            }
        }

        list.add(advancement);
        if (advancementcommands$mode.children) {
            addChildren(advancement, list);
        }

        return list;
    }

    private static void addChildren(Advancement advancement, List<Advancement> list) {
        for (Advancement advancement1 : advancement.getChildren()) {
            list.add(advancement1);
            addChildren(advancement1, list);
        }
    }

    static enum Action {
        GRANT("grant") {
            @Override
            protected boolean perform(ServerPlayer serverplayer, Advancement advancement) {
                AdvancementProgress advancementprogress = serverplayer.getAdvancements().getOrStartProgress(advancement);
                if (advancementprogress.isDone()) {
                    return false;
                } else {
                    for (String s : advancementprogress.getRemainingCriteria()) {
                        serverplayer.getAdvancements().award(advancement, s);
                    }

                    return true;
                }
            }

            @Override
            protected boolean performCriterion(ServerPlayer serverplayer, Advancement advancement, String s) {
                return serverplayer.getAdvancements().award(advancement, s);
            }
        },
        REVOKE("revoke") {
            @Override
            protected boolean perform(ServerPlayer serverplayer, Advancement advancement) {
                AdvancementProgress advancementprogress = serverplayer.getAdvancements().getOrStartProgress(advancement);
                if (!advancementprogress.hasProgress()) {
                    return false;
                } else {
                    for (String s : advancementprogress.getCompletedCriteria()) {
                        serverplayer.getAdvancements().revoke(advancement, s);
                    }

                    return true;
                }
            }

            @Override
            protected boolean performCriterion(ServerPlayer serverplayer, Advancement advancement, String s) {
                return serverplayer.getAdvancements().revoke(advancement, s);
            }
        };

        private final String key;

        Action(String key) {
            this.key = "commands.advancement." + key;
        }

        public int perform(ServerPlayer serverplayer, Iterable<Advancement> iterable) {
            int i = 0;

            for (Advancement advancement : iterable) {
                if (this.perform(serverplayer, advancement)) {
                    i++;
                }
            }

            return i;
        }

        protected abstract boolean perform(ServerPlayer serverplayer, Advancement advancement);

        protected abstract boolean performCriterion(ServerPlayer serverplayer, Advancement advancement, String s);

        protected String getKey() {
            return this.key;
        }
    }

    enum Mode {
        ONLY(false, false),
        THROUGH(true, true),
        FROM(false, true),
        UNTIL(true, false),
        EVERYTHING(true, true);

        private final boolean parents;
        private final boolean children;

        Mode(boolean parents, boolean children) {
            this.parents = parents;
            this.children = children;
        }
    }
}
