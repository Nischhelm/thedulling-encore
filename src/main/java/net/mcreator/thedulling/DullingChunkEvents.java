package net.mcreator.thedulling;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.world.DullingWorldData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerLoggedOutEvent;
import net.minecraftforge.event.level.ChunkEvent.Load;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class DullingChunkEvents {
   private static final Map<UUID, Boolean> LAST_FOG_STATE = new HashMap<>();
   private static final Map<UUID, ResourceLocation> LAST_DIM = new HashMap<>();

   @SubscribeEvent
   public static void onChunkLoad(Load event) {
      if (event.getLevel() instanceof ServerLevel level) {
         if (event.getChunk() instanceof LevelChunk chunk) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               DullingWorldData.get(level).onChunkLoad(level, chunk);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player instanceof ServerPlayer player) {
            if (player.level() instanceof ServerLevel serverLevel) {
               if (DullingNetwork.CHANNEL != null) {
                  UUID id = player.getUUID();
                  ResourceLocation dimId = serverLevel.dimension().location();
                  boolean excludedDim = isExcludedDimension(dimId);
                  DullingWorldData data = DullingWorldData.get(serverLevel);
                  ChunkPos chunkPos = new ChunkPos(player.blockPosition());
                  boolean isDulling = excludedDim || data.isChunkDulling(serverLevel, chunkPos);
                  Boolean prevState = LAST_FOG_STATE.get(id);
                  ResourceLocation prevDim = LAST_DIM.get(id);
                  boolean dimChanged = prevDim == null || !prevDim.equals(dimId);
                  boolean stateChanged = prevState == null || prevState != isDulling;
                  if (dimChanged || stateChanged) {
                     LAST_FOG_STATE.put(id, isDulling);
                     LAST_DIM.put(id, dimId);
                     DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new DullingFogS2CPacket(isDulling));
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(PlayerLoggedOutEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         UUID var3 = player.getUUID();
         LAST_FOG_STATE.remove(var3);
         LAST_DIM.remove(var3);
      }
   }

   private static boolean isExcludedDimension(ResourceLocation dimId) {
      String p = dimId.getPath();
      return "lost_interfold".equals(p) || "heart_of_the_dulling".equals(p);
   }
}
