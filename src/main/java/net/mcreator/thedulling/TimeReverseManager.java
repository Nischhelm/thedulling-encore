package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.ServerTickEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteract;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.EntityInteractSpecific;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickBlock;
import net.minecraftforge.event.entity.player.PlayerInteractEvent.RightClickItem;
import net.minecraftforge.event.level.BlockEvent.BreakEvent;
import net.minecraftforge.event.level.BlockEvent.EntityPlaceEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.server.ServerLifecycleHooks;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class TimeReverseManager {
   public static final int DEFAULT_RECORD_TICKS = 400;
   public static final int DEFAULT_PLAYBACK_TICKS = 100;
   private static final int MAX_DAMAGE_RECORDS = 256;
   private static final int MAX_DEATH_RECORDS = 64;
   private static final int MAX_BLOCK_RECORDS = 512;
   private static final int MAX_DEATH_NBT_STRING_CHARS = 32768;
   private static final TagKey<EntityType<?>> TIME_REVERSAL_BLACKLIST = TagKey.create(
      Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "time_reversal_blacklist")
   );
   private static final Map<UUID, TimeReverseManager.Session> SESSIONS = new HashMap<>();

   private TimeReverseManager() {
   }

   public static boolean startTimer(LevelAccessor world, Entity entity) {
      return entity instanceof ServerPlayer serverPlayer ? startTimer(serverPlayer) : false;
   }

   public static boolean startTimer(Entity entity) {
      return entity instanceof ServerPlayer serverPlayer ? startTimer(serverPlayer) : false;
   }

   public static boolean startTimer(ServerPlayer player) {
      return startTimer(player, 400, 100);
   }

   public static boolean startTimer(ServerPlayer player, int recordTicks, int playbackTicks) {
      if (player == null) {
         return false;
      } else if (recordTicks > 0 && playbackTicks > 0) {
         UUID uuid = player.getUUID();
         if (SESSIONS.containsKey(uuid)) {
            return false;
         } else {
            TimeReverseManager.Session session = new TimeReverseManager.Session(uuid, player.level().dimension(), recordTicks, playbackTicks);
            SESSIONS.put(uuid, session);
            playSoundAtPlayer(player, "timestart", 1.0F);
            sendHud(player, 1, recordTicks);
            return true;
         }
      } else {
         return false;
      }
   }

   public static boolean isTimerActive(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         TimeReverseManager.Session session = SESSIONS.get(entity.getUUID());
         return session != null && session.phase == TimeReverseManager.Phase.RECORDING;
      }
   }

   public static boolean isReversing(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         TimeReverseManager.Session session = SESSIONS.get(entity.getUUID());
         return session != null && session.phase == TimeReverseManager.Phase.PLAYBACK;
      }
   }

   public static boolean isActive(Entity entity) {
      return entity == null ? false : SESSIONS.containsKey(entity.getUUID());
   }

   public static boolean forceStop(Entity entity) {
      if (entity == null) {
         return false;
      } else {
         UUID uuid = entity.getUUID();
         TimeReverseManager.Session removed = SESSIONS.remove(uuid);
         if (removed != null && entity instanceof ServerPlayer serverPlayer) {
            sendHud(serverPlayer, 0, 0);
            return true;
         } else {
            return removed != null;
         }
      }
   }

   public static boolean forceStop(UUID playerUuid) {
      if (playerUuid == null) {
         return false;
      } else {
         TimeReverseManager.Session removed = SESSIONS.remove(playerUuid);
         if (removed == null) {
            return false;
         } else {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server == null) {
               return true;
            } else {
               ServerPlayer player = server.getPlayerList().getPlayer(playerUuid);
               if (player != null) {
                  sendHud(player, 0, 0);
               }

               return true;
            }
         }
      }
   }

   public static int getRemainingRecordTicks(Entity entity) {
      if (entity == null) {
         return 0;
      } else {
         TimeReverseManager.Session session = SESSIONS.get(entity.getUUID());
         return session != null && session.phase == TimeReverseManager.Phase.RECORDING ? Math.max(0, session.recordTicks - session.ageTicks) : 0;
      }
   }

   public static int getRemainingPlaybackTicks(Entity entity) {
      if (entity == null) {
         return 0;
      } else {
         TimeReverseManager.Session session = SESSIONS.get(entity.getUUID());
         return session != null && session.phase == TimeReverseManager.Phase.PLAYBACK ? Math.max(0, session.playbackTicks - session.playbackTick) : 0;
      }
   }

   @SubscribeEvent
   public static void onServerTick(ServerTickEvent event) {
      if (event.phase == net.minecraftforge.event.TickEvent.Phase.END) {
         MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
         if (server != null) {
            if (!SESSIONS.isEmpty()) {
               Iterator<Entry<UUID, TimeReverseManager.Session>> iterator = SESSIONS.entrySet().iterator();

               while (iterator.hasNext()) {
                  Entry<UUID, TimeReverseManager.Session> entry = iterator.next();
                  TimeReverseManager.Session session = entry.getValue();
                  ServerPlayer player = server.getPlayerList().getPlayer(session.playerId);
                  if (player == null) {
                     iterator.remove();
                  } else {
                     if (session.phase == TimeReverseManager.Phase.RECORDING) {
                        tickRecording(player, session);
                     } else if (session.phase == TimeReverseManager.Phase.PLAYBACK) {
                        tickPlayback(server, player, session);
                     }

                     if (session.finished) {
                        sendHud(player, 0, 0);
                        iterator.remove();
                     }
                  }
               }
            }
         }
      }
   }

   private static void tickRecording(ServerPlayer player, TimeReverseManager.Session session) {
      if (!player.isAlive() || player.isDeadOrDying() || player.getHealth() <= 0.0F) {
         session.finished = true;
      } else if (!player.level().dimension().equals(session.startDimension)) {
         session.finished = true;
      } else {
         TimeReverseManager.PlayerSnapshot snapshot = TimeReverseManager.PlayerSnapshot.capture(player);
         int inventoryHash = computeInventoryHash(player);
         snapshot.inventoryHash = inventoryHash;
         if (session.snapshots.isEmpty() || inventoryHash != session.lastInventoryHash) {
            snapshot.inventoryNbt = saveInventory(player);
            session.lastInventoryHash = inventoryHash;
         }

         session.snapshots.add(snapshot);
         session.ageTicks++;
         if (session.ageTicks >= session.recordTicks) {
            startPlayback(player, session);
         }
      }
   }

   private static void startPlayback(ServerPlayer player, TimeReverseManager.Session session) {
      if (session.snapshots.isEmpty()) {
         session.finished = true;
      } else {
         session.phase = TimeReverseManager.Phase.PLAYBACK;
         session.playbackTick = 0;
         session.previousPlaybackSnapshotIndex = session.snapshots.size() - 1;
         session.lastAppliedInventoryHash = Integer.MIN_VALUE;
         playSoundAtPlayer(player, "timefinish", 1.0F);
         sendHud(player, 2, session.playbackTicks);
      }
   }

   private static void tickPlayback(MinecraftServer server, ServerPlayer player, TimeReverseManager.Session session) {
      if (!player.isAlive() || player.isDeadOrDying() || player.getHealth() <= 0.0F) {
         session.finished = true;
      } else if (!player.level().dimension().equals(session.startDimension)) {
         session.finished = true;
      } else if (session.playbackTick >= session.playbackTicks) {
         applySnapshot(player, session, 0);
         spawnReversalParticles(player);
         applyReversalEvents(server, session, session.previousPlaybackSnapshotIndex, 0);
         session.finished = true;
      } else {
         int snapshotIndex = getPlaybackSnapshotIndex(session);
         applySnapshot(player, session, snapshotIndex);
         applyReversalEvents(server, session, session.previousPlaybackSnapshotIndex, snapshotIndex);
         session.previousPlaybackSnapshotIndex = snapshotIndex;
         session.playbackTick++;
      }
   }

   private static int getPlaybackSnapshotIndex(TimeReverseManager.Session session) {
      int snapshotCount = session.snapshots.size();
      if (snapshotCount <= 1) {
         return 0;
      } else if (session.playbackTicks <= 1) {
         return 0;
      } else {
         double progress = (double)session.playbackTick / (double)(session.playbackTicks - 1);
         int index = (int)Math.round((double)(snapshotCount - 1) * (1.0 - progress));
         return Mth.clamp(index, 0, snapshotCount - 1);
      }
   }

   private static void applySnapshot(ServerPlayer player, TimeReverseManager.Session session, int index) {
      if (index >= 0 && index < session.snapshots.size()) {
         TimeReverseManager.PlayerSnapshot snapshot = session.snapshots.get(index);
         player.connection.teleport(snapshot.x, snapshot.y, snapshot.z, snapshot.yRot, snapshot.xRot);
         player.setDeltaMovement(snapshot.dx, snapshot.dy, snapshot.dz);
         player.setYRot(snapshot.yRot);
         player.setXRot(snapshot.xRot);
         player.setYHeadRot(snapshot.yHeadRot);
         player.setYBodyRot(snapshot.yBodyRot);
         player.setOnGround(snapshot.onGround);
         player.setSprinting(snapshot.sprinting);
         player.setShiftKeyDown(snapshot.crouching);
         player.setSwimming(snapshot.swimming);
         player.getInventory().selected = Mth.clamp(snapshot.selectedSlot, 0, 8);
         player.setHealth(Mth.clamp(snapshot.health, 1.0F, player.getMaxHealth()));
         player.setAbsorptionAmount(Math.max(0.0F, snapshot.absorption));
         player.setAirSupply(snapshot.airSupply);
         player.setRemainingFireTicks(snapshot.remainingFireTicks);
         player.fallDistance = snapshot.fallDistance;
         player.getFoodData().setFoodLevel(snapshot.foodLevel);
         player.getFoodData().setSaturation(snapshot.saturationLevel);
         TimeReverseManager.PlayerSnapshot inventorySnapshot = findInventorySnapshotAtOrBefore(session, index);
         if (inventorySnapshot != null && inventorySnapshot.inventoryNbt != null && inventorySnapshot.inventoryHash != session.lastAppliedInventoryHash) {
            player.getInventory().load(inventorySnapshot.inventoryNbt.copy());
            player.inventoryMenu.broadcastChanges();
            session.lastAppliedInventoryHash = inventorySnapshot.inventoryHash;
         }
      }
   }

   private static TimeReverseManager.PlayerSnapshot findInventorySnapshotAtOrBefore(TimeReverseManager.Session session, int index) {
      for (int i = Math.min(index, session.snapshots.size() - 1); i >= 0; i--) {
         TimeReverseManager.PlayerSnapshot snapshot = session.snapshots.get(i);
         if (snapshot.inventoryNbt != null) {
            return snapshot;
         }
      }

      return null;
   }

   private static void spawnReversalParticles(ServerPlayer player) {
      ServerLevel level = player.serverLevel();
      double centerX = player.getX();
      double centerY = player.getY() + (double)player.getBbHeight() * 0.5;
      double centerZ = player.getZ();

      for (int i = 0; i < 10; i++) {
         double ox;
         double oy;
         double oz;
         do {
            ox = (player.getRandom().nextDouble() * 2.0 - 1.0) * 1.5;
            oy = (player.getRandom().nextDouble() * 2.0 - 1.0) * 1.5;
            oz = (player.getRandom().nextDouble() * 2.0 - 1.0) * 1.5;
         } while (ox * ox + oy * oy + oz * oz > 2.25);

         level.sendParticles(
            (SimpleParticleType)ThedullingModParticleTypes.CLOCK_PARTICLE.get(), centerX + ox, centerY + oy, centerZ + oz, 1, 0.0, 0.0, 0.0, 0.0
         );
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBlockBreakRecord(BreakEvent event) {
      if (!event.isCanceled()) {
         if (event.getPlayer() instanceof ServerPlayer player) {
            if (isTimerActive(player)) {
               if (event.getLevel() instanceof ServerLevel level) {
                  TimeReverseManager.Session session = SESSIONS.get(player.getUUID());
                  if (session != null && session.phase == TimeReverseManager.Phase.RECORDING) {
                     if (session.blockRecords.size() < 512) {
                        BlockPos pos = event.getPos();
                        BlockState restoreState = event.getState();
                        CompoundTag blockEntityNbt = saveBlockEntity(level, pos);
                        TimeReverseManager.BlockRecord record = new TimeReverseManager.BlockRecord();
                        record.tick = Mth.clamp(session.ageTicks, 0, Math.max(0, session.recordTicks - 1));
                        record.dimension = level.dimension();
                        record.pos = pos.immutable();
                        record.restoreState = restoreState;
                        record.blockEntityNbt = blockEntityNbt;
                        record.cleanupLikelyDrops = true;
                        session.blockRecords.add(record);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onBlockPlaceRecord(EntityPlaceEvent event) {
      if (!event.isCanceled()) {
         if (event.getEntity() instanceof ServerPlayer player) {
            if (isTimerActive(player)) {
               if (event.getLevel() instanceof ServerLevel level) {
                  TimeReverseManager.Session session = SESSIONS.get(player.getUUID());
                  if (session != null && session.phase == TimeReverseManager.Phase.RECORDING) {
                     if (session.blockRecords.size() < 512) {
                        TimeReverseManager.BlockRecord record = new TimeReverseManager.BlockRecord();
                        record.tick = Mth.clamp(session.ageTicks, 0, Math.max(0, session.recordTicks - 1));
                        record.dimension = level.dimension();
                        record.pos = event.getPos().immutable();
                        record.restoreState = event.getState();
                        record.blockEntityNbt = null;
                        record.cleanupLikelyDrops = false;
                        session.blockRecords.add(record);
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onReversingPlayerHurtProtection(LivingHurtEvent event) {
      Entity hurt = event.getEntity();
      Entity attacker = event.getSource().getEntity();
      if (isReversing(hurt)) {
         event.setCanceled(true);
      } else {
         if (attacker instanceof ServerPlayer serverPlayer && isReversing(serverPlayer)) {
            event.setCanceled(true);
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLivingHurtRecord(LivingHurtEvent event) {
      if (!event.isCanceled()) {
         if (event.getSource().getEntity() instanceof ServerPlayer player) {
            if (isTimerActive(player)) {
               LivingEntity target = event.getEntity();
               if (!(target instanceof ServerPlayer)) {
                  if (!target.getType().is(TIME_REVERSAL_BLACKLIST)) {
                     TimeReverseManager.Session session = SESSIONS.get(player.getUUID());
                     if (session != null && session.phase == TimeReverseManager.Phase.RECORDING) {
                        if (session.damageRecords.size() < 256) {
                           TimeReverseManager.DamageRecord record = new TimeReverseManager.DamageRecord();
                           record.tick = Mth.clamp(session.ageTicks, 0, Math.max(0, session.recordTicks - 1));
                           record.targetUuid = target.getUUID();
                           record.dimension = target.level().dimension();
                           record.healthBefore = target.getHealth();
                           record.damageAmount = event.getAmount();
                           record.x = target.getX();
                           record.y = target.getY();
                           record.z = target.getZ();
                           session.damageRecords.add(record);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent(
      priority = EventPriority.LOWEST
   )
   public static void onLivingDeathRecord(LivingDeathEvent event) {
      if (!event.isCanceled()) {
         if (event.getSource().getEntity() instanceof ServerPlayer player) {
            if (isTimerActive(player)) {
               LivingEntity target = event.getEntity();
               if (!(target instanceof ServerPlayer)) {
                  if (!target.getType().is(TIME_REVERSAL_BLACKLIST)) {
                     TimeReverseManager.Session session = SESSIONS.get(player.getUUID());
                     if (session != null && session.phase == TimeReverseManager.Phase.RECORDING) {
                        if (session.deathRecords.size() < 64) {
                           CompoundTag tag = new CompoundTag();
                           target.saveWithoutId(tag);
                           if (tag.toString().length() <= 32768) {
                              ResourceLocation entityTypeId = BuiltInRegistries.ENTITY_TYPE.getKey(target.getType());
                              if (entityTypeId != null) {
                                 TimeReverseManager.DeathRecord record = new TimeReverseManager.DeathRecord();
                                 record.tick = Mth.clamp(session.ageTicks, 0, Math.max(0, session.recordTicks - 1));
                                 record.originalUuid = target.getUUID();
                                 record.dimension = target.level().dimension();
                                 record.entityType = entityTypeId;
                                 record.entityNbt = tag;
                                 record.x = target.getX();
                                 record.y = target.getY();
                                 record.z = target.getZ();
                                 record.yRot = target.getYRot();
                                 record.xRot = target.getXRot();
                                 record.healthBeforeDeath = findRecentHealthBeforeDamage(
                                    session, target.getUUID(), record.tick, Math.max(1.0F, target.getMaxHealth() * 0.5F)
                                 );
                                 session.deathRecords.add(record);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static float findRecentHealthBeforeDamage(TimeReverseManager.Session session, UUID targetUuid, int tick, float fallback) {
      for (int i = session.damageRecords.size() - 1; i >= 0; i--) {
         TimeReverseManager.DamageRecord record = session.damageRecords.get(i);
         if (record.targetUuid.equals(targetUuid) && Math.abs(record.tick - tick) <= 1) {
            return Math.max(1.0F, record.healthBefore);
         }
      }

      return Math.max(1.0F, fallback);
   }

   private static void applyReversalEvents(MinecraftServer server, TimeReverseManager.Session session, int previousIndex, int currentIndex) {
      if (previousIndex < currentIndex) {
         int swap = previousIndex;
         previousIndex = currentIndex;
         currentIndex = swap;
      }

      applyBlockReversalEvents(server, session, previousIndex, currentIndex);

      for (TimeReverseManager.DeathRecord record : session.deathRecords) {
         if (!record.applied && isRecordCrossed(record.tick, previousIndex, currentIndex)) {
            respawnDeathRecord(server, session, record);
            record.applied = true;
         }
      }

      for (TimeReverseManager.DamageRecord recordx : session.damageRecords) {
         if (!recordx.applied && isRecordCrossed(recordx.tick, previousIndex, currentIndex)) {
            restoreDamageRecord(server, session, recordx);
            recordx.applied = true;
         }
      }
   }

   private static boolean isRecordCrossed(int recordTick, int previousIndex, int currentIndex) {
      return recordTick <= previousIndex && recordTick >= currentIndex;
   }

   private static void restoreDamageRecord(MinecraftServer server, TimeReverseManager.Session session, TimeReverseManager.DamageRecord record) {
      LivingEntity target = findRecordedTarget(server, session, record);
      if (target != null) {
         if (target.isAlive()) {
            float restored = Mth.clamp(record.healthBefore, 1.0F, target.getMaxHealth());
            target.setHealth(restored);
            target.teleportTo(record.x, record.y, record.z);
         }
      }
   }

   private static LivingEntity findRecordedTarget(MinecraftServer server, TimeReverseManager.Session session, TimeReverseManager.DamageRecord record) {
      ServerLevel level = server.getLevel(record.dimension);
      if (level == null) {
         return null;
      } else {
         Entity entity = level.getEntity(record.targetUuid);
         if (!(entity instanceof LivingEntity living)) {
            UUID replacementUuid = session.replacementUuidByOriginalUuid.get(record.targetUuid);
            if (replacementUuid != null) {
               entity = level.getEntity(replacementUuid);
            }
         }

         return entity instanceof LivingEntity ? (LivingEntity)entity : null;
      }
   }

   private static void respawnDeathRecord(MinecraftServer server, TimeReverseManager.Session session, TimeReverseManager.DeathRecord record) {
      ServerLevel level = server.getLevel(record.dimension);
      if (level != null) {
         Optional<EntityType<?>> optionalType = BuiltInRegistries.ENTITY_TYPE.getOptional(record.entityType);
         if (!optionalType.isEmpty()) {
            EntityType<?> type = optionalType.get();
            if (!type.is(TIME_REVERSAL_BLACKLIST)) {
               Entity replacement = type.create(level);
               if (replacement != null) {
                  CompoundTag tag = record.entityNbt.copy();
                  tag.remove("UUID");
                  tag.remove("UUIDMost");
                  tag.remove("UUIDLeast");
                  tag.remove("Passengers");
                  tag.remove("DeathTime");
                  tag.remove("HurtTime");
                  tag.putFloat("Health", Math.max(1.0F, record.healthBeforeDeath));
                  replacement.load(tag);
                  replacement.moveTo(record.x, record.y, record.z, record.yRot, record.xRot);
                  level.addFreshEntity(replacement);
                  if (replacement instanceof LivingEntity livingReplacement) {
                     livingReplacement.setHealth(Mth.clamp(record.healthBeforeDeath, 1.0F, livingReplacement.getMaxHealth()));
                  }

                  session.replacementUuidByOriginalUuid.put(record.originalUuid, replacement.getUUID());
               }
            }
         }
      }
   }

   private static void applyBlockReversalEvents(MinecraftServer server, TimeReverseManager.Session session, int previousIndex, int currentIndex) {
      if (previousIndex < currentIndex) {
         int swap = previousIndex;
         previousIndex = currentIndex;
         currentIndex = swap;
      }

      for (int i = session.blockRecords.size() - 1; i >= 0; i--) {
         TimeReverseManager.BlockRecord record = session.blockRecords.get(i);
         if (!record.applied && isRecordCrossed(record.tick, previousIndex, currentIndex)) {
            restoreBlockRecord(server, record);
            record.applied = true;
         }
      }
   }

   private static void restoreBlockRecord(MinecraftServer server, TimeReverseManager.BlockRecord record) {
      ServerLevel level = server.getLevel(record.dimension);
      if (level != null) {
         if (record.cleanupLikelyDrops) {
            removeLikelyBlockDrops(level, record.pos);
         }

         level.setBlock(record.pos, record.restoreState, 3);
         if (record.blockEntityNbt != null) {
            BlockEntity blockEntity = level.getBlockEntity(record.pos);
            if (blockEntity != null) {
               blockEntity.load(record.blockEntityNbt.copy());
               blockEntity.setChanged();
               level.sendBlockUpdated(record.pos, record.restoreState, record.restoreState, 3);
            }
         }
      }
   }

   private static CompoundTag saveBlockEntity(ServerLevel level, BlockPos pos) {
      BlockEntity blockEntity = level.getBlockEntity(pos);
      return blockEntity == null ? null : blockEntity.saveWithFullMetadata();
   }

   private static void removeLikelyBlockDrops(ServerLevel level, BlockPos pos) {
      AABB box = new AABB(pos).inflate(1.35);

      for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, box, itemx -> itemx.isAlive())) {
         item.discard();
      }
   }

   @SubscribeEvent
   public static void onReversingPlayerAttack(AttackEntityEvent event) {
      if (isReversing(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onReversingRightClickItem(RightClickItem event) {
      if (isReversing(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onReversingRightClickBlock(RightClickBlock event) {
      if (isReversing(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onReversingEntityInteract(EntityInteract event) {
      if (isReversing(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent
   public static void onReversingEntityInteractSpecific(EntityInteractSpecific event) {
      if (isReversing(event.getEntity())) {
         event.setCanceled(true);
      }
   }

   @SubscribeEvent(
      priority = EventPriority.HIGHEST
   )
   public static void onRecordedPlayerDeath(LivingDeathEvent event) {
      if (event.getEntity() instanceof ServerPlayer player) {
         TimeReverseManager.Session session = SESSIONS.get(player.getUUID());
         if (session != null) {
            session.finished = true;
            sendHud(player, 0, 0);
         }
      }
   }

   private static ListTag saveInventory(ServerPlayer player) {
      ListTag tag = new ListTag();
      player.getInventory().save(tag);
      return tag;
   }

   private static int computeInventoryHash(ServerPlayer player) {
      Inventory inventory = player.getInventory();
      int hash = 1;

      for (int i = 0; i < inventory.getContainerSize(); i++) {
         ItemStack stack = inventory.getItem(i);
         hash = 31 * hash + i;
         if (stack.isEmpty()) {
            hash = 31 * hash;
         } else {
            CompoundTag itemTag = new CompoundTag();
            stack.save(itemTag);
            hash = 31 * hash + itemTag.hashCode();
         }
      }

      return hash;
   }

   private static void playSoundAtPlayer(ServerPlayer player, String soundName, float volume) {
      ResourceLocation id = ResourceLocation.fromNamespaceAndPath("thedulling", soundName);
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(id);
      if (sound != null) {
         float pitch = 0.92F + player.getRandom().nextFloat() * 0.16F;
         player.serverLevel().playSound(null, player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
      }
   }

   private static void sendHud(ServerPlayer player, int mode, int durationTicks) {
      if (DullingNetwork.CHANNEL != null) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new TimeReverseSyncS2CPacket(mode, durationTicks));
      }
   }

   private static final class BlockRecord {
      private int tick;
      private ResourceKey<Level> dimension;
      private BlockPos pos;
      private BlockState restoreState;
      private CompoundTag blockEntityNbt;
      private boolean cleanupLikelyDrops;
      private boolean applied = false;
   }

   private static final class DamageRecord {
      private int tick;
      private UUID targetUuid;
      private ResourceKey<Level> dimension;
      private float healthBefore;
      private float damageAmount;
      private double x;
      private double y;
      private double z;
      private boolean applied = false;
   }

   private static final class DeathRecord {
      private int tick;
      private UUID originalUuid;
      private ResourceKey<Level> dimension;
      private ResourceLocation entityType;
      private CompoundTag entityNbt;
      private double x;
      private double y;
      private double z;
      private float yRot;
      private float xRot;
      private float healthBeforeDeath;
      private boolean applied = false;
   }

   private static enum Phase {
      RECORDING,
      PLAYBACK;
   }

   private static final class PlayerSnapshot {
      private double x;
      private double y;
      private double z;
      private double dx;
      private double dy;
      private double dz;
      private float xRot;
      private float yRot;
      private float yHeadRot;
      private float yBodyRot;
      private boolean onGround;
      private boolean sprinting;
      private boolean crouching;
      private boolean swimming;
      private int selectedSlot;
      private float health;
      private float absorption;
      private int airSupply;
      private int remainingFireTicks;
      private float fallDistance;
      private int foodLevel;
      private float saturationLevel;
      private int inventoryHash = Integer.MIN_VALUE;
      private ListTag inventoryNbt;

      private static TimeReverseManager.PlayerSnapshot capture(ServerPlayer player) {
         TimeReverseManager.PlayerSnapshot snapshot = new TimeReverseManager.PlayerSnapshot();
         snapshot.x = player.getX();
         snapshot.y = player.getY();
         snapshot.z = player.getZ();
         snapshot.dx = player.getDeltaMovement().x;
         snapshot.dy = player.getDeltaMovement().y;
         snapshot.dz = player.getDeltaMovement().z;
         snapshot.xRot = player.getXRot();
         snapshot.yRot = player.getYRot();
         snapshot.yHeadRot = player.getYHeadRot();
         snapshot.yBodyRot = player.yBodyRot;
         snapshot.onGround = player.onGround();
         snapshot.sprinting = player.isSprinting();
         snapshot.crouching = player.isShiftKeyDown();
         snapshot.swimming = player.isSwimming();
         snapshot.selectedSlot = player.getInventory().selected;
         snapshot.health = player.getHealth();
         snapshot.absorption = player.getAbsorptionAmount();
         snapshot.airSupply = player.getAirSupply();
         snapshot.remainingFireTicks = player.getRemainingFireTicks();
         snapshot.fallDistance = player.fallDistance;
         snapshot.foodLevel = player.getFoodData().getFoodLevel();
         snapshot.saturationLevel = player.getFoodData().getSaturationLevel();
         return snapshot;
      }
   }

   private static final class Session {
      private final UUID playerId;
      private final ResourceKey<Level> startDimension;
      private final int recordTicks;
      private final int playbackTicks;
      private final ArrayList<TimeReverseManager.PlayerSnapshot> snapshots = new ArrayList<>();
      private final ArrayList<TimeReverseManager.DamageRecord> damageRecords = new ArrayList<>();
      private final ArrayList<TimeReverseManager.DeathRecord> deathRecords = new ArrayList<>();
      private final ArrayList<TimeReverseManager.BlockRecord> blockRecords = new ArrayList<>();
      private final Map<UUID, UUID> replacementUuidByOriginalUuid = new HashMap<>();
      private TimeReverseManager.Phase phase = TimeReverseManager.Phase.RECORDING;
      private int ageTicks = 0;
      private int playbackTick = 0;
      private int previousPlaybackSnapshotIndex = 0;
      private boolean finished = false;
      private int lastInventoryHash = Integer.MIN_VALUE;
      private int lastAppliedInventoryHash = Integer.MIN_VALUE;

      private Session(UUID playerId, ResourceKey<Level> startDimension, int recordTicks, int playbackTicks) {
         this.playerId = playerId;
         this.startDimension = startDimension;
         this.recordTicks = recordTicks;
         this.playbackTicks = playbackTicks;
      }
   }
}
