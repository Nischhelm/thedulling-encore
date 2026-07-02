package net.mcreator.thedulling.system;

import java.util.Collections;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.mcreator.thedulling.ScreenShakeStopS2CPacket;
import net.mcreator.thedulling.ThedullingMod;
import net.mcreator.thedulling.debug.PerfProbe;
import net.mcreator.thedulling.entity.SkycallerEntity;
import net.mcreator.thedulling.init.ThedullingModBlocks;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.EntityLeaveLevelEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   bus = Bus.FORGE
)
public class SkycallerAscensionHandler {
   private static final int SEQ_TOTAL_TICKS = 300;
   private static final int SEQ_MESSAGE_AT = 100;
   private static final double TRIGGER_Y = 400.0;
   private static final double SAFE_LOWER_Y = 390.0;
   private static final double BAN_Y = 512.0;
   private static final double NEARBY_BOSS_RADIUS = 64.0;
   private static final double MIN_DIST = 12.0;
   private static final double MAX_DIST = 24.0;
   private static final double LEASH_DIST = 80.0;
   private static final String NBT_PENDING = "thedulling_skycaller_pending";
   private static final String NBT_PENDING_TICKS = "thedulling_skycaller_pending_ticks";
   private static final String NBT_NEARBY_CD = "thedulling_skycaller_nearby_cd";
   private static final String NBT_NEARBY_PRESENT = "thedulling_skycaller_nearby_present";
   private static final ResourceLocation DIM_HEART = ResourceLocation.fromNamespaceAndPath("thedulling", "heart_of_the_dulling");
   private static final ResourceLocation SND_RUMBLE = ResourceLocation.fromNamespaceAndPath("thedulling", "rumble");
   private static final Component MSG_WARN_OFF = Component.literal("A WISE CHOICE, HERETIC.");
   private static final Component MSG_PRE_SPAWN = Component.literal("HERETIC, YOU WILL NOT ENTER THE GARDEN");
   private static final String NBT_LEASH_CD = "thedulling_skycaller_leash_cd";
   private static final String DATA_NAME = "thedulling_skycaller_global";
   private static int ALIVE_SKYCALLERS = 0;
   private static final ConcurrentMap<ResourceLocation, Set<UUID>> SKYCALLERS_BY_DIM = new ConcurrentHashMap<>();
   private static final long LEVEL_CHECK_PERIOD = 10L;
   private static final ConcurrentMap<ResourceLocation, Long> NEXT_CHECK_TICK = new ConcurrentHashMap<>();
   private static final ConcurrentMap<ResourceLocation, Boolean> LAST_ANY_PLAYERS = new ConcurrentHashMap<>();
   private static final ConcurrentMap<ResourceLocation, Boolean> LAST_ANY_AT_OR_ABOVE = new ConcurrentHashMap<>();

   @SubscribeEvent
   public static void onEntityJoin(EntityJoinLevelEvent e) {
      if (!e.getLevel().isClientSide()) {
         if (e.getLevel() instanceof ServerLevel sLevel) {
            if (isInHeart(sLevel)) {
               if (e.getEntity() instanceof SkycallerEntity sky) {
                  ALIVE_SKYCALLERS++;
                  SKYCALLERS_BY_DIM.computeIfAbsent(sLevel.dimension().location(), k -> Collections.newSetFromMap(new ConcurrentHashMap<>()))
                     .add(sky.getUUID());
               }
            }
         }
      }
   }

   private static boolean tickCooldown(Player p, String key, int resetTicks) {
      CompoundTag tag = p.getPersistentData();
      int cd = tag.getInt(key);
      if (cd > 0) {
         tag.putInt(key, cd - 1);
         return false;
      } else {
         tag.putInt(key, resetTicks);
         return true;
      }
   }

   @SubscribeEvent
   public static void onEntityLeave(EntityLeaveLevelEvent e) {
      if (!e.getLevel().isClientSide()) {
         if (e.getLevel() instanceof ServerLevel sLevel) {
            if (isInHeart(sLevel)) {
               if (e.getEntity() instanceof SkycallerEntity sky) {
                  if (ALIVE_SKYCALLERS > 0) {
                     ALIVE_SKYCALLERS--;
                  }

                  Set<UUID> set = SKYCALLERS_BY_DIM.get(sLevel.dimension().location());
                  if (set != null) {
                     set.remove(sky.getUUID());
                  }
               }
            }
         }
      }
   }

   private static boolean bossExistsFast() {
      return ALIVE_SKYCALLERS > 0;
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent e) {
      if (e.phase == Phase.END) {
         PerfProbe.begin("Skycaller.onPlayerTick");

         try {
            Player player = e.player;
            Level level = player.level();
            if (level.isClientSide) {
               return;
            }

            if (!(level instanceof ServerLevel sLevel)) {
               return;
            }

            if (!isInHeart(sLevel)) {
               return;
            }

            boolean globallyDefeated = SkycallerAscensionHandler.SkycallerGlobalData.get(sLevel.getServer()).defeated;
            if (player.isCreative() || player.isSpectator()) {
               clearPending(player);
               return;
            }

            if (globallyDefeated) {
               clearHereticEffect(player);
               if (player instanceof ServerPlayer sp) {
                  sendShakeStop(sp);
               }

               clearPending(player);
               return;
            }

            if (!bossExistsFast() && !isPending(player) && player.getY() < 400.0 && player.getY() < 512.0) {
               return;
            }

            if (player.getY() >= 512.0 && ThedullingModMobEffects.HERETIC.get() != null) {
               MobEffectInstance cur = player.getEffect((MobEffect)ThedullingModMobEffects.HERETIC.get());
               if (cur == null || cur.getDuration() < 60) {
                  player.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), 200, 0, false, true, true));
               }
            }

            if (player.getY() >= 390.0 && tickCooldown(player, "thedulling_skycaller_leash_cd", 10)) {
               PerfProbe.begin("Skycaller.leashNearest");

               try {
                  SkycallerEntity boss = getNearestSkycaller(sLevel, player.position(), 256.0);
                  if (boss != null) {
                     double d2 = boss.distanceToSqr(player);
                     if (d2 > 6400.0) {
                        RandomSource rng = player.getRandom();
                        double ang = rng.nextDouble() * Math.PI * 2.0;
                        double dist = Mth.lerp(rng.nextDouble(), 12.0, 24.0);
                        double nx = player.getX() + Math.cos(ang) * dist;
                        double nz = player.getZ() + Math.sin(ang) * dist;
                        double ny = player.getY() - 3.0 + rng.nextDouble() * 6.0;
                        boss.teleportTo(nx, ny, nz);
                        Vec3 dir = player.position().subtract(boss.position());
                        float yaw = (float)(Math.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
                        boss.setYRot(yaw);
                        boss.setYHeadRot(yaw);
                        boss.setDeltaMovement(Vec3.ZERO);
                     }
                  }
               } finally {
                  PerfProbe.end("Skycaller.leashNearest");
               }
            }

            if (player.getY() < 390.0) {
               boolean hadPending = isPending(player);
               boolean bossWasClose = cachedNearbyBoss(player, level, player.position(), 64.0);
               if (hadPending) {
                  if (player instanceof ServerPlayer sp) {
                     sendShakeStop(sp);
                  }

                  clearPending(player);
               }

               if (despawnNearbySkycallers(sLevel, player.position(), 64.0)) {
                  if (!bossWasClose) {
                     player.sendSystemMessage(MSG_WARN_OFF);
                     return;
                  }
               } else if (hadPending) {
                  player.sendSystemMessage(MSG_WARN_OFF);
                  return;
               }

               return;
            }

            if (bossExistsFast() || cachedNearbyBoss(player, level, player.position(), 64.0)) {
               if (isPending(player) && player instanceof ServerPlayer sp) {
                  sendShakeStop(sp);
               }

               clearPending(player);
               return;
            }

            if (!isPending(player)) {
               if (player.getY() >= 400.0 && !bossExistsFast()) {
                  startSequence(sLevel, player);
               }

               return;
            }

            int ticksLeft = getPendingTicks(player);
            if (ticksLeft > 0) {
               if (ticksLeft == 100) {
                  player.sendSystemMessage(MSG_PRE_SPAWN);
               }

               if (ticksLeft % 40 == 0) {
                  level.playSound(null, player.blockPosition(), (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SND_RUMBLE), SoundSource.PLAYERS, 1.0F, 1.0F);
               }

               setPendingTicks(player, ticksLeft - 1);
               return;
            }

            if (!bossExistsFast()) {
               spawnSkycallerNear(sLevel, player);
            }

            clearPending(player);
         } finally {
            PerfProbe.end("Skycaller.onPlayerTick");
         }
      }
   }

   public static boolean isGloballyDefeated(ServerLevel level) {
      return SkycallerAscensionHandler.SkycallerGlobalData.get(level.getServer()).defeated;
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent e) {
      if (e.phase == Phase.END) {
         if (e.level instanceof ServerLevel sLevel) {
            if (isInHeart(sLevel)) {
               PerfProbe.begin("Skycaller.onLevelTick");

               try {
                  if (bossExistsFast()) {
                     long now = sLevel.getGameTime();
                     ResourceLocation dimKey = sLevel.dimension().location();
                     long next = NEXT_CHECK_TICK.getOrDefault(dimKey, 0L);
                     if (now < next) {
                        return;
                     }

                     NEXT_CHECK_TICK.put(dimKey, Long.valueOf(now + 10L));
                     List<ServerPlayer> players = sLevel.players();
                     boolean anyPlayersInDim = !players.isEmpty();
                     boolean anyAtOrAboveBand = false;

                     for (ServerPlayer p : players) {
                        if (!p.isSpectator() && !p.isCreative() && p.getY() >= 390.0) {
                           anyAtOrAboveBand = true;
                           break;
                        }
                     }

                     boolean prevAnyPlayers = LAST_ANY_PLAYERS.getOrDefault(dimKey, false);
                     boolean prevAnyAtOrAbove = LAST_ANY_AT_OR_ABOVE.getOrDefault(dimKey, false);
                     LAST_ANY_PLAYERS.put(dimKey, Boolean.valueOf(anyPlayersInDim));
                     LAST_ANY_AT_OR_ABOVE.put(dimKey, Boolean.valueOf(anyAtOrAboveBand));
                     if (anyPlayersInDim) {
                        if (!anyAtOrAboveBand && (prevAnyAtOrAbove || ALIVE_SKYCALLERS > 0)) {
                           despawnAllSkycallers(sLevel);
                        }

                        return;
                     }

                     despawnAllSkycallers(sLevel);
                     return;
                  }

                  ResourceLocation dimKeyx = sLevel.dimension().location();
                  List<ServerPlayer> players = sLevel.players();
                  boolean anyPlayersInDim = !players.isEmpty();
                  boolean anyAtOrAboveBand = false;

                  for (ServerPlayer px : players) {
                     if (!px.isSpectator() && !px.isCreative() && px.getY() >= 390.0) {
                        anyAtOrAboveBand = true;
                        break;
                     }
                  }

                  LAST_ANY_PLAYERS.put(dimKeyx, Boolean.valueOf(anyPlayersInDim));
                  LAST_ANY_AT_OR_ABOVE.put(dimKeyx, Boolean.valueOf(anyAtOrAboveBand));
               } finally {
                  PerfProbe.end("Skycaller.onLevelTick");
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent e) {
      if (e.getEntity() instanceof SkycallerEntity sky) {
         Level level = sky.level();
         if (!level.isClientSide) {
            ServerLevel sLevel = (ServerLevel)level;
            SkycallerAscensionHandler.SkycallerGlobalData data = SkycallerAscensionHandler.SkycallerGlobalData.get(sLevel.getServer());
            if (!data.defeated) {
               data.defeated = true;
               data.setDirty();

               for (ServerPlayer p : sLevel.players()) {
                  clearHereticEffect(p);
                  if (isPending(p)) {
                     sendShakeStop(p);
                  }

                  clearPending(p);
               }
            }
         }
      }
   }

   private static void clearHereticEffect(Player p) {
      if (ThedullingModMobEffects.HERETIC.get() != null) {
         p.removeEffect((MobEffect)ThedullingModMobEffects.HERETIC.get());
      }
   }

   @SubscribeEvent
   public static void onBlockBreak(BreakEvent e) {
      if (e.getLevel() instanceof ServerLevel sLevel) {
         if (isInHeart(sLevel)) {
            SkycallerAscensionHandler.SkycallerGlobalData data = SkycallerAscensionHandler.SkycallerGlobalData.get(sLevel.getServer());
            if (!data.defeated) {
               Player p = e.getPlayer();
               if (p != null) {
                  if (!p.isCreative() && !p.isSpectator()) {
                     Block broken = e.getState().getBlock();
                     boolean isDullBloom = broken == ThedullingModBlocks.DULLBLOOM.get();
                     boolean isBloomstone = broken == ThedullingModBlocks.BLOOMSTONE.get();
                     if (isDullBloom || isBloomstone) {
                        e.setCanceled(true);
                        p.displayClientMessage(Component.literal("A ward binds the bloom until the Skycaller falls."), true);
                     }
                  }
               }
            }
         }
      }
   }

   private static void startSequence(ServerLevel level, Player player) {
      setPending(player, true);
      setPendingTicks(player, 300);
      level.playSound(null, player.blockPosition(), (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(SND_RUMBLE), SoundSource.PLAYERS, 1.0F, 1.0F);
      if (player instanceof ServerPlayer sp) {
         sendShakeStart(sp, 300, 0.9F);
      }
   }

   private static void spawnSkycallerNear(ServerLevel level, Player target) {
      PerfProbe.begin("Skycaller.spawnSkycallerNear");

      try {
         if (!bossExistsFast()) {
            spawnEffectLightning(level, target.position());
            spawnEffectLightning(level, target.position().add(2.0, 0.0, 2.0));
            spawnEffectLightning(level, target.position().add(-2.0, 0.0, -2.0));
            PerfProbe.count("Skycaller.spawn.lightningBursts", 3L);
            Vec3 base = target.position();
            RandomSource rng = target.getRandom();

            for (int i = 0; i < 24; i++) {
               double ang = rng.nextDouble() * Math.PI * 2.0;
               double dist = Mth.lerp(rng.nextDouble(), 12.0, 24.0);
               double sx = base.x + Math.cos(ang) * dist;
               double sz = base.z + Math.sin(ang) * dist;
               double sy = base.y - 4.0 + rng.nextDouble() * 4.0;
               BlockPos o = BlockPos.containing(sx - 1.0, sy, sz - 1.0);
               if (isClearAirCube(level, o, 3, 3, 3)) {
                  SkycallerEntity boss = (SkycallerEntity)((EntityType)ThedullingModEntities.SKYCALLER.get()).create(level);
                  if (boss != null) {
                     boss.moveTo(sx, sy, sz, 0.0F, 0.0F);
                     Vec3 dir = target.position().subtract(boss.position());
                     float yaw = (float)(Math.atan2(dir.z, dir.x) * (180.0 / Math.PI)) - 90.0F;
                     boss.setYRot(yaw);
                     boss.setYHeadRot(yaw);
                     level.addFreshEntity(boss);
                     spawnEffectLightning(level, boss.position());
                     PerfProbe.count("Skycaller.spawn.success", 1L);
                     if (target instanceof ServerPlayer sp) {
                        sendShakeStop(sp);
                     }

                     return;
                  }

                  return;
               }
            }

            double sy = base.y + 6.0;
            BlockPos fallback = BlockPos.containing(base.x - 1.0, sy, base.z - 1.0);
            if (isClearAirCube(level, fallback, 3, 3, 3)) {
               SkycallerEntity boss = (SkycallerEntity)((EntityType)ThedullingModEntities.SKYCALLER.get()).create(level);
               if (boss != null) {
                  boss.moveTo(base.x, sy, base.z, 0.0F, 0.0F);
                  level.addFreshEntity(boss);
                  spawnEffectLightning(level, boss.position());
                  PerfProbe.count("Skycaller.spawn.successFallback", 1L);
                  if (target instanceof ServerPlayer sp) {
                     sendShakeStop(sp);
                  }
               }
            }
         }
      } finally {
         PerfProbe.end("Skycaller.spawnSkycallerNear");
      }
   }

   private static boolean cachedNearbyBoss(Player p, Level level, Vec3 center, double r) {
      int cd = p.getPersistentData().getInt("thedulling_skycaller_nearby_cd");
      if (cd > 0) {
         p.getPersistentData().putInt("thedulling_skycaller_nearby_cd", cd - 1);
         PerfProbe.count("Skycaller.nearbyCache.hit", 1L);
         return p.getPersistentData().getBoolean("thedulling_skycaller_nearby_present");
      } else {
         PerfProbe.count("Skycaller.nearbyCache.miss", 1L);
         boolean present = bossNearby(level, center, r);
         p.getPersistentData().putBoolean("thedulling_skycaller_nearby_present", present);
         p.getPersistentData().putInt("thedulling_skycaller_nearby_cd", 5);
         return present;
      }
   }

   private static void sendShakeStart(ServerPlayer p, int ticks, float intensity) {
      ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> p), new ScreenShakeS2CPacket(ticks, intensity));
   }

   private static void sendShakeStop(ServerPlayer p) {
      ThedullingMod.PACKET_HANDLER.send(PacketDistributor.PLAYER.with(() -> p), new ScreenShakeStopS2CPacket());
   }

   private static boolean bossNearby(Level level, Vec3 center, double r) {
      PerfProbe.begin("Skycaller.scan.bossNearby");

      boolean var6;
      try {
         AABB box = new AABB(center.x - r, center.y - r, center.z - r, center.x + r, center.y + r, center.z + r);
         List<SkycallerEntity> found = level.getEntitiesOfClass(SkycallerEntity.class, box, Entity::isAlive);
         PerfProbe.count("Skycaller.scan.bossNearby.entities", (long)found.size());
         var6 = !found.isEmpty();
      } finally {
         PerfProbe.end("Skycaller.scan.bossNearby");
      }

      return var6;
   }

   private static SkycallerEntity getNearestSkycaller(ServerLevel level, Vec3 center, double r) {
      PerfProbe.begin("Skycaller.scan.getNearest");

      SkycallerEntity var16;
      try {
         AABB box = new AABB(center.x - r, center.y - r, center.z - r, center.x + r, center.y + r, center.z + r);
         List<SkycallerEntity> list = level.getEntitiesOfClass(SkycallerEntity.class, box, Entity::isAlive);
         PerfProbe.count("Skycaller.scan.getNearest.entities", (long)list.size());
         SkycallerEntity best = null;
         double bestD2 = Double.MAX_VALUE;

         for (SkycallerEntity s : list) {
            double d2 = s.distanceToSqr(center.x, center.y, center.z);
            if (d2 < bestD2) {
               bestD2 = d2;
               best = s;
            }
         }

         var16 = best;
      } finally {
         PerfProbe.end("Skycaller.scan.getNearest");
      }

      return var16;
   }

   private static boolean despawnNearbySkycallers(ServerLevel level, Vec3 center, double r) {
      PerfProbe.begin("Skycaller.despawnNearby");

      int n;
      try {
         AABB box = new AABB(center.x - r, center.y - r, center.z - r, center.x + r, center.y + r, center.z + r);
         List<SkycallerEntity> list = level.getEntitiesOfClass(SkycallerEntity.class, box, Entity::isAlive);
         PerfProbe.count("Skycaller.despawnNearby.found", (long)list.size());
         if (!list.isEmpty()) {
            n = 0;

            for (SkycallerEntity s : list) {
               s.discard();
               n++;
            }

            PerfProbe.count("Skycaller.despawnNearby.discarded", (long)n);
            return true;
         }

         n = 0;
      } finally {
         PerfProbe.end("Skycaller.despawnNearby");
      }

      return (boolean)n;
   }

   private static void despawnAllSkycallers(ServerLevel level) {
      PerfProbe.begin("Skycaller.despawnAll");

      try {
         ResourceLocation dimKey = level.dimension().location();
         Set<UUID> set = SKYCALLERS_BY_DIM.get(dimKey);
         if (set == null || set.isEmpty()) {
            PerfProbe.count("Skycaller.despawnAll.found", 0L);
            ALIVE_SKYCALLERS = 0;
            return;
         }

         int n = 0;

         for (Iterator<UUID> it = set.iterator(); it.hasNext(); it.remove()) {
            UUID id = it.next();
            Entity e = level.getEntity(id);
            if (e instanceof SkycallerEntity) {
               SkycallerEntity s = (SkycallerEntity)e;
               if (s.isAlive()) {
                  s.discard();
                  n++;
               }
            }
         }

         PerfProbe.count("Skycaller.despawnAll.discarded", (long)n);
         ALIVE_SKYCALLERS = 0;
      } finally {
         PerfProbe.end("Skycaller.despawnAll");
      }
   }

   private static void spawnEffectLightning(ServerLevel level, Vec3 pos) {
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
      if (bolt != null) {
         bolt.moveTo(pos.x, pos.y, pos.z);
         bolt.setVisualOnly(true);
         level.addFreshEntity(bolt);
      }
   }

   private static boolean isClearAirCube(LevelAccessor level, BlockPos originMinCorner, int w, int h, int d) {
      MutableBlockPos m = new MutableBlockPos();

      for (int dy = 0; dy < h; dy++) {
         for (int dz = 0; dz < d; dz++) {
            for (int dx = 0; dx < w; dx++) {
               m.set(originMinCorner.getX() + dx, originMinCorner.getY() + dy, originMinCorner.getZ() + dz);
               if (!level.isEmptyBlock(m)) {
                  return false;
               }
            }
         }
      }

      return true;
   }

   private static boolean isInHeart(ServerLevel level) {
      return level.dimension().location().equals(DIM_HEART);
   }

   private static boolean isPending(Player p) {
      return p.getPersistentData().getBoolean("thedulling_skycaller_pending");
   }

   private static void setPending(Player p, boolean v) {
      p.getPersistentData().putBoolean("thedulling_skycaller_pending", v);
   }

   private static int getPendingTicks(Player p) {
      return p.getPersistentData().getInt("thedulling_skycaller_pending_ticks");
   }

   private static void setPendingTicks(Player p, int t) {
      p.getPersistentData().putInt("thedulling_skycaller_pending_ticks", t);
   }

   private static void clearPending(Player p) {
      p.getPersistentData().remove("thedulling_skycaller_pending");
      p.getPersistentData().remove("thedulling_skycaller_pending_ticks");
   }

   public static class SkycallerGlobalData extends SavedData {
      public boolean defeated = false;

      public static SkycallerAscensionHandler.SkycallerGlobalData get(MinecraftServer server) {
         ServerLevel storeLevel = server.overworld();
         return (SkycallerAscensionHandler.SkycallerGlobalData)storeLevel.getDataStorage()
            .computeIfAbsent(
               SkycallerAscensionHandler.SkycallerGlobalData::load, SkycallerAscensionHandler.SkycallerGlobalData::new, "thedulling_skycaller_global"
            );
      }

      public static SkycallerAscensionHandler.SkycallerGlobalData load(CompoundTag tag) {
         SkycallerAscensionHandler.SkycallerGlobalData d = new SkycallerAscensionHandler.SkycallerGlobalData();
         d.defeated = tag.getBoolean("defeated");
         return d;
      }

      public CompoundTag save(CompoundTag tag) {
         tag.putBoolean("defeated", this.defeated);
         return tag;
      }
   }
}
