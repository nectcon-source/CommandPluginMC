package fun.cactus.CommandPluginMC.commands.data;

import com.mojang.brigadier.builder.ArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.suggestion.SuggestionProvider;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.NbtPathArgument;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.CommandStorage;

import java.util.Locale;
import java.util.function.Function;

public class StorageDataAccessor implements DataAccessor {
   private static final SuggestionProvider<CommandSourceStack> SUGGEST_STORAGE = (commandcontext, suggestionsbuilder) -> SharedSuggestionProvider.suggestResource(
      getGlobalTags(commandcontext).keys(), suggestionsbuilder
   );
   public static final Function<String, DataCommands.DataProvider> PROVIDER = s -> new DataCommands.DataProvider() {
      @Override
      public DataAccessor access(CommandContext<CommandSourceStack> commandcontext) {
         return new StorageDataAccessor(StorageDataAccessor.getGlobalTags(commandcontext), ResourceLocationArgument.getId(commandcontext, s));
      }

      @Override
      public ArgumentBuilder<CommandSourceStack, ?> wrap(
         ArgumentBuilder<CommandSourceStack, ?> argumentbuilder,
         Function<ArgumentBuilder<CommandSourceStack, ?>, ArgumentBuilder<CommandSourceStack, ?>> function
      ) {
         return argumentbuilder.then(
            Commands.literal("storage")
               .then(
                  (ArgumentBuilder<CommandSourceStack, ?>)function.apply(
                     Commands.argument(s, ResourceLocationArgument.id()).suggests(StorageDataAccessor.SUGGEST_STORAGE)
                  )
               )
         );
      }
   };
   private final CommandStorage storage;
   private final ResourceLocation id;

   private static CommandStorage getGlobalTags(CommandContext<CommandSourceStack> commandcontext) {
      return commandcontext.getSource().getServer().getCommandStorage();
   }

   private StorageDataAccessor(CommandStorage storage, ResourceLocation id) {
      this.storage = storage;
      this.id = id;
   }

   @Override
   public void setData(CompoundTag nbtData) {
      this.storage.set(this.id, nbtData);
   }

   @Override
   public CompoundTag getData() {
      return this.storage.get(this.id);
   }

   @Override
   public Component getModifiedSuccess() {
      return new TranslatableComponent("commands.data.storage.modified", this.id);
   }

   @Override
   public Component getPrintSuccess(Tag nbtTag) {
      return new TranslatableComponent("commands.data.storage.query", this.id, nbtTag.getPrettyDisplay());
   }

   @Override
   public Component getPrintSuccess(NbtPathArgument.NbtPath nbtPath, double count, int entriesMatched) {
      return new TranslatableComponent("commands.data.storage.get", nbtPath, this.id, String.format(Locale.ROOT, "%.2f", count), entriesMatched);
   }
}
