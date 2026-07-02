package net.mcreator.thedulling;

import net.mcreator.thedulling.network.ClimateSyncPacket;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class EclipseModeHandler {
   private static boolean lastEclipseModeActive = false;

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               DullingWorldData data = DullingWorldData.get(level);
               boolean eclipseModeActive = data.isEclipseModeActive();
               if (eclipseModeActive != lastEclipseModeActive) {
                  SnowstormState.set(eclipseModeActive);
                  DeadFoliageState.set(eclipseModeActive);
                  DullingWorldState ws = DullingWorldState.get(level);
                  ws.snowstorm = eclipseModeActive;
                  ws.deadFoliage = eclipseModeActive;
                  ws.setDirty();
                  ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new ClimateSyncPacket(ws.snowstorm, ws.deadFoliage));
               }

               boolean dirtyVisual = false;
               if (EclipseSunOverlay.EclipseState.isEclipseActive() != eclipseModeActive) {
                  EclipseSunOverlay.EclipseState.setEclipseActive(eclipseModeActive);
                  dirtyVisual = true;
               }

               if (EclipseSunOverlay.DarkSkyState.isDarkSkyActive() != eclipseModeActive) {
                  EclipseSunOverlay.DarkSkyState.setDarkSkyActive(eclipseModeActive);
                  dirtyVisual = true;
               }

               if (dirtyVisual) {
                  ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new EclipseSunOverlay.EclipseSyncMessage(eclipseModeActive));
                  ThedullingMod.PACKET_HANDLER.send(PacketDistributor.ALL.noArg(), new EclipseSunOverlay.DarkSkySyncMessage(eclipseModeActive));
               }

               if (eclipseModeActive && !lastEclipseModeActive) {
                  Component text = Component.literal("The Sun is gone...").withStyle(ChatFormatting.RED);

                  for (ServerPlayer player : level.players()) {
                     player.sendSystemMessage(text);
                  }
               }

               lastEclipseModeActive = eclipseModeActive;
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerLoggedIn(PlayerLoggedInEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         ServerLevel overworld = player.server.getLevel(Level.OVERWORLD);
         if (overworld != null) {
            DullingWorldData data = DullingWorldData.get(overworld);
            boolean active = data.isEclipseModeActive();
            ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new EclipseSunOverlay.EclipseSyncMessage(active));
            ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new EclipseSunOverlay.DarkSkySyncMessage(active));
            DullingWorldState ws = DullingWorldState.get(overworld);
            ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> player), new ClimateSyncPacket(ws.snowstorm, ws.deadFoliage));
         }
      }
   }
}
