package net.mcreator.thedulling.event;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.suggestion.Suggestions;
import com.mojang.brigadier.suggestion.SuggestionsBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.mcreator.thedulling.NoTargetNamespaceData;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class NoTargetListCommands {
   private NoTargetListCommands() {
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      register(event.getDispatcher());
   }

   private static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dulling_notargetlist")
                     .requires(source -> source.hasPermission(2)))
                  .then(
                     Commands.literal("add")
                        .then(
                           Commands.argument("namespace", StringArgumentType.word())
                              .suggests((context, builder) -> suggestNamespaces(builder))
                              .executes(context -> {
                                 CommandSourceStack source = (CommandSourceStack)context.getSource();
                                 String raw = StringArgumentType.getString(context, "namespace");
                                 String ns = NoTargetNamespaceData.normalize(raw);
                                 if (ns == null) {
                                    source.sendFailure(Component.literal("Invalid namespace: " + raw));
                                    return 0;
                                 } else if (!NoTargetNamespaceData.isKnownNamespace(source.getServer(), ns)) {
                                    source.sendFailure(Component.literal("Unknown namespace: " + ns));
                                    return 0;
                                 } else {
                                    boolean changed = NoTargetNamespaceData.addNamespace(source.getLevel(), ns);
                                    if (changed) {
                                       source.sendSuccess(() -> Component.literal("Added to no-target list: " + ns), true);
                                       return 1;
                                    } else {
                                       source.sendFailure(Component.literal("Namespace already in no-target list: " + ns));
                                       return 0;
                                    }
                                 }
                              })
                        )
                  ))
               .then(
                  Commands.literal("remove")
                     .then(
                        Commands.argument("namespace", StringArgumentType.word())
                           .suggests((context, builder) -> suggestBlockedNamespaces((CommandSourceStack)context.getSource(), builder))
                           .executes(context -> {
                              CommandSourceStack source = (CommandSourceStack)context.getSource();
                              String raw = StringArgumentType.getString(context, "namespace");
                              String ns = NoTargetNamespaceData.normalize(raw);
                              if (ns == null) {
                                 source.sendFailure(Component.literal("Invalid namespace: " + raw));
                                 return 0;
                              } else {
                                 boolean changed = NoTargetNamespaceData.removeNamespace(source.getLevel(), ns);
                                 if (changed) {
                                    source.sendSuccess(() -> Component.literal("Removed from no-target list: " + ns), true);
                                    return 1;
                                 } else {
                                    source.sendFailure(Component.literal("Namespace not in no-target list: " + ns));
                                    return 0;
                                 }
                              }
                           })
                     )
               ))
            .then(Commands.literal("list").executes(context -> {
               CommandSourceStack source = (CommandSourceStack)context.getSource();
               List<String> all = new ArrayList<>(NoTargetNamespaceData.getAll(source.getLevel()));
               all.sort(String::compareTo);
               if (all.isEmpty()) {
                  source.sendSuccess(() -> Component.literal("No-target list is empty."), false);
               } else {
                  source.sendSuccess(() -> Component.literal("No-target namespaces: " + String.join(", ", all)), false);
               }

               return all.size();
            }))
      );
   }

   private static CompletableFuture<Suggestions> suggestNamespaces(SuggestionsBuilder builder) {
      builder.suggest("minecraft");
      ModList.get().getMods().forEach(mod -> builder.suggest(mod.getModId()));
      return builder.buildFuture();
   }

   private static CompletableFuture<Suggestions> suggestBlockedNamespaces(CommandSourceStack source, SuggestionsBuilder builder) {
      List<String> all = new ArrayList<>(NoTargetNamespaceData.getAll(source.getLevel()));
      all.sort(String::compareTo);

      for (String ns : all) {
         builder.suggest(ns);
      }

      return builder.buildFuture();
   }
}
