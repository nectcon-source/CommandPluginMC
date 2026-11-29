package fun.cactus.CommandPluginMC.commands.data;

import com.google.common.collect.ImmutableList;
import com.google.common.collect.Iterables;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.CompoundTagArgument;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.commands.arguments.NbtTagArgument;
import net.minecraft.nbt.*;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.util.Mth;

import java.util.Collection;
import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

public class DataCommands {
    private static final SimpleCommandExceptionType ERROR_MERGE_UNCHANGED = new SimpleCommandExceptionType(
            new TranslatableComponent("commands.data.merge.failed")
    );
    private static final DynamicCommandExceptionType ERROR_GET_NOT_NUMBER = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.data.get.invalid", object)
    );
    private static final DynamicCommandExceptionType ERROR_GET_NON_EXISTENT = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.data.get.unknown", object)
    );
    private static final SimpleCommandExceptionType ERROR_MULTIPLE_TAGS = new SimpleCommandExceptionType(new TranslatableComponent("commands.data.get.multiple"));
    private static final DynamicCommandExceptionType ERROR_EXPECTED_LIST = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.data.modify.expected_list", object)
    );
    private static final DynamicCommandExceptionType ERROR_EXPECTED_OBJECT = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.data.modify.expected_object", object)
    );
    private static final DynamicCommandExceptionType ERROR_INVALID_INDEX = new DynamicCommandExceptionType(
            object -> new TranslatableComponent("commands.data.modify.invalid_index", object)
    );
    public static final List<Function<String, DataCommands.DataProvider>> ALL_PROVIDERS = ImmutableList.of(
            EntityDataAccessor.PROVIDER, BlockDataAccessor.PROVIDER, StorageDataAccessor.PROVIDER
    );
    public static final List<DataCommands.DataProvider> TARGET_PROVIDERS = ALL_PROVIDERS.stream()
            .map(function -> function.apply("target"))
            .collect(ImmutableList.toImmutableList());
    public static final List<DataCommands.DataProvider> SOURCE_PROVIDERS = ALL_PROVIDERS.stream()
            .map(function -> function.apply("source"))
            .collect(ImmutableList.toImmutableList());

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("data").requires(commandsourcestack -> commandsourcestack.hasPermission(2));

        for (DataCommands.DataProvider datacommands$dataprovider : TARGET_PROVIDERS) {
            literalargumentbuilder.then(
                            datacommands$dataprovider.wrap(
                                    Commands.literal("merge"),
                                    argumentbuilder -> argumentbuilder.then(
                                            Commands.argument("nbt", CompoundTagArgument.compoundTag())
                                                    .executes(
                                                            commandcontext -> mergeData(
                                                                    commandcontext.getSource(),
                                                                    datacommands$dataprovider.access(commandcontext),
                                                                    CompoundTagArgument.getCompoundTag(commandcontext, "nbt")
                                                            )
                                                    )
                                    )
                            )
                    )
                    .then(
                            datacommands$dataprovider.wrap(
                                    Commands.literal("get"),
                                    argumentbuilder -> argumentbuilder.executes(
                                                    commandcontext -> getData(commandcontext.getSource(), datacommands$dataprovider.access(commandcontext))
                                            )
                                            .then(
                                                    Commands.argument("path", NbtPathArgument.nbtPath())
                                                            .executes(
                                                                    commandcontext -> getData(
                                                                            commandcontext.getSource(), datacommands$dataprovider.access(commandcontext), NbtPathArgument.getPath(commandcontext, "path")
                                                                    )
                                                            )
                                                            .then(
                                                                    Commands.argument("scale", DoubleArgumentType.doubleArg())
                                                                            .executes(
                                                                                    commandcontext -> getNumeric(
                                                                                            commandcontext.getSource(),
                                                                                            datacommands$dataprovider.access(commandcontext),
                                                                                            NbtPathArgument.getPath(commandcontext, "path"),
                                                                                            DoubleArgumentType.getDouble(commandcontext, "scale")
                                                                                    )
                                                                            )
                                                            )
                                            )
                            )
                    )
                    .then(
                            datacommands$dataprovider.wrap(
                                    Commands.literal("remove"),
                                    argumentbuilder -> argumentbuilder.then(
                                            Commands.argument("path", NbtPathArgument.nbtPath())
                                                    .executes(
                                                            commandcontext -> removeData(
                                                                    commandcontext.getSource(), datacommands$dataprovider.access(commandcontext), NbtPathArgument.getPath(commandcontext, "path")
                                                            )
                                                    )
                                    )
                            )
                    )
                    .then(
                            decorateModification(
                                    (argumentbuilder, decorator) -> argumentbuilder.then(
                                                    Commands.literal("insert")
                                                            .then(
                                                                    Commands.argument("index", IntegerArgumentType.integer())
                                                                            .then(decorator.create((commandcontext, compoundtag, nbtpathargument$nbtpath, list) -> {
                                                                                int i = IntegerArgumentType.getInteger(commandcontext, "index");
                                                                                return insertAtIndex(i, compoundtag, nbtpathargument$nbtpath, list);
                                                                            }))
                                                            )
                                            )
                                            .then(
                                                    Commands.literal("prepend")
                                                            .then(
                                                                    decorator.create(
                                                                            (commandcontext, compoundtag, nbtpathargument$nbtpath, list) -> insertAtIndex(0, compoundtag, nbtpathargument$nbtpath, list)
                                                                    )
                                                            )
                                            )
                                            .then(
                                                    Commands.literal("append")
                                                            .then(
                                                                    decorator.create(
                                                                            (commandcontext, compoundtag, nbtpathargument$nbtpath, list) -> insertAtIndex(-1, compoundtag, nbtpathargument$nbtpath, list)
                                                                    )
                                                            )
                                            )
                                            .then(
                                                    Commands.literal("set")
                                                            .then(
                                                                    decorator.create(
                                                                            (commandcontext, compoundtag, nbtpathargument$nbtpath, list) -> nbtpathargument$nbtpath.set(
                                                                                    compoundtag, Iterables.getLast(list)::copy
                                                                            )
                                                                    )
                                                            )
                                            )
                                            .then(
                                                    Commands.literal("merge")
                                                            .then(decorator.create((commandcontext, compoundtag, nbtpathargument$nbtpath, list) -> {
                                                                Collection<Tag> collection = nbtpathargument$nbtpath.getOrCreate(compoundtag, CompoundTag::new);
                                                                int i = 0;

                                                                for (Tag tag : collection) {
                                                                    if (!(tag instanceof CompoundTag)) {
                                                                        throw ERROR_EXPECTED_OBJECT.create(tag);
                                                                    }

                                                                    CompoundTag compoundtag1 = (CompoundTag) tag;
                                                                    CompoundTag compoundtag2 = compoundtag1.copy();

                                                                    for (Tag tag1 : list) {
                                                                        if (!(tag1 instanceof CompoundTag)) {
                                                                            throw ERROR_EXPECTED_OBJECT.create(tag1);
                                                                        }

                                                                        compoundtag1.merge((CompoundTag) tag1);
                                                                    }

                                                                    i += compoundtag2.equals(compoundtag1) ? 0 : 1;
                                                                }

                                                                return i;
                                                            }))
                                            )
                            )
                    );
        }

        commanddispatcher.register(literalargumentbuilder);
    }

    private static int insertAtIndex(int i, CompoundTag compoundtag, NbtPathArgument.NbtPath nbtpathargument$nbtpath, List<Tag> list) throws CommandSyntaxException {
        Collection<Tag> collection = nbtpathargument$nbtpath.getOrCreate(compoundtag, ListTag::new);
        int j = 0;

        for (Tag tag : collection) {
            if (!(tag instanceof CollectionTag)) {
                throw ERROR_EXPECTED_LIST.create(tag);
            }

            boolean flag = false;
            CollectionTag<?> collectiontag = (CollectionTag<?>) tag;
            int k = i < 0 ? collectiontag.size() + i + 1 : i;

            for (Tag tag1 : list) {
                try {
                    if (collectiontag.addTag(k, tag1.copy())) {
                        k++;
                        flag = true;
                    }
                } catch (IndexOutOfBoundsException indexoutofboundsexception) {
                    throw ERROR_INVALID_INDEX.create(k);
                }
            }

            j += flag ? 1 : 0;
        }

        return j;
    }

    private static ArgumentBuilder<CommandSourceStack, ?> decorateModification(
            BiConsumer<ArgumentBuilder<CommandSourceStack, ?>, DataCommands.DataManipulatorDecorator> biconsumer
    ) {
        LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("modify");

        for (DataCommands.DataProvider datacommands$dataprovider : TARGET_PROVIDERS) {
            datacommands$dataprovider.wrap(
                    literalargumentbuilder,
                    argumentbuilder -> {
                        ArgumentBuilder<CommandSourceStack, RequiredArgumentBuilder<CommandSourceStack, NbtPathArgument.NbtPath>> argumentbuilder1 = Commands.argument("targetPath", NbtPathArgument.nbtPath());

                        for (DataCommands.DataProvider datacommands$dataprovider2 : SOURCE_PROVIDERS) {
                            biconsumer.accept(
                                    argumentbuilder1,
                                    datacommands$datamanipulator -> datacommands$dataprovider2.wrap(
                                            Commands.literal("from"), argumentbuilder2 -> argumentbuilder2.executes(commandcontext -> {
                                                List<Tag> list = Collections.singletonList(datacommands$dataprovider2.access(commandcontext).getData());
                                                return manipulateData(commandcontext, datacommands$dataprovider, datacommands$datamanipulator, list);
                                            }).then(Commands.argument("sourcePath", NbtPathArgument.nbtPath()).executes(commandcontext -> {
                                                DataAccessor dataaccessor = datacommands$dataprovider2.access(commandcontext);
                                                NbtPathArgument.NbtPath nbtpathargument$nbtpath = NbtPathArgument.getPath(commandcontext, "sourcePath");
                                                List<Tag> list = nbtpathargument$nbtpath.get(dataaccessor.getData());
                                                return manipulateData(commandcontext, datacommands$dataprovider, datacommands$datamanipulator, list);
                                            }))
                                    )
                            );
                        }

                        biconsumer.accept(
                                argumentbuilder1,
                                datacommands$datamanipulator -> /*(LiteralArgumentBuilder)*/Commands.literal("value")
                                        .then(Commands.argument("value", NbtTagArgument.nbtTag()).executes(commandcontext -> {
                                            List<Tag> list = Collections.singletonList(NbtTagArgument.getNbtTag(commandcontext, "value"));
                                            return manipulateData(commandcontext, datacommands$dataprovider, datacommands$datamanipulator, list);
                                        }))
                        );
                        return argumentbuilder.then(argumentbuilder1);
                    }
            );
        }

        return literalargumentbuilder;
    }

    private static int manipulateData(
            CommandContext<CommandSourceStack> commandcontext,
            DataCommands.DataProvider datacommands$dataprovider,
            DataCommands.DataManipulator datacommands$datamanipulator,
            List<Tag> list
    ) throws CommandSyntaxException {
        DataAccessor dataaccessor = datacommands$dataprovider.access(commandcontext);
        NbtPathArgument.NbtPath nbtpathargument$nbtpath = NbtPathArgument.getPath(commandcontext, "targetPath");
        CompoundTag compoundtag = dataaccessor.getData();
        int i = datacommands$datamanipulator.modify(commandcontext, compoundtag, nbtpathargument$nbtpath, list);
        if (i == 0) {
            throw ERROR_MERGE_UNCHANGED.create();
        } else {
            dataaccessor.setData(compoundtag);
            commandcontext.getSource().sendSuccess(dataaccessor.getModifiedSuccess(), true);
            return i;
        }
    }

    private static int removeData(CommandSourceStack commandsourcestack, DataAccessor dataaccessor, NbtPathArgument.NbtPath nbtpathargument$nbtpath) throws CommandSyntaxException {
        CompoundTag compoundtag = dataaccessor.getData();
        int i = nbtpathargument$nbtpath.remove(compoundtag);
        if (i == 0) {
            throw ERROR_MERGE_UNCHANGED.create();
        } else {
            dataaccessor.setData(compoundtag);
            commandsourcestack.sendSuccess(dataaccessor.getModifiedSuccess(), true);
            return i;
        }
    }

    private static Tag getSingleTag(NbtPathArgument.NbtPath nbtpathargument$nbtpath, DataAccessor dataaccessor) throws CommandSyntaxException {
        Collection<Tag> collection = nbtpathargument$nbtpath.get(dataaccessor.getData());
        Iterator<Tag> iterator = collection.iterator();
        Tag tag = iterator.next();
        if (iterator.hasNext()) {
            throw ERROR_MULTIPLE_TAGS.create();
        } else {
            return tag;
        }
    }

    private static int getData(CommandSourceStack commandsourcestack, DataAccessor dataaccessor, NbtPathArgument.NbtPath nbtpathargument$nbtpath) throws CommandSyntaxException {
        Tag tag = getSingleTag(nbtpathargument$nbtpath, dataaccessor);
        int i;
        if (tag instanceof NumericTag) {
            i = Mth.floor(((NumericTag) tag).getAsDouble());
        } else if (tag instanceof CollectionTag) {
            i = ((CollectionTag) tag).size();
        } else if (tag instanceof CompoundTag) {
            i = ((CompoundTag) tag).size();
        } else {
            if (!(tag instanceof StringTag)) {
                throw ERROR_GET_NON_EXISTENT.create(nbtpathargument$nbtpath.toString());
            }

            i = tag.getAsString().length();
        }

        commandsourcestack.sendSuccess(dataaccessor.getPrintSuccess(tag), false);
        return i;
    }

    private static int getNumeric(CommandSourceStack commandsourcestack, DataAccessor dataaccessor, NbtPathArgument.NbtPath nbtpathargument$nbtpath, double d0) throws CommandSyntaxException {
        Tag tag = getSingleTag(nbtpathargument$nbtpath, dataaccessor);
        if (!(tag instanceof NumericTag)) {
            throw ERROR_GET_NOT_NUMBER.create(nbtpathargument$nbtpath.toString());
        } else {
            int i = Mth.floor(((NumericTag) tag).getAsDouble() * d0);
            commandsourcestack.sendSuccess(dataaccessor.getPrintSuccess(nbtpathargument$nbtpath, d0, i), false);
            return i;
        }
    }

    private static int getData(CommandSourceStack commandsourcestack, DataAccessor dataaccessor) throws CommandSyntaxException {
        commandsourcestack.sendSuccess(dataaccessor.getPrintSuccess(dataaccessor.getData()), false);
        return 1;
    }

    private static int mergeData(CommandSourceStack commandsourcestack, DataAccessor dataaccessor, CompoundTag compoundtag) throws CommandSyntaxException {
        CompoundTag compoundtag1 = dataaccessor.getData();
        CompoundTag compoundtag2 = compoundtag1.copy().merge(compoundtag);
        if (compoundtag1.equals(compoundtag2)) {
            throw ERROR_MERGE_UNCHANGED.create();
        } else {
            dataaccessor.setData(compoundtag2);
            commandsourcestack.sendSuccess(dataaccessor.getModifiedSuccess(), true);
            return 1;
        }
    }

    interface DataManipulator {
        int modify(CommandContext<CommandSourceStack> commandcontext, CompoundTag compoundtag, NbtPathArgument.NbtPath nbtpath, List<Tag> list) throws CommandSyntaxException;
    }

    interface DataManipulatorDecorator {
        ArgumentBuilder<CommandSourceStack, ?> create(DataCommands.DataManipulator datamanipulator);
    }

    public interface DataProvider {
        DataAccessor access(CommandContext<CommandSourceStack> commandcontext) throws CommandSyntaxException;

        ArgumentBuilder<CommandSourceStack, ?> wrap(
                ArgumentBuilder<CommandSourceStack, ?> argumentbuilder,
                Function<ArgumentBuilder<CommandSourceStack, ?>, ArgumentBuilder<CommandSourceStack, ?>> function
        );
    }
}
