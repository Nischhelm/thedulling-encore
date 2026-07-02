package net.mcreator.thedulling;

import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.mcreator.thedulling.network.DaySpeedSyncS2CPacket;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameRules.BooleanValue;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DaySpeedHandler {
   private static boolean active = false;
   private static double daySpeedMultiplier = 1.0;
   private static double dayTimeAccumulator = 0.0;
   private static boolean previousDoDaylightCycle = true;

   private DaySpeedHandler() {
   }

   public static boolean start(ServerLevel level, double multiplier) {
      if (!isOverworld(level)) {
         return false;
      } else if (multiplier <= 0.0) {
         stop(level);
         return true;
      } else {
         if (!active) {
            previousDoDaylightCycle = level.getGameRules().getBoolean(GameRules.RULE_DAYLIGHT);
            ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(false, level.getServer());
            dayTimeAccumulator = 0.0;
            active = true;
         }

         daySpeedMultiplier = multiplier;
         syncToOverworldPlayers(level);
         return true;
      }
   }

   public static boolean stop(ServerLevel level) {
      if (!isOverworld(level)) {
         return false;
      } else {
         if (active) {
            ((BooleanValue)level.getGameRules().getRule(GameRules.RULE_DAYLIGHT)).set(previousDoDaylightCycle, level.getServer());
            active = false;
            daySpeedMultiplier = 1.0;
            dayTimeAccumulator = 0.0;
            syncToOverworldPlayers(level);
         }

         return true;
      }
   }

   public static boolean isActive() {
      return active;
   }

   public static double getMultiplier() {
      return daySpeedMultiplier;
   }

   private static boolean isOverworld(ServerLevel level) {
      return level != null && level.dimension() == Level.OVERWORLD;
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (isOverworld(level)) {
               if (active) {
                  dayTimeAccumulator = dayTimeAccumulator + daySpeedMultiplier;
                  long wholeTicksToAdvance = (long)Math.floor(dayTimeAccumulator);
                  if (wholeTicksToAdvance > 0L) {
                     dayTimeAccumulator -= (double)wholeTicksToAdvance;
                     level.setDayTime(level.getDayTime() + wholeTicksToAdvance);
                     if (level.getGameTime() % 10L == 0L) {
                        syncToOverworldPlayers(level);
                     }
                  }
               }
            }
         }
      }
   }

   private static void syncToOverworldPlayers(ServerLevel level) {
      if (level != null && isOverworld(level)) {
         DaySpeedSyncS2CPacket packet = new DaySpeedSyncS2CPacket(active, daySpeedMultiplier, level.getDayTime());

         for (ServerPlayer player : level.players()) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
         }
      }
   }

   @SubscribeEvent
   public static void onRegisterCommands(RegisterCommandsEvent event) {
      event.getDispatcher()
         .register(
            (LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)((LiteralArgumentBuilder)Commands.literal("dayspeed")
                        .requires(source -> source.hasPermission(2)))
                     .then(Commands.literal("get").executes(ctx -> getStatus((CommandSourceStack)ctx.getSource()))))
                  .then(Commands.literal("stop").executes(ctx -> stopFromCommand((CommandSourceStack)ctx.getSource()))))
               .then(
                  Commands.literal("set")
                     .then(
                        Commands.argument("multiplier", DoubleArgumentType.doubleArg(0.0))
                           .executes(ctx -> setFromCommand((CommandSourceStack)ctx.getSource(), DoubleArgumentType.getDouble(ctx, "multiplier")))
                     )
               )
         );
   }

   private static int getStatus(CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      if (!isOverworld(level)) {
         source.sendFailure(Component.literal("DaySpeedHandler only works in the Overworld."));
         return 0;
      } else if (!active) {
         source.sendSuccess(() -> Component.literal("Day speed override is inactive."), false);
         return 1;
      } else {
         source.sendSuccess(() -> Component.literal("Day speed override is active. Multiplier: " + daySpeedMultiplier), false);
         return 1;
      }
   }

   private static int stopFromCommand(CommandSourceStack source) {
      ServerLevel level = source.getLevel();
      if (!isOverworld(level)) {
         source.sendFailure(Component.literal("DaySpeedHandler only works in the Overworld."));
         return 0;
      } else {
         stop(level);
         source.sendSuccess(() -> Component.literal("Stopped custom day-speed override."), true);
         return 1;
      }
   }

   private static int setFromCommand(CommandSourceStack source, double multiplier) {
      ServerLevel level = source.getLevel();
      if (!isOverworld(level)) {
         source.sendFailure(Component.literal("DaySpeedHandler only works in the Overworld."));
         return 0;
      } else {
         start(level, multiplier);
         source.sendSuccess(
            () -> Component.literal("Set Overworld day-speed multiplier to " + multiplier + ". 1.0 = normal speed, 200.0 = one day every 6 seconds."), true
         );
         return 1;
      }
   }

   @SubscribeEvent
   public static void onServerStopped(ServerStoppedEvent event) {
      active = false;
      daySpeedMultiplier = 1.0;
      dayTimeAccumulator = 0.0;
      previousDoDaylightCycle = true;
   }
}
