package net.mcreator.thedulling;

import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerRespawnEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class BloodRainEvents {
   private static int serverTickCounter = 0;

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BloodRainManager.syncToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerChangedDimension(PlayerChangedDimensionEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BloodRainManager.syncToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onPlayerRespawn(PlayerRespawnEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         BloodRainManager.syncToPlayer(player);
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == Phase.END) {
         serverTickCounter++;
         if (serverTickCounter >= 200) {
            serverTickCounter = 0;
            BloodRainManager.serverTick(event.getServer());
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal(
                              "bloodrain"
                           )
                           .requires(source -> source.hasPermission(2)))
                        .then(Commands.literal("start").executes(context -> {
                           BloodRainManager.activate(((CommandSourceStack)context.getSource()).getServer());
                           ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Blood rain activated."), true);
                           return 1;
                        })))
                     .then(Commands.literal("stop").executes(context -> {
                        BloodRainManager.deactivate(((CommandSourceStack)context.getSource()).getServer());
                        ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Blood rain deactivated."), true);
                        return 1;
                     })))
                  .then(Commands.literal("toggle").executes(context -> {
                     boolean active = BloodRainManager.toggle(((CommandSourceStack)context.getSource()).getServer());
                     ((CommandSourceStack)context.getSource())
                        .sendSuccess(() -> Component.literal("Blood rain is now " + (active ? "active." : "inactive.")), true);
                     return 1;
                  })))
               .then(Commands.literal("query").executes(context -> {
                  boolean active = BloodRainManager.isBloodRainActive(((CommandSourceStack)context.getSource()).getServer());
                  ((CommandSourceStack)context.getSource()).sendSuccess(() -> Component.literal("Blood rain active: " + active), false);
                  return active ? 1 : 0;
               }))
         );
   }
}
