package fun.cactus.CommandPluginMC.commands;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.builder.RequiredArgumentBuilder;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.commands.synchronization.SuggestionProviders;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.protocol.game.clientbound.sound.ClientboundCustomSoundPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

import java.util.Collection;

public class PlaySoundCommand {
    private static final SimpleCommandExceptionType ERROR_TOO_FAR = new SimpleCommandExceptionType(new TranslatableComponent("commands.playsound.failed"));

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        RequiredArgumentBuilder<CommandSourceStack, ResourceLocation> requiredargumentbuilder = Commands.argument("sound", ResourceLocationArgument.id())
                .suggests(SuggestionProviders.AVAILABLE_SOUNDS);

        for (SoundSource soundsource : SoundSource.values()) {
            requiredargumentbuilder.then(source(soundsource));
        }

        commanddispatcher.register(
                Commands.literal("playsound").requires(commandsourcestack -> commandsourcestack.hasPermission(2)).then(requiredargumentbuilder)
        );
    }

    private static LiteralArgumentBuilder<CommandSourceStack> source(SoundSource soundsource) {
        return Commands.literal(soundsource.getName())
                .then(
                        Commands.argument("targets", EntityArgument.players())
                                .executes(
                                        commandcontext -> playSound(
                                                commandcontext.getSource(),
                                                EntityArgument.getPlayers(commandcontext, "targets"),
                                                ResourceLocationArgument.getId(commandcontext, "sound"),
                                                soundsource,
                                                commandcontext.getSource().getPosition(),
                                                1.0F,
                                                1.0F,
                                                0.0F
                                        )
                                )
                                .then(
                                        Commands.argument("pos", Vec3Argument.vec3())
                                                .executes(
                                                        commandcontext -> playSound(
                                                                commandcontext.getSource(),
                                                                EntityArgument.getPlayers(commandcontext, "targets"),
                                                                ResourceLocationArgument.getId(commandcontext, "sound"),
                                                                soundsource,
                                                                Vec3Argument.getVec3(commandcontext, "pos"),
                                                                1.0F,
                                                                1.0F,
                                                                0.0F
                                                        )
                                                )
                                                .then(
                                                        Commands.argument("volume", FloatArgumentType.floatArg(0.0F))
                                                                .executes(
                                                                        commandcontext -> playSound(
                                                                                commandcontext.getSource(),
                                                                                EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                ResourceLocationArgument.getId(commandcontext, "sound"),
                                                                                soundsource,
                                                                                Vec3Argument.getVec3(commandcontext, "pos"),
                                                                                commandcontext.getArgument("volume", Float.class),
                                                                                1.0F,
                                                                                0.0F
                                                                        )
                                                                )
                                                                .then(
                                                                        Commands.argument("pitch", FloatArgumentType.floatArg(0.0F, 2.0F))
                                                                                .executes(
                                                                                        commandcontext -> playSound(
                                                                                                commandcontext.getSource(),
                                                                                                EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                ResourceLocationArgument.getId(commandcontext, "sound"),
                                                                                                soundsource,
                                                                                                Vec3Argument.getVec3(commandcontext, "pos"),
                                                                                                commandcontext.getArgument("volume", Float.class),
                                                                                                commandcontext.getArgument("pitch", Float.class),
                                                                                                0.0F
                                                                                        )
                                                                                )
                                                                                .then(
                                                                                        Commands.argument("minVolume", FloatArgumentType.floatArg(0.0F, 1.0F))
                                                                                                .executes(
                                                                                                        commandcontext -> playSound(
                                                                                                                commandcontext.getSource(),
                                                                                                                EntityArgument.getPlayers(commandcontext, "targets"),
                                                                                                                ResourceLocationArgument.getId(commandcontext, "sound"),
                                                                                                                soundsource,
                                                                                                                Vec3Argument.getVec3(commandcontext, "pos"),
                                                                                                                commandcontext.getArgument("volume", Float.class),
                                                                                                                commandcontext.getArgument("pitch", Float.class),
                                                                                                                commandcontext.getArgument("minVolume", Float.class)
                                                                                                        )
                                                                                                )
                                                                                )
                                                                )
                                                )
                                )
                );
    }

    private static int playSound(
            CommandSourceStack commandsourcestack,
            Collection<ServerPlayer> collection,
            ResourceLocation resourcelocation,
            SoundSource soundsource,
            Vec3 vec3,
            float f,
            float f1,
            float f2
    ) throws CommandSyntaxException {
        double d0 = Math.pow(f > 1.0F ? f * 16.0F : 16.0, 2.0);
        int i = 0;

        for (ServerPlayer serverplayer : collection) {
            double d1 = vec3.x - serverplayer.getX();
            double d2 = vec3.y - serverplayer.getY();
            double d3 = vec3.z - serverplayer.getZ();
            double d4 = d1 * d1 + d2 * d2 + d3 * d3;
            Vec3 vec31 = vec3;
            float f3 = f;
            if (d4 > d0) {
                if (f2 <= 0.0F) {
                    continue;
                }

                double d5 = Mth.sqrt(d4);
                vec31 = new Vec3(serverplayer.getX() + d1 / d5 * 2.0, serverplayer.getY() + d2 / d5 * 2.0, serverplayer.getZ() + d3 / d5 * 2.0);
                f3 = f2;
            }

            serverplayer.connection.send(new ClientboundCustomSoundPacket(resourcelocation, soundsource, vec31, f3, f1));
            i++;
        }

        if (i == 0) {
            throw ERROR_TOO_FAR.create();
        } else {
            if (collection.size() == 1) {
                commandsourcestack.sendSuccess(
                        new TranslatableComponent("commands.playsound.success.single", resourcelocation, collection.iterator().next().getDisplayName()), true
                );
            } else {
                commandsourcestack.sendSuccess(new TranslatableComponent("commands.playsound.success.multiple", resourcelocation, collection.size()), true);
            }

            return i;
        }
    }
}
