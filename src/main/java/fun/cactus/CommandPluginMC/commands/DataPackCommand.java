package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Lists;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.commands.ReloadCommand;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

public class DataPackCommand {
    private static final DynamicCommandExceptionType ERROR_UNKNOWN_PACK = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.datapack.unknown", object)
    );
    private static final DynamicCommandExceptionType ERROR_PACK_ALREADY_ENABLED = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.datapack.enable.failed", object)
    );
    private static final DynamicCommandExceptionType ERROR_PACK_ALREADY_DISABLED = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.datapack.disable.failed", object)
    );
    private static final SuggestionProvider<CommandSourceStack> SELECTED_PACKS = (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggest(
            commandcontext.getSource().getServer().getPackRepository().getSelectedIds().stream().map(StringArgumentType::escapeIfRequired), suggestionsbuilder
    );
    private static final SuggestionProvider<CommandSourceStack> UNSELECTED_PACKS = (commandcontext, suggestionsbuilder) -> {
        PackRepository packrepository = commandcontext.getSource().getServer().getPackRepository();
        Collection<String> collection = packrepository.getSelectedIds();
        return SharedSuggestionProvider.suggest(
                packrepository.getAvailableIds().stream().filter(s -> !collection.contains(s)).map(StringArgumentType::escapeIfRequired), suggestionsbuilder
        );
    };

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(
                Commands.literal("datapack")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(
                                Commands.literal("enable")
                                        .then(
                                                Commands.argument("name", StringArgumentType.string())
                                                        .suggests(UNSELECTED_PACKS)
                                                        .executes(
                                                                commandcontext -> enablePack(
                                                                        commandcontext.getSource(),
                                                                        getPack(commandcontext, "name", true),
                                                                        (list, pack) -> pack.getDefaultPosition().insert(list, pack, pack1 -> pack1, false)
                                                                )
                                                        )
                                                        .then(
                                                                Commands.literal("after")
                                                                        .then(
                                                                                Commands.argument("existing", StringArgumentType.string())
                                                                                        .suggests(SELECTED_PACKS)
                                                                                        .executes(
                                                                                                commandcontext -> enablePack(
                                                                                                        commandcontext.getSource(),
                                                                                                        getPack(commandcontext, "name", true),
                                                                                                        (list, pack) -> list.add(list.indexOf(getPack(commandcontext, "existing", false)) + 1, pack)
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("before")
                                                                        .then(
                                                                                Commands.argument("existing", StringArgumentType.string())
                                                                                        .suggests(SELECTED_PACKS)
                                                                                        .executes(
                                                                                                commandcontext -> enablePack(
                                                                                                        commandcontext.getSource(),
                                                                                                        getPack(commandcontext, "name", true),
                                                                                                        (list, pack) -> list.add(list.indexOf(getPack(commandcontext, "existing", false)), pack)
                                                                                                )
                                                                                        )
                                                                        )
                                                        )
                                                        .then(
                                                                Commands.literal("last")
                                                                        .executes(commandcontext -> enablePack(commandcontext.getSource(), getPack(commandcontext, "name", true), List::add))
                                                        )
                                                        .then(
                                                                Commands.literal("first")
                                                                        .executes(
                                                                                commandcontext -> enablePack(
                                                                                        commandcontext.getSource(), getPack(commandcontext, "name", true), (list, pack) -> list.add(0, pack)
                                                                                )
                                                                        )
                                                        )
                                        )
                        )
                        .then(
                                Commands.literal("disable")
                                        .then(
                                                Commands.argument("name", StringArgumentType.string())
                                                        .suggests(SELECTED_PACKS)
                                                        .executes(commandcontext -> disablePack(commandcontext.getSource(), getPack(commandcontext, "name", false)))
                                        )
                        )
                        .then(
                                Commands.literal("list")
                                        .executes(commandcontext -> listPacks(commandcontext.getSource()))
                                        .then(Commands.literal("available").executes(commandcontext -> listAvailablePacks(commandcontext.getSource())))
                                        .then(Commands.literal("enabled").executes(commandcontext -> listEnabledPacks(commandcontext.getSource())))
                        )
        );
    }

    private static int enablePack(CommandSourceStack commandsourcestack, Pack pack, Inserter datapackcommand$inserter) throws CommandSyntaxException {
        PackRepository packrepository = commandsourcestack.getServer().getPackRepository();
        List<Pack> list = Lists.newArrayList(packrepository.getSelectedPacks());
        datapackcommand$inserter.apply(list, pack);
        commandsourcestack.sendSuccess(new TranslatableComponent("commands.datapack.modify.enable", pack.getChatLink(true)), true);
        ReloadCommand.reloadPacks(list.stream().map(Pack::getId).collect(Collectors.toList()), commandsourcestack);
        return list.size();
    }

    private static int disablePack(CommandSourceStack commandsourcestack, Pack pack) {
        PackRepository packrepository = commandsourcestack.getServer().getPackRepository();
        List<Pack> list = Lists.newArrayList(packrepository.getSelectedPacks());
        list.remove(pack);
        commandsourcestack.sendSuccess(new TranslatableComponent("commands.datapack.modify.disable", pack.getChatLink(true)), true);
        ReloadCommand.reloadPacks(list.stream().map(Pack::getId).collect(Collectors.toList()), commandsourcestack);
        return list.size();
    }

    private static int listPacks(CommandSourceStack commandsourcestack) {
        return listEnabledPacks(commandsourcestack) + listAvailablePacks(commandsourcestack);
    }

    private static int listAvailablePacks(CommandSourceStack commandsourcestack) {
        PackRepository packrepository = commandsourcestack.getServer().getPackRepository();
        packrepository.reload();
        Collection<Pack> collection = packrepository.getSelectedPacks();
        Collection<Pack> collection1 = packrepository.getAvailablePacks();
        List<Pack> list = collection1.stream().filter(pack -> !collection.contains(pack)).collect(Collectors.toList());
        if (list.isEmpty()) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.datapack.list.available.none"), false);
        } else {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent("commands.datapack.list.available.success", list.size(), ComponentUtils.formatList(list, pack -> pack.getChatLink(false))),
                    false
            );
        }

        return list.size();
    }

    private static int listEnabledPacks(CommandSourceStack commandsourcestack) {
        PackRepository packrepository = commandsourcestack.getServer().getPackRepository();
        packrepository.reload();
        Collection<Pack> collection = packrepository.getSelectedPacks();
        if (collection.isEmpty()) {
            commandsourcestack.sendSuccess(new TranslatableComponent("commands.datapack.list.enabled.none"), false);
        } else {
            commandsourcestack.sendSuccess(
                    new TranslatableComponent(
                            "commands.datapack.list.enabled.success", collection.size(), ComponentUtils.formatList(collection, pack -> pack.getChatLink(true))
                    ),
                    false
            );
        }

        return collection.size();
    }

    private static Pack getPack(CommandContext<CommandSourceStack> commandcontext, String s, boolean flag) throws CommandSyntaxException {
        String s1 = StringArgumentType.getString(commandcontext, s);
        PackRepository packrepository = commandcontext.getSource().getServer().getPackRepository();
        Pack pack = packrepository.getPack(s1);
        if (pack == null) {
            throw ERROR_UNKNOWN_PACK.create(s1);
        } else {
            boolean flag1 = packrepository.getSelectedPacks().contains(pack);
            if (flag && flag1) {
                throw ERROR_PACK_ALREADY_ENABLED.create(s1);
            } else if (!flag && !flag1) {
                throw ERROR_PACK_ALREADY_DISABLED.create(s1);
            } else {
                return pack;
            }
        }
    }

    interface Inserter {
        void apply(List<Pack> list, Pack pack) throws CommandSyntaxException;
    }
}
