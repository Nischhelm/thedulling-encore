package net.mcreator.thedulling;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.LevelTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class AdapticonDeathAttackManager {
   public static final int BUILDUP_TICKS = 1200;
   public static final int IMPLODE_TICKS = 20;
   public static final int BLAST_WAVE_TICKS = 140;
   public static final int POST_BLAST_FADE_TICKS = 120;
   public static final int TOTAL_TICKS = 1460;
   public static final double BLAST_RADIUS = 128.0;
   public static final int MAX_CRATER_DEPTH = 24;
   public static final float MAX_BUILDUP_VISUAL_RADIUS = 64.0F;
   public static final float MIN_IMPLODE_VISUAL_RADIUS = 3.25F;
   public static final float MAX_EXPLOSION_VISUAL_RADIUS = 240.0F;
   public static final float POST_EXPLOSION_EXTRA_GROWTH = 28.0F;
   private static final int MAX_BLOCK_BREAKS_PER_TICK = 3072;
   private static final float BUILDUP_SHAKE_INTENSITY = 1.35F;
   private static final float IMPLODE_SHAKE_INTENSITY = 2.8F;
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceKey<DamageType> FUSION_DAMAGE = ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "fusion_damage"));
   private static final Map<ResourceKey<Level>, List<AdapticonDeathAttackManager.ActiveAttack>> ACTIVE_BY_DIMENSION = new HashMap<>();

   private AdapticonDeathAttackManager() {
   }

   private static void sendScreenShake(ServerLevel level, int ticks, float intensity) {
      if (ticks > 0 && !(intensity <= 0.0F)) {
         for (ServerPlayer player : level.players()) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(ticks, intensity));
         }
      }
   }

   public static void start(ServerLevel level, Vec3 origin, Entity owner) {
      AdapticonDeathAttackManager.ActiveAttack attack = new AdapticonDeathAttackManager.ActiveAttack(
         UUID.randomUUID(),
         origin,
         owner == null ? null : owner.getUUID(),
         level.dimension(),
         level.getHeight(Types.WORLD_SURFACE, Mth.floor(origin.x), Mth.floor(origin.z)) - 1
      );
      ACTIVE_BY_DIMENSION.computeIfAbsent(level.dimension(), k -> new ArrayList<>()).add(attack);
      playGlobalFusionSound(level, origin);
      sendScreenShake(level, 1180, 1.35F);
      DullingNetwork.CHANNEL
         .send(PacketDistributor.ALL.noArg(), new AdapticonDeathAttackStartS2CPacket(attack.id, level.dimension().location(), origin.x, origin.y, origin.z));
   }

   private static void playGlobalFusionSound(ServerLevel level, Vec3 origin) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "fusionreaction"));
      if (sound != null) {
         for (ServerPlayer player : level.players()) {
            player.playNotifySound(sound, SoundSource.MASTER, 1.35F, 1.0F);
         }
      }
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<AdapticonDeathAttackManager.ActiveAttack> active = ACTIVE_BY_DIMENSION.get(level.dimension());
            if (active != null && !active.isEmpty()) {
               Iterator<AdapticonDeathAttackManager.ActiveAttack> it = active.iterator();

               while (it.hasNext()) {
                  AdapticonDeathAttackManager.ActiveAttack attack = it.next();
                  attack.tick(level);
                  if (attack.finished()) {
                     it.remove();
                  }
               }

               if (active.isEmpty()) {
                  ACTIVE_BY_DIMENSION.remove(level.dimension());
               }
            }
         }
      }
   }

   private static boolean isValidFusionTarget(LivingEntity entity, UUID ownerUuid) {
      if (entity == null || !entity.isAlive() || entity.isRemoved()) {
         return false;
      } else if (ownerUuid != null && ownerUuid.equals(entity.getUUID())) {
         return false;
      } else if (entity.getType().is(DULL_ENTITY_TAG)) {
         return false;
      } else {
         if (entity instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
         }

         return !entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            || entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()) == null
            || !(entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0);
      }
   }

   private static DamageSource makeFusionDamageSource(ServerLevel level, Entity owner) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(FUSION_DAMAGE), owner, owner);
   }

   private static int shellForDistance(double distance) {
      int shell = (int)Math.floor(distance / 128.0 * 140.0);
      return Mth.clamp(shell, 0, 139);
   }

   private static double blastFrontRadiusForShell(int shell) {
      double progress = (double)(shell + 1) / 140.0;
      return 128.0 * progress;
   }

   private static final class ActiveAttack {
      private final UUID id;
      private final Vec3 origin;
      private final UUID ownerUuid;
      private final ResourceKey<Level> dimension;
      private final int centerSurfaceY;
      private boolean implodeShakeSent = false;
      private int age = 0;
      private boolean impactPrepared = false;
      private final List<LivingEntity>[] entityShells = new ArrayList[140];
      private final ArrayList<LivingEntity> pendingTargets = new ArrayList<>();
      private final HashSet<UUID> hitTargets = new HashSet<>();
      private final List<AdapticonDeathAttackManager.ColumnWork>[] craterShells = new ArrayList[140];
      private final ArrayDeque<AdapticonDeathAttackManager.ColumnWork> craterQueue = new ArrayDeque<>();
      private int craterShellsQueuedThrough = -1;

      private ActiveAttack(UUID id, Vec3 origin, UUID ownerUuid, ResourceKey<Level> dimension, int centerSurfaceY) {
         this.id = id;
         this.origin = origin;
         this.ownerUuid = ownerUuid;
         this.dimension = dimension;
         this.centerSurfaceY = centerSurfaceY;

         for (int i = 0; i < 140; i++) {
            this.entityShells[i] = new ArrayList<>();
            this.craterShells[i] = new ArrayList<>();
         }
      }

      private void tick(ServerLevel level) {
         this.age++;
         if (!this.implodeShakeSent && this.age >= 1180) {
            this.implodeShakeSent = true;
            AdapticonDeathAttackManager.sendScreenShake(level, 20, 2.8F);
         }

         if (!this.impactPrepared && this.age >= 1200) {
            this.prepareImpact(level);
         }

         if (this.impactPrepared) {
            int activeShell = Mth.clamp(this.age - 1200, 0, 139);

            while (this.craterShellsQueuedThrough < activeShell) {
               this.craterShellsQueuedThrough++;
               this.craterQueue.addAll(this.craterShells[this.craterShellsQueuedThrough]);
               this.pendingTargets.addAll(this.entityShells[this.craterShellsQueuedThrough]);
            }

            this.processPendingDamage(level, activeShell);
            this.processCraterQueue(level);
         }
      }

      private void prepareImpact(ServerLevel level) {
         this.impactPrepared = true;
         AABB damageBox = new AABB(
            this.origin.x - 128.0, this.origin.y - 128.0, this.origin.z - 128.0, this.origin.x + 128.0, this.origin.y + 128.0, this.origin.z + 128.0
         );

         for (LivingEntity target : level.getEntitiesOfClass(
            LivingEntity.class, damageBox, entity -> AdapticonDeathAttackManager.isValidFusionTarget(entity, this.ownerUuid)
         )) {
            double distance = target.position().distanceTo(this.origin);
            if (!(distance > 128.0)) {
               this.entityShells[AdapticonDeathAttackManager.shellForDistance(distance)].add(target);
            }
         }

         int centerX = Mth.floor(this.origin.x);
         int centerZ = Mth.floor(this.origin.z);
         int radiusInt = 128;

         for (int dx = -radiusInt; dx <= radiusInt; dx++) {
            for (int dz = -radiusInt; dz <= radiusInt; dz++) {
               double horizontalDistance = Math.sqrt((double)(dx * dx + dz * dz));
               if (!(horizontalDistance > 128.0)) {
                  double rNorm = horizontalDistance / 128.0;
                  int depth = (int)Math.floor(24.0 * (1.0 - rNorm * rNorm));
                  if (depth > 0) {
                     int worldX = centerX + dx;
                     int worldZ = centerZ + dz;
                     int topY = level.getHeight(Types.WORLD_SURFACE, worldX, worldZ) - 1;
                     int floorY = Math.max(level.getMinBuildHeight(), this.centerSurfaceY - depth);
                     if (topY >= floorY) {
                        this.craterShells[AdapticonDeathAttackManager.shellForDistance(horizontalDistance)]
                           .add(new AdapticonDeathAttackManager.ColumnWork(worldX, worldZ, topY, floorY));
                     }
                  }
               }
            }
         }
      }

      private void processPendingDamage(ServerLevel level, int activeShell) {
         if (!this.pendingTargets.isEmpty()) {
            Entity owner = this.ownerUuid == null ? null : level.getEntity(this.ownerUuid);
            DamageSource damageSource = AdapticonDeathAttackManager.makeFusionDamageSource(level, owner);
            double frontRadius = AdapticonDeathAttackManager.blastFrontRadiusForShell(activeShell);
            Iterator<LivingEntity> it = this.pendingTargets.iterator();

            while (it.hasNext()) {
               LivingEntity target = it.next();
               if (target != null && !target.isRemoved() && target.isAlive()) {
                  if (this.hitTargets.contains(target.getUUID())) {
                     it.remove();
                  } else if (!AdapticonDeathAttackManager.isValidFusionTarget(target, this.ownerUuid)) {
                     it.remove();
                  } else {
                     double currentDistance = target.position().distanceTo(this.origin);
                     if (currentDistance > 132.0) {
                        it.remove();
                     } else if (currentDistance <= frontRadius) {
                        this.hitTargets.add(target.getUUID());
                        target.hurt(damageSource, target.getMaxHealth() * 4.0F);
                        it.remove();
                     }
                  }
               } else {
                  it.remove();
               }
            }
         }
      }

      private void processCraterQueue(ServerLevel level) {
         if (!this.craterQueue.isEmpty()) {
            if (!level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
               this.craterQueue.clear();
            } else {
               int brokenThisTick = 0;

               while (!this.craterQueue.isEmpty() && brokenThisTick < 3072) {
                  AdapticonDeathAttackManager.ColumnWork work = this.craterQueue.peek();
                  if (work.currentY < work.floorY) {
                     this.craterQueue.poll();
                  } else {
                     BlockPos pos = new BlockPos(work.x, work.currentY, work.z);
                     work.currentY--;
                     BlockState state = level.getBlockState(pos);
                     if (!state.isAir()) {
                        BlockEntity blockEntity = level.getBlockEntity(pos);
                        if (blockEntity == null && !(state.getDestroySpeed(level, pos) < 0.0F)) {
                           level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                           brokenThisTick++;
                        }
                     }
                  }
               }
            }
         }
      }

      private boolean finished() {
         return this.age >= 1460 && this.craterQueue.isEmpty() && this.pendingTargets.isEmpty();
      }
   }

   private static final class ColumnWork {
      private final int x;
      private final int z;
      private final int floorY;
      private int currentY;

      private ColumnWork(int x, int z, int topY, int floorY) {
         this.x = x;
         this.z = z;
         this.currentY = topY;
         this.floorY = floorY;
      }
   }
}
