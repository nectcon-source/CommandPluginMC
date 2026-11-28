package fun.cactus.CommandPluginMC.commands;

import com.google.common.collect.Maps;
import com.google.common.collect.Sets;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.Dynamic4CommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.Vec2Argument;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Material;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.scores.Team;

import java.util.*;

public class SpreadPlayersCommand {
    private static final Dynamic4CommandExceptionType ERROR_FAILED_TO_SPREAD_TEAMS = new Dynamic4CommandExceptionType(
            (object, object1, object2, object3) -> new TranslatableComponent("commands.spreadplayers.failed.teams", object, object1, object2, object3)
    );
    private static final Dynamic4CommandExceptionType ERROR_FAILED_TO_SPREAD_ENTITIES = new Dynamic4CommandExceptionType(
            (object, object1, object2, object3) -> new TranslatableComponent("commands.spreadplayers.failed.entities", object, object1, object2, object3)
    );

    public static void register(CommandDispatcher<CommandSourceStack> commanddispatcher) {
        commanddispatcher.register(
                Commands.literal("spreadplayers")
                        .requires(commandsourcestack -> commandsourcestack.hasPermission(2))
                        .then(
                                Commands.argument("center", Vec2Argument.vec2())
                                        .then(
                                                Commands.argument("spreadDistance", FloatArgumentType.floatArg(0.0F))
                                                        .then(
                                                                Commands.argument("maxRange", FloatArgumentType.floatArg(1.0F))
                                                                        .then(
                                                                                Commands.argument("respectTeams", BoolArgumentType.bool())
                                                                                        .then(
                                                                                                Commands.argument("targets", EntityArgument.entities())
                                                                                                        .executes(
                                                                                                                commandcontext -> spreadPlayers(
                                                                                                                        commandcontext.getSource(),
                                                                                                                        Vec2Argument.getVec2(commandcontext, "center"),
                                                                                                                        FloatArgumentType.getFloat(commandcontext, "spreadDistance"),
                                                                                                                        FloatArgumentType.getFloat(commandcontext, "maxRange"),
                                                                                                                        256,
                                                                                                                        BoolArgumentType.getBool(commandcontext, "respectTeams"),
                                                                                                                        EntityArgument.getEntities(commandcontext, "targets")
                                                                                                                )
                                                                                                        )
                                                                                        )
                                                                        )
                                                                        .then(
                                                                                Commands.literal("under")
                                                                                        .then(
                                                                                                Commands.argument("maxHeight", IntegerArgumentType.integer(0))
                                                                                                        .then(
                                                                                                                Commands.argument("respectTeams", BoolArgumentType.bool())
                                                                                                                        .then(
                                                                                                                                Commands.argument("targets", EntityArgument.entities())
                                                                                                                                        .executes(
                                                                                                                                                commandcontext -> spreadPlayers(
                                                                                                                                                        commandcontext.getSource(),
                                                                                                                                                        Vec2Argument.getVec2(commandcontext, "center"),
                                                                                                                                                        FloatArgumentType.getFloat(commandcontext, "spreadDistance"),
                                                                                                                                                        FloatArgumentType.getFloat(commandcontext, "maxRange"),
                                                                                                                                                        IntegerArgumentType.getInteger(commandcontext, "maxHeight"),
                                                                                                                                                        BoolArgumentType.getBool(commandcontext, "respectTeams"),
                                                                                                                                                        EntityArgument.getEntities(commandcontext, "targets")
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

    private static int spreadPlayers(
            CommandSourceStack commandsourcestack, Vec2 vec2, float f, float f1, int i, boolean flag, Collection<? extends Entity> collection
    ) throws CommandSyntaxException {
        Random random = new Random();
        double d0 = vec2.x - f1;
        double d1 = vec2.y - f1;
        double d2 = vec2.x + f1;
        double d3 = vec2.y + f1;
        Position[] aspreadplayerscommand$position = createInitialPositions(
                random, flag ? getNumberOfTeams(collection) : collection.size(), d0, d1, d2, d3
        );
        spreadPositions(vec2, f, commandsourcestack.getLevel(), random, d0, d1, d2, d3, i, aspreadplayerscommand$position, flag);
        double d4 = setPlayerPositions(collection, commandsourcestack.getLevel(), aspreadplayerscommand$position, i, flag);
        commandsourcestack.sendSuccess(
                new TranslatableComponent(
                        "commands.spreadplayers.success." + (flag ? "teams" : "entities"),
                        aspreadplayerscommand$position.length,
                        vec2.x,
                        vec2.y,
                        String.format(Locale.ROOT, "%.2f", d4)
                ),
                true
        );
        return aspreadplayerscommand$position.length;
    }

    private static int getNumberOfTeams(Collection<? extends Entity> collection) {
        Set<Team> set = Sets.newHashSet();

        for (Entity entity : collection) {
            if (entity instanceof Player) {
                set.add(entity.getTeam());
            } else {
                set.add(null);
            }
        }

        return set.size();
    }

    private static void spreadPositions(
            Vec2 vec2,
            double d0,
            ServerLevel serverlevel,
            Random random,
            double d1,
            double d2,
            double d3,
            double d4,
            int i,
            Position[] aspreadplayerscommand$position,
            boolean flag
    ) throws CommandSyntaxException {
        boolean flag1 = true;
        double d5 = Float.MAX_VALUE;

        int j;
        for (j = 0; j < 10000 && flag1; j++) {
            flag1 = false;
            d5 = Float.MAX_VALUE;

            for (int k = 0; k < aspreadplayerscommand$position.length; k++) {
                Position spreadplayerscommand$position = aspreadplayerscommand$position[k];
                int l = 0;
                Position spreadplayerscommand$position1 = new Position();

                for (int i1 = 0; i1 < aspreadplayerscommand$position.length; i1++) {
                    if (k != i1) {
                        Position spreadplayerscommand$position2 = aspreadplayerscommand$position[i1];
                        double d6 = spreadplayerscommand$position.dist(spreadplayerscommand$position2);
                        d5 = Math.min(d6, d5);
                        if (d6 < d0) {
                            l++;
                            spreadplayerscommand$position1.x = spreadplayerscommand$position1.x + (spreadplayerscommand$position2.x - spreadplayerscommand$position.x);
                            spreadplayerscommand$position1.z = spreadplayerscommand$position1.z + (spreadplayerscommand$position2.z - spreadplayerscommand$position.z);
                        }
                    }
                }

                if (l > 0) {
                    spreadplayerscommand$position1.x = spreadplayerscommand$position1.x / l;
                    spreadplayerscommand$position1.z = spreadplayerscommand$position1.z / l;
                    double d7 = spreadplayerscommand$position1.getLength();
                    if (d7 > 0.0) {
                        spreadplayerscommand$position1.normalize();
                        spreadplayerscommand$position.moveAway(spreadplayerscommand$position1);
                    } else {
                        spreadplayerscommand$position.randomize(random, d1, d2, d3, d4);
                    }

                    flag1 = true;
                }

                if (spreadplayerscommand$position.clamp(d1, d2, d3, d4)) {
                    flag1 = true;
                }
            }

            if (!flag1) {
                for (Position spreadplayerscommand$position3 : aspreadplayerscommand$position) {
                    if (!spreadplayerscommand$position3.isSafe(serverlevel, i)) {
                        spreadplayerscommand$position3.randomize(random, d1, d2, d3, d4);
                        flag1 = true;
                    }
                }
            }
        }

        if (d5 == Float.MAX_VALUE) {
            d5 = 0.0;
        }

        if (j >= 10000) {
            if (flag) {
                throw ERROR_FAILED_TO_SPREAD_TEAMS.create(aspreadplayerscommand$position.length, vec2.x, vec2.y, String.format(Locale.ROOT, "%.2f", d5));
            } else {
                throw ERROR_FAILED_TO_SPREAD_ENTITIES.create(aspreadplayerscommand$position.length, vec2.x, vec2.y, String.format(Locale.ROOT, "%.2f", d5));
            }
        }
    }

    private static double setPlayerPositions(
            Collection<? extends Entity> collection, ServerLevel serverlevel, Position[] aspreadplayerscommand$position, int i, boolean flag
    ) {
        double d0 = 0.0;
        int j = 0;
        Map<Team, Position> map = Maps.newHashMap();

        for (Entity entity : collection) {
            Position spreadplayerscommand$position;
            if (flag) {
                Team team = entity instanceof Player ? entity.getTeam() : null;
                if (!map.containsKey(team)) {
                    map.put(team, aspreadplayerscommand$position[j++]);
                }

                spreadplayerscommand$position = map.get(team);
            } else {
                spreadplayerscommand$position = aspreadplayerscommand$position[j++];
            }

            entity.teleportToWithTicket(
                    Mth.floor(spreadplayerscommand$position.x) + 0.5,
                    spreadplayerscommand$position.getSpawnY(serverlevel, i),
                    Mth.floor(spreadplayerscommand$position.z) + 0.5
            );
            double d2 = Double.MAX_VALUE;

            for (Position spreadplayerscommand$position1 : aspreadplayerscommand$position) {
                if (spreadplayerscommand$position != spreadplayerscommand$position1) {
                    double d1 = spreadplayerscommand$position.dist(spreadplayerscommand$position1);
                    d2 = Math.min(d1, d2);
                }
            }

            d0 += d2;
        }

        return collection.size() < 2 ? 0.0 : d0 / collection.size();
    }

    private static Position[] createInitialPositions(Random random, int i, double d0, double d1, double d2, double d3) {
        Position[] aspreadplayerscommand$position = new Position[i];

        for (int j = 0; j < aspreadplayerscommand$position.length; j++) {
            Position spreadplayerscommand$position = new Position();
            spreadplayerscommand$position.randomize(random, d0, d1, d2, d3);
            aspreadplayerscommand$position[j] = spreadplayerscommand$position;
        }

        return aspreadplayerscommand$position;
    }

    static class Position {
        private double x;
        private double z;

        double dist(Position spreadplayerscommand$position1) {
            double d0 = this.x - spreadplayerscommand$position1.x;
            double d1 = this.z - spreadplayerscommand$position1.z;
            return Math.sqrt(d0 * d0 + d1 * d1);
        }

        void normalize() {
            double d0 = this.getLength();
            this.x /= d0;
            this.z /= d0;
        }

        float getLength() {
            return Mth.sqrt(this.x * this.x + this.z * this.z);
        }

        public void moveAway(Position spreadplayerscommand$position1) {
            this.x = this.x - spreadplayerscommand$position1.x;
            this.z = this.z - spreadplayerscommand$position1.z;
        }

        public boolean clamp(double d0, double d1, double d2, double d3) {
            boolean flag = false;
            if (this.x < d0) {
                this.x = d0;
                flag = true;
            } else if (this.x > d2) {
                this.x = d2;
                flag = true;
            }

            if (this.z < d1) {
                this.z = d1;
                flag = true;
            } else if (this.z > d3) {
                this.z = d3;
                flag = true;
            }

            return flag;
        }

        public int getSpawnY(BlockGetter blockgetter, int i) {
            BlockPos.MutableBlockPos blockpos$mutableblockpos = new BlockPos.MutableBlockPos(this.x, (double) (i + 1), this.z);
            boolean flag = blockgetter.getBlockState(blockpos$mutableblockpos).isAir();
            blockpos$mutableblockpos.move(Direction.DOWN);
            boolean flag1 = blockgetter.getBlockState(blockpos$mutableblockpos).isAir();

            while (blockpos$mutableblockpos.getY() > 0) {
                blockpos$mutableblockpos.move(Direction.DOWN);
                boolean flag2 = blockgetter.getBlockState(blockpos$mutableblockpos).isAir();
                if (!flag2 && flag1 && flag) {
                    return blockpos$mutableblockpos.getY() + 1;
                }

                flag = flag1;
                flag1 = flag2;
            }

            return i + 1;
        }

        public boolean isSafe(BlockGetter blockgetter, int i) {
            BlockPos blockpos = new BlockPos(this.x, (double) (this.getSpawnY(blockgetter, i) - 1), this.z);
            BlockState blockstate = blockgetter.getBlockState(blockpos);
            Material material = blockstate.getMaterial();
            return blockpos.getY() < i && !material.isLiquid() && material != Material.FIRE;
        }

        public void randomize(Random random, double d0, double d1, double d2, double d3) {
            this.x = Mth.nextDouble(random, d0, d2);
            this.z = Mth.nextDouble(random, d1, d3);
        }
    }
}
