package net.mcreator.thedulling.base;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.player.PlayerSetSpawnEvent;
import net.minecraftforge.event.entity.player.PlayerEvent.PlayerChangedDimensionEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling"
)
public class BaseHooks {
   private static final String NBT_BASE_DIRTY = "thedulling_base_dirty";
   private static final String NBT_BASE_LAST_RECOMP = "thedulling_base_last_recompute";
   private static final String NBT_BASE_LAST_FLUSH = "thedulling_base_last_flush";
   private static final int DIRTY_THRESHOLD = 25;
   private static final long RECOMP_MIN_GAP = 400L;
   private static final long PRESENCE_FLUSH_GAP = 1200L;

   private static void markDirty(ServerPlayer sp, int delta) {
      CompoundTag tag = sp.getPersistentData();
      tag.putInt("thedulling_base_dirty", tag.getInt("thedulling_base_dirty") + delta);
   }

   private static void maybeFlushPresence(ServerLevel lvl, ServerPlayer sp, long now, boolean force) {
      CompoundTag tag = sp.getPersistentData();
      long lastFlush = tag.getLong("thedulling_base_last_flush");
      if (force || now - lastFlush >= 1200L) {
         BaseIndexSavedData.get(lvl).setDirty();
         tag.putLong("thedulling_base_last_flush", now);
      }
   }

   private static void maybeRecompute(ServerLevel lvl, ServerPlayer sp, long now) {
      CompoundTag tag = sp.getPersistentData();
      int dirty = tag.getInt("thedulling_base_dirty");
      long last = tag.getLong("thedulling_base_last_recompute");
      if (dirty >= 25 && now - last >= 400L) {
         maybeFlushPresence(lvl, sp, now, true);
         BaseLocator.recomputeAndStoreBase(lvl, sp.getUUID());
         tag.putInt("thedulling_base_dirty", 0);
         tag.putLong("thedulling_base_last_recompute", now);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.NORMAL,
      receiveCanceled = true
   )
   public static void onBlockPlaced(EntityPlaceEvent e) {
      if (e.getEntity() instanceof ServerPlayer sp) {
         if (e.getLevel() instanceof ServerLevel lvl) {
            BaseIndexSavedData var10 = BaseIndexSavedData.get(lvl);
            UUID id = sp.getUUID();
            long ckey = BaseIndexSavedData.chunkKey(e.getPos());
            Map<Long, BaseIndexSavedData.ChunkStats> m = var10.perPlayer.computeIfAbsent(id, k -> new HashMap<>());
            BaseIndexSavedData.ChunkStats s = m.computeIfAbsent(ckey, k -> new BaseIndexSavedData.ChunkStats());
            s.placedTotal++;
            if (HouseFlag.isHousey(e.getPlacedBlock())) {
               s.housePlaced++;
            }

            s.lastTouched = lvl.getGameTime();
            var10.setDirty();
            markDirty(sp, 2);
            maybeRecompute(lvl, sp, lvl.getGameTime());
         }
      }
   }

   @SubscribeEvent
   public static void onSetSpawn(PlayerChangedDimensionEvent e) {
   }

   @SubscribeEvent
   public static void onSpawnSet(PlayerSetSpawnEvent e) {
      if (e.getEntity() instanceof ServerPlayer sp) {
         if (sp.level() instanceof ServerLevel lvl) {
            if (e.getNewSpawn() != null) {
               BaseIndexSavedData data = BaseIndexSavedData.get(lvl);
               data.bedSpawns.put(sp.getUUID(), e.getNewSpawn());
               data.setDirty();
               markDirty(sp, 25);
               maybeRecompute(lvl, sp, lvl.getGameTime());
            }
         }
      }
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.player instanceof ServerPlayer sp) {
            if (sp.level() instanceof ServerLevel lvl) {
               long time = lvl.getGameTime();
               if (time % 100L == 0L) {
                  BaseIndexSavedData data = BaseIndexSavedData.get(lvl);
                  BlockPos p = sp.blockPosition();
                  long ckey = BaseIndexSavedData.chunkKey(p);
                  Map<Long, BaseIndexSavedData.ChunkStats> m = data.perPlayer.computeIfAbsent(sp.getUUID(), k -> new HashMap<>());
                  BaseIndexSavedData.ChunkStats s = m.computeIfAbsent(ckey, k -> new BaseIndexSavedData.ChunkStats());
                  s.presenceTicks += 100L;
                  s.lastTouched = time;
                  maybeFlushPresence(lvl, sp, time, false);
                  markDirty(sp, 1);
                  maybeRecompute(lvl, sp, time);
               }
            }
         }
      }
   }
}
