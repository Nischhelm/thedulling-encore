package net.mcreator.thedulling;

import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.world.DullingEvolutionManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class EvolveDullingCommand {
   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dullingevolve").requires(src -> src.hasPermission(2)))
               .then(
                  Commands.argument("evolution", StringArgumentType.word())
                     .suggests((ctx, builder) -> {
                        for (String id : DullingEvolutionManager.ALL_EVOLUTIONS) {
                           builder.suggest(id);
                        }

                        return builder.buildFuture();
                     })
                     .executes(
                        ctx -> {
                           String input = StringArgumentType.getString(ctx, "evolution");
                           String evoId = resolveEvolutionId(input);
                           if (evoId == null) {
                              ((CommandSourceStack)ctx.getSource())
                                 .sendFailure(
                                    Component.literal("Unknown evolution '" + input + "'. Valid: " + String.join(", ", DullingEvolutionManager.ALL_EVOLUTIONS))
                                 );
                              return 0;
                           } else {
                              MinecraftServer server = ((CommandSourceStack)ctx.getSource()).getServer();
                              boolean unlocked = DullingEvolutionManager.unlockEvolution(server, evoId);
                              if (unlocked) {
                                 ((CommandSourceStack)ctx.getSource()).sendSuccess(() -> Component.literal("Unlocked evolution: " + evoId), true);
                                 return 1;
                              } else {
                                 ((CommandSourceStack)ctx.getSource()).sendFailure(Component.literal("Already unlocked: " + evoId));
                                 return 0;
                              }
                           }
                        }
                     )
               )
         );
   }

   private static String resolveEvolutionId(String input) {
      if (input == null) {
         return null;
      } else {
         for (String id : DullingEvolutionManager.ALL_EVOLUTIONS) {
            if (id.equalsIgnoreCase(input)) {
               return id;
            }
         }

         String s = input.toLowerCase();
         if (s.equals("fire")) {
            return "fire_adapted";
         } else if (s.equals("sculk")) {
            return "sculk_mastery";
         } else if (s.equals("enchant") || s.equals("enchantment")) {
            return "enchantment_mastery";
         } else {
            return s.equals("vampirism") ? "vampirism_harvest" : null;
         }
      }
   }
}
