package fun.cactus.CommandPluginMC.commands.data;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.advancements.critereon.NbtPredicate;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;

import java.util.Locale;
import java.util.UUID;
import java.util.function.Function;

public class EntityDataAccessor implements DataAccessor {
   private static final SimpleCommandExceptionType ERROR_NO_PLAYERS = new SimpleCommandExceptionType(new TranslatableComponent("commands.data.entity.invalid"));
   public static final Function<String, DataCommands.DataProvider> PROVIDER = s -> new DataCommands.DataProvider() {
      @Override
      public DataAccessor access(CommandContext<CommandSourceStack> commandcontext) throws CommandSyntaxException {
         return new EntityDataAccessor(EntityArgument.getEntity(commandcontext, s));
      }

      @Override
      public ArgumentBuilder<CommandSourceStack, ?> wrap(
         ArgumentBuilder<CommandSourceStack, ?> argumentbuilder,
         Function<ArgumentBuilder<CommandSourceStack, ?>, ArgumentBuilder<CommandSourceStack, ?>> function
      ) {
         return argumentbuilder.then(
            Commands.literal("entity").then(function.apply(Commands.argument(s, EntityArgument.entity())))
         );
      }
   };
   private final Entity entity;

   public EntityDataAccessor(Entity entity) {
      this.entity = entity;
   }

   @Override
   public void setData(CompoundTag nbtData) throws CommandSyntaxException {
      if (this.entity instanceof Player) {
         throw ERROR_NO_PLAYERS.create();
      } else {
         UUID uuid = this.entity.getUUID();
         this.entity.load(nbtData);
         this.entity.setUUID(uuid);
      }
   }

   @Override
   public CompoundTag getData() {
      return NbtPredicate.getEntityTagToCompare(this.entity);
   }

   @Override
   public Component getModifiedSuccess() {
      return new TranslatableComponent("commands.data.entity.modified", this.entity.getDisplayName());
   }

   @Override
   public Component getPrintSuccess(Tag nbtTag) {
      return new TranslatableComponent("commands.data.entity.query", this.entity.getDisplayName(), nbtTag.getPrettyDisplay());
   }

   @Override
   public Component getPrintSuccess(NbtPathArgument.NbtPath nbtPath, double count, int entriesMatched) {
      return new TranslatableComponent(
         "commands.data.entity.get", nbtPath, this.entity.getDisplayName(), String.format(Locale.ROOT, "%.2f", count), entriesMatched
      );
   }
}
