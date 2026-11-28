package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ColorArgument;
import net.minecraft.commands.arguments.ComponentArgument;
import net.minecraft.commands.arguments.ScoreHolderArgument;
import net.minecraft.commands.arguments.TeamArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.Team;

import java.util.Collection;
import java.util.Collections;

public class TeamCommand {
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_EXISTS = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.add.duplicate")
    );
    private static final DynamicCommandExceptionType ERROR_TEAM_NAME_TOO_LONG = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.team.add.longName", object)
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_EMPTY = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.empty.unchanged")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_NAME = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.name.unchanged")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_COLOR = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.color.unchanged")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_FRIENDLYFIRE_ENABLED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.friendlyfire.alreadyEnabled")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_FRIENDLYFIRE_DISABLED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.friendlyfire.alreadyDisabled")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_FRIENDLYINVISIBLES_ENABLED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.seeFriendlyInvisibles.alreadyEnabled")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_ALREADY_FRIENDLYINVISIBLES_DISABLED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.seeFriendlyInvisibles.alreadyDisabled")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_NAMETAG_VISIBLITY_UNCHANGED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.nametagVisibility.unchanged")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_DEATH_MESSAGE_VISIBLITY_UNCHANGED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.deathMessageVisibility.unchanged")
    );
    private static final SimpleCommandExceptionType ERROR_TEAM_COLLISION_UNCHANGED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.team.option.collisionRule.unchanged")
    );

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(
                Commands.literal("team")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(
                                Commands.literal("list")
                                        .executes(commandcontext -> listTeams(commandcontext.getSource()))
                                        .then(
                                                Commands.argument("team", TeamArgument.team())
                                                        .executes(commandcontext -> listMembers(commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team")))
                                        )
                        )
                        .then(
                                Commands.literal("add")
                                        .then(
                                                Commands.argument("team", StringArgumentType.word())
                                                        .executes(commandcontext -> createTeam(commandcontext.getSource(), StringArgumentType.getString(commandcontext, "team")))
                                                        .then(
                                                                Commands.argument("displayName", ComponentArgument.textComponent())
                                                                        .executes(
                                                                                commandcontext -> createTeam(
                                                                                        commandcontext.getSource(),
                                                                                        StringArgumentType.getString(commandcontext, "team"),
                                                                                        ComponentArgument.getComponent(commandcontext, "displayName")
                                                                                )
                                                                        )
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("remove")
                                        .then(
                                                Commands.argument("team", TeamArgument.team())
                                                        .executes(commandcontext -> deleteTeam(commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team")))
                                        )
                        )
                        .then(
                                Commands.literal("empty")
                                        .then(
                                                Commands.argument("team", TeamArgument.team())
                                                        .executes(commandcontext -> emptyTeam(commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team")))
                                        )
                        )
                        .then(
                                Commands.literal("join")
                                        .then(
                                                Commands.argument("team", TeamArgument.team())
                                                        .executes(
                                                                commandcontext -> joinTeam(
                                                                        commandcontext.getSource(),
                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                        Collections.singleton(commandcontext.getSource().getEntityOrException().getScoreboardName())
                                                                )
                                                        )
                                                        .then(
                                                                Commands.argument("members", ScoreHolderArgument.scoreHolders())
                                                                        .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                                        .executes(
                                                                                commandcontext -> joinTeam(
                                                                                        commandcontext.getSource(),
                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                        ScoreHolderArgument.getNamesWithDefaultWildcard(commandcontext, "members")
                                                                                )
                                                                        )
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("leave")
                                        .then(
                                                Commands.argument("members", ScoreHolderArgument.scoreHolders())
                                                        .suggests(ScoreHolderArgument.SUGGEST_SCORE_HOLDERS)
                                                        .executes(
                                                                commandcontext -> leaveTeam(commandcontext.getSource(), ScoreHolderArgument.getNamesWithDefaultWildcard(commandcontext, "members"))
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("modify")
                                        .then(
                                                Commands.argument("team", TeamArgument.team())
                                                        .then(
                                                                Commands.literal("displayName")
                                                                        .then(
                                                                                Commands.argument("displayName", ComponentArgument.textComponent())
                                                                                        .executes(
                                                                                                commandcontext -> setDisplayName(
                                                                                                        commandcontext.getSource(),
                                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                                        ComponentArgument.getComponent(commandcontext, "displayName")
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("color")
                                                                        .then(
                                                                                Commands.argument("value", ColorArgument.color())
                                                                                        .executes(
                                                                                                commandcontext -> setColor(
                                                                                                        commandcontext.getSource(),
                                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                                        ColorArgument.getColor(commandcontext, "value")
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("friendlyFire")
                                                                        .then(
                                                                                Commands.argument("allowed", BoolArgumentType.bool())
                                                                                        .executes(
                                                                                                commandcontext -> setFriendlyFire(
                                                                                                        commandcontext.getSource(),
                                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                                        BoolArgumentType.getBool(commandcontext, "allowed")
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("seeFriendlyInvisibles")
                                                                        .then(
                                                                                Commands.argument("allowed", BoolArgumentType.bool())
                                                                                        .executes(
                                                                                                commandcontext -> setFriendlySight(
                                                                                                        commandcontext.getSource(),
                                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                                        BoolArgumentType.getBool(commandcontext, "allowed")
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("nametagVisibility")
                                                                        .then(
                                                                                Commands.literal("never")
                                                                                        .executes(
                                                                                                commandcontext -> setNametagVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.NEVER
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("hideForOtherTeams")
                                                                                        .executes(
                                                                                                commandcontext -> setNametagVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.HIDE_FOR_OTHER_TEAMS
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("hideForOwnTeam")
                                                                                        .executes(
                                                                                                commandcontext -> setNametagVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.HIDE_FOR_OWN_TEAM
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("always")
                                                                                        .executes(
                                                                                                commandcontext -> setNametagVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.ALWAYS
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("deathMessageVisibility")
                                                                        .then(
                                                                                Commands.literal("never")
                                                                                        .executes(
                                                                                                commandcontext -> setDeathMessageVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.NEVER
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("hideForOtherTeams")
                                                                                        .executes(
                                                                                                commandcontext -> setDeathMessageVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.HIDE_FOR_OTHER_TEAMS
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("hideForOwnTeam")
                                                                                        .executes(
                                                                                                commandcontext -> setDeathMessageVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.HIDE_FOR_OWN_TEAM
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("always")
                                                                                        .executes(
                                                                                                commandcontext -> setDeathMessageVisibility(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.Visibility.ALWAYS
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("collisionRule")
                                                                        .then(
                                                                                Commands.literal("never")
                                                                                        .executes(
                                                                                                commandcontext -> setCollision(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.CollisionRule.NEVER
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("pushOwnTeam")
                                                                                        .executes(
                                                                                                commandcontext -> setCollision(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.CollisionRule.PUSH_OWN_TEAM
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("pushOtherTeams")
                                                                                        .executes(
                                                                                                commandcontext -> setCollision(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.CollisionRule.PUSH_OTHER_TEAMS
                                                                                                )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("always")
                                                                                        .executes(
                                                                                                commandcontext -> setCollision(
                                                                                                        commandcontext.getSource(), TeamArgument.getTeam(commandcontext, "team"), Team.CollisionRule.ALWAYS
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("prefix")
                                                                        .then(
                                                                                Commands.argument("prefix", ComponentArgument.textComponent())
                                                                                        .executes(
                                                                                                commandcontext -> setPrefix(
                                                                                                        commandcontext.getSource(),
                                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                                        ComponentArgument.getComponent(commandcontext, "prefix")
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("suffix")
                                                                        .then(
                                                                                Commands.argument("suffix", ComponentArgument.textComponent())
                                                                                        .executes(
                                                                                                commandcontext -> setSuffix(
                                                                                                        commandcontext.getSource(),
                                                                                                        TeamArgument.getTeam(commandcontext, "team"),
                                                                                                        ComponentArgument.getComponent(commandcontext, "suffix")
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                        )
                        )
        );
    }

    private static int leaveTeam(CommandSourceStack commandsourcestack, Collection<String> collection) {
        Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();

        for (String s : collection) {
            scoreboard.removePlayerFromTeam(s);
        }

        if (collection.size() == 1) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.leave.success.single", collection.iterator().next()), true);
        } else {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.leave.success.multiple", collection.size()), true);
        }

        return collection.size();
    }

    private static int joinTeam(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Collection<String> collection) {
        Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();

        for (String s : collection) {
            scoreboard.addPlayerToTeam(s, playerteam);
        }

        if (collection.size() == 1) {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.join.success.single", collection.iterator().next(), playerteam.getFormattedDisplayName()), true
            );
        } else {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.join.success.multiple", collection.size(), playerteam.getFormattedDisplayName()), true
            );
        }

        return collection.size();
    }

    private static int setNametagVisibility(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Team.Visibility team$visibility) throws CommandSyntaxException {
        if (playerteam.getNameTagVisibility() == team$visibility) {
            throw ERROR_TEAM_NAMETAG_VISIBLITY_UNCHANGED.create();
        } else {
            playerteam.setNameTagVisibility(team$visibility);
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.option.nametagVisibility.success", playerteam.getFormattedDisplayName(), team$visibility.getDisplayName()),
                    true
            );
            return 0;
        }
    }

    private static int setDeathMessageVisibility(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Team.Visibility team$visibility) throws CommandSyntaxException {
        if (playerteam.getDeathMessageVisibility() == team$visibility) {
            throw ERROR_TEAM_DEATH_MESSAGE_VISIBLITY_UNCHANGED.create();
        } else {
            playerteam.setDeathMessageVisibility(team$visibility);
            commandsourcestack.sendSuccess(
                    new TranslatableComponent(
                            "commands.team.option.deathMessageVisibility.success", playerteam.getFormattedDisplayName(), team$visibility.getDisplayName()
                    ),
                    true
            );
            return 0;
        }
    }

    private static int setCollision(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Team.CollisionRule team$collisionrule) throws CommandSyntaxException {
        if (playerteam.getCollisionRule() == team$collisionrule) {
            throw ERROR_TEAM_COLLISION_UNCHANGED.create();
        } else {
            playerteam.setCollisionRule(team$collisionrule);
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.option.collisionRule.success", playerteam.getFormattedDisplayName(), team$collisionrule.getDisplayName()),
                    true
            );
            return 0;
        }
    }

    private static int setFriendlySight(CommandSourceStack commandsourcestack, PlayerTeam playerteam, boolean flag) throws CommandSyntaxException {
        if (playerteam.canSeeFriendlyInvisibles() == flag) {
            if (flag) {
                throw ERROR_TEAM_ALREADY_FRIENDLYINVISIBLES_ENABLED.create();
            } else {
                throw ERROR_TEAM_ALREADY_FRIENDLYINVISIBLES_DISABLED.create();
            }
        } else {
            playerteam.setSeeFriendlyInvisibles(flag);
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.option.seeFriendlyInvisibles." + (flag ? "enabled" : "disabled"), playerteam.getFormattedDisplayName()),
                    true
            );
            return 0;
        }
    }

    private static int setFriendlyFire(CommandSourceStack commandsourcestack, PlayerTeam playerteam, boolean flag) throws CommandSyntaxException {
        if (playerteam.isAllowFriendlyFire() == flag) {
            if (flag) {
                throw ERROR_TEAM_ALREADY_FRIENDLYFIRE_ENABLED.create();
            } else {
                throw ERROR_TEAM_ALREADY_FRIENDLYFIRE_DISABLED.create();
            }
        } else {
            playerteam.setAllowFriendlyFire(flag);
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.option.friendlyfire." + (flag ? "enabled" : "disabled"), playerteam.getFormattedDisplayName()), true
            );
            return 0;
        }
    }

    private static int setDisplayName(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Component component) throws CommandSyntaxException {
        if (playerteam.getDisplayName().equals(component)) {
            throw ERROR_TEAM_ALREADY_NAME.create();
        } else {
            playerteam.setDisplayName(component);
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.option.name.success", playerteam.getFormattedDisplayName()), true);
            return 0;
        }
    }

    private static int setColor(CommandSourceStack commandsourcestack, PlayerTeam playerteam, ChatFormatting chatformatting) throws CommandSyntaxException {
        if (playerteam.getColor() == chatformatting) {
            throw ERROR_TEAM_ALREADY_COLOR.create();
        } else {
            playerteam.setColor(chatformatting);
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.team.option.color.success", playerteam.getFormattedDisplayName(), chatformatting.getName()), true
            );
            return 0;
        }
    }

    private static int emptyTeam(CommandSourceStack commandsourcestack, PlayerTeam playerteam) throws CommandSyntaxException {
        Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();
        Collection<String> collection = Lists.newArrayList(playerteam.getPlayers());
        if (collection.isEmpty()) {
            throw ERROR_TEAM_ALREADY_EMPTY.create();
        } else {
            for (String s : collection) {
                scoreboard.removePlayerFromTeam(s, playerteam);
            }

            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.empty.success", collection.size(), playerteam.getFormattedDisplayName()), true);
            return collection.size();
        }
    }

    private static int deleteTeam(CommandSourceStack commandsourcestack, PlayerTeam playerteam) {
        Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();
        scoreboard.removePlayerTeam(playerteam);
        commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.remove.success", playerteam.getFormattedDisplayName()), true);
        return scoreboard.getPlayerTeams().size();
    }

    private static int createTeam(CommandSourceStack commandsourcestack, String s) throws CommandSyntaxException {
        return createTeam(commandsourcestack, s, new TextComponent(s));
    }

    private static int createTeam(CommandSourceStack commandsourcestack, String s, Component component) throws CommandSyntaxException {
        Scoreboard scoreboard = commandsourcestack.getServer().getScoreboard();
        if (scoreboard.getPlayerTeam(s) != null) {
            throw ERROR_TEAM_ALREADY_EXISTS.create();
        } else if (s.length() > 16) {
            throw ERROR_TEAM_NAME_TOO_LONG.create(16);
        } else {
            PlayerTeam playerteam = scoreboard.addPlayerTeam(s);
            playerteam.setDisplayName(component);
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.add.success", playerteam.getFormattedDisplayName()), true);
            return scoreboard.getPlayerTeams().size();
        }
    }

    private static int listMembers(CommandSourceStack commandsourcestack, PlayerTeam playerteam) {
        Collection<String> collection = playerteam.getPlayers();
        if (collection.isEmpty()) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.list.members.empty", playerteam.getFormattedDisplayName()), false);
        } else {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent(
                            "commands.team.list.members.success", playerteam.getFormattedDisplayName(), collection.size(), ComponentUtils.formatList(collection)
                    ),
                    false
            );
        }

        return collection.size();
    }

    private static int listTeams(CommandSourceStack commandsourcestack) {
        Collection<PlayerTeam> collection = commandsourcestack.getServer().getScoreboard().getPlayerTeams();
        if (collection.isEmpty()) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.list.teams.empty"), false);
        } else {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent(
                            "commands.team.list.teams.success", collection.size(), ComponentUtils.formatList(collection, PlayerTeam::getFormattedDisplayName)
                    ),
                    false
            );
        }

        return collection.size();
    }

    private static int setPrefix(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Component component) {
        playerteam.setPlayerPrefix(component);
        commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.option.prefix.success", component), false);
        return 1;
    }

    private static int setSuffix(CommandSourceStack commandsourcestack, PlayerTeam playerteam, Component component) {
        playerteam.setPlayerSuffix(component);
        commandsourcestack.sendSuccess(new TranslatableComponent("commands.team.option.suffix.success", component), false);
        return 1;
    }
}
