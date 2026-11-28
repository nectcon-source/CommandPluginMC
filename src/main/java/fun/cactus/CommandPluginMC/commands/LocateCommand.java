package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.*;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.feature.StructureFeature;

import java.util.Map.Entry;

public class LocateCommand {
    private static final SimpleCommandExceptionType ERROR_FAILED = new SimpleCommandExceptionType(new TranslatableComponent("commands.locate.failed"));

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        LiteralArgumentBuilder<CommandSourceStack> literalargumentbuilder = Commands.literal("locate").requires(commandsourcestack -> commandsourcestack.hasPermission(2));

        for (Entry<String, StructureFeature<?>> entry : StructureFeature.STRUCTURES_REGISTRY.entrySet()) {
            literalargumentbuilder = literalargumentbuilder.then(
                    Commands.literal(entry.getKey()).executes(commandcontext -> locate(commandcontext.getSource(), entry.getValue()))
            );
        }

        commanddispatcher.register(literalargumentbuilder);
    }

    private static int locate(CommandSourceStack commandsourcestack, StructureFeature<?> structurefeature) throws CommandSyntaxException {
        BlockPos blockpos = new BlockPos(commandsourcestack.getPosition());
        BlockPos blockpos1 = commandsourcestack.getLevel().findNearestMapFeature(structurefeature, blockpos, 100, false);
        if (blockpos1 == null) {
            throw ERROR_FAILED.create();
        } else {
            return showLocateResult(commandsourcestack, structurefeature.getFeatureName(), blockpos, blockpos1, "commands.locate.success");
        }
    }

    public static int showLocateResult(CommandSourceStack commandsourcestack, String s, BlockPos blockpos, BlockPos blockpos1, String s1) {
        int i = Mth.floor(dist(blockpos.getX(), blockpos.getZ(), blockpos1.getX(), blockpos1.getZ()));
        Component component = ComponentUtils.wrapInSquareBrackets(new TranslatableComponent("chat.coordinates", blockpos1.getX(), "~", blockpos1.getZ()))
                .withStyle(
                        style -> style.withColor(ChatFormatting.GREEN)
                                .withClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, "/tp @s " + blockpos1.getX() + " ~ " + blockpos1.getZ()))
                                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, new TranslatableComponent("chat.coordinates.tooltip")))
                );
        commandsourcestack.sendSuccess(new TranslatableComponent(s1, s, component, i), false);
        return i;
    }

    private static float dist(int i, int j, int k, int l) {
        int i1 = k - i;
        int j1 = l - j;
        return Mth.sqrt((float) (i1 * i1 + j1 * j1));
    }
}
