package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.IpBanList;
import net.minecraft.server.players.IpBanListEntry;

import javax.annotation.Nullable;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class BanIpCommands {
    public static final Pattern IP_ADDRESS_PATTERN = Pattern.compile(
            "^([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])\\.([01]?\\d\\d?|2[0-4]\\d|25[0-5])$"
    );
    private static final SimpleCommandExceptionType ERROR_INVALID_IP = new SimpleCommandExceptionType(new TranslatableComponent("commands.banip.invalid"));
    private static final SimpleCommandExceptionType ERROR_ALREADY_BANNED = new SimpleCommandExceptionType(new TranslatableComponent("commands.banip.failed"));

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(
                Commands.literal("ban-ip")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(3))
                        .then(
                                Commands.argument("target", StringArgumentType.word())
                                        .executes(commandcontext -> banIpOrName(commandcontext.getSource(), StringArgumentType.getString(commandcontext, "target"), null))
                                        .then(
                                                Commands.argument("reason", MessageArgument.message())
                                                        .executes(
                                                                commandcontext -> banIpOrName(
                                                                        commandcontext.getSource(),
                                                                        StringArgumentType.getString(commandcontext, "target"),
                                                                        MessageArgument.getMessage(commandcontext, "reason")
                                                                )
                                                        )
                                        )
                        )
        );
    }

    private static int banIpOrName(CommandSourceStack commandsourcestack, String s, @Nullable Component component) throws CommandSyntaxException {
        Matcher matcher = IP_ADDRESS_PATTERN.matcher(s);
        if (matcher.matches()) {
            return banIp(commandsourcestack, s, component);
        } else {
            ServerPlayer serverplayer = commandsourcestack.getServer().getPlayerList().getPlayerByName(s);
            if (serverplayer != null) {
                return banIp(commandsourcestack, serverplayer.getIpAddress(), component);
            } else {
                throw ERROR_INVALID_IP.create();
            }
        }
    }

    private static int banIp(CommandSourceStack stack, String user, @Nullable Component component) throws CommandSyntaxException {
        IpBanList ipbanlist = stack.getServer().getPlayerList().getIpBans();
        if (ipbanlist.isBanned(user)) {
            throw ERROR_ALREADY_BANNED.create();
        } else {
            List<ServerPlayer> list = stack.getServer().getPlayerList().getPlayersWithAddress(user);
            IpBanListEntry ipbanlistentry = new IpBanListEntry(user, null, stack.getTextName(), null, component == null ? null : component.getString());
            ipbanlist.add(ipbanlistentry);
            stack.sendSuccess(new TranslatableComponent("commands.banip.success", user, ipbanlistentry.getReason()), true);
            if (!list.isEmpty()) {
                stack.sendSuccess(new TranslatableComponent("commands.banip.info", list.size(), EntitySelector.joinNames(list)), true);
            }

            for (ServerPlayer serverplayer : list) {
                serverplayer.connection.disconnect(new TranslatableComponent("multiplayer.disconnect.ip_banned"));
            }

            return list.size();
        }
    }
}
