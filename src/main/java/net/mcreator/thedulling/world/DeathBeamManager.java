package net.mcreator.thedulling.world;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.network.DeathBeamPackets;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.BaseFireBlock;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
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
public class DeathBeamManager {
   private static final Map<ResourceKey<Level>, List<DeathBeamManager.BeamInstance>> ACTIVE = new HashMap<>();
   private static final ResourceKey<DamageType> PLASMA_DAMAGE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "plasma_damage")
   );
   private static final TagKey<EntityType<?>> DULL_ENTITY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private static final ResourceLocation ENERGY_CHARGE_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "energycharge");
   private static final int MAX_WEAK_BLOCK_BREAKS_PER_PULSE = 8;
   private static final int BLOCK_BREAK_FLAME_PARTICLE_COUNT = 2;
   private static final int ENTITY_TRACK_INITIAL_DELAY_TICKS = 10;
   private static final double ENTITY_TRACK_OFFSET_MIN_DEG = 10.0;
   private static final double ENTITY_TRACK_OFFSET_MAX_DEG = 15.0;
   public static final Vec3 DEFAULT_DOWN = new Vec3(0.0, -1.0, 0.0);
   public static final Vec3 WORLD_UP = new Vec3(0.0, 1.0, 0.0);
   public static final Vec3 WORLD_X = new Vec3(1.0, 0.0, 0.0);
   public boolean impactActive = false;
   public Vec3 impactPos = Vec3.ZERO;

   public static DeathBeamManager.BeamInstance start(ServerLevel level, Vec3 initialOrigin, DeathBeamManager.Settings settings) {
      DeathBeamManager.Settings built = settings == null ? new DeathBeamManager.Settings() : settings;
      DeathBeamManager.BeamInstance beam = new DeathBeamManager.BeamInstance(level, initialOrigin, built);
      listFor(level).add(beam);
      playBeamSpawnSound(level, beam.lastOrigin);
      syncBeam(level, beam);
      return beam;
   }

   public static List<DeathBeamManager.BeamInstance> getActiveBeams(ServerLevel level) {
      List<DeathBeamManager.BeamInstance> list = ACTIVE.get(level.dimension());
      return list == null ? Collections.emptyList() : Collections.unmodifiableList(list);
   }

   public static void clear(ServerLevel level) {
      List<DeathBeamManager.BeamInstance> list = ACTIVE.get(level.dimension());
      if (list != null) {
         for (DeathBeamManager.BeamInstance beam : list) {
            removeBeam(level, beam);
         }

         list.clear();
      }
   }

   public static Vec3 playerEyeOrigin(ServerPlayer player) {
      return player.getEyePosition();
   }

   public static Vec3 directionAtAngleFromAxis(Vec3 axis, double angleDeg) {
      Vec3 nAxis = normalizeOr(axis, WORLD_UP);
      Vec3 perp = safePerpendicular(nAxis);
      double rad = Math.toRadians(angleDeg);
      double cos = Math.cos(rad);
      double sin = Math.sin(rad);
      return normalizeOr(nAxis.scale(cos).add(perp.scale(sin)), nAxis);
   }

   public static Vec3 sweepBaseDirection(Vec3 axis) {
      Vec3 nAxis = normalizeOr(axis, WORLD_UP);
      Vec3 projected = DEFAULT_DOWN.subtract(nAxis.scale(DEFAULT_DOWN.dot(nAxis)));
      if (projected.lengthSqr() < 1.0E-8) {
         projected = safePerpendicular(nAxis);
      }

      return normalizeOr(projected, safePerpendicular(nAxis));
   }

   public static DeathBeamManager.OriginController fixedOrigin(Vec3 origin) {
      Vec3 frozen = origin == null ? Vec3.ZERO : origin;
      return (level, beam) -> frozen;
   }

   public static DeathBeamManager.OriginController followEntity(Entity entity, Vec3 offset) {
      Vec3 localOffset = offset == null ? Vec3.ZERO : offset;
      return (level, beam) -> entity != null && entity.isAlive() && entity.level() == level ? entity.position().add(localOffset) : beam.lastOrigin;
   }

   public static DeathBeamManager.OriginController followPlayerEyes(ServerPlayer player) {
      return (level, beam) -> player != null && player.isAlive() && player.level() == level ? playerEyeOrigin(player) : beam.lastOrigin;
   }

   public static DeathBeamManager.DirectionController fixedDirection(Vec3 direction) {
      Vec3 frozen = normalizeOr(direction, DEFAULT_DOWN);
      return (level, beam) -> frozen;
   }

   public static DeathBeamManager.DirectionController trackEntity(Entity entity) {
      return new DeathBeamManager.EntityTrackingDirectionController(entity);
   }

   public static DeathBeamManager.DirectionController trackPoint(Supplier<Vec3> pointSupplier) {
      return (level, beam) -> {
         if (pointSupplier == null) {
            return beam.currentMainDirection;
         } else {
            Vec3 target = pointSupplier.get();
            return target == null ? beam.currentMainDirection : target.subtract(beam.lastOrigin);
         }
      };
   }

   public static DeathBeamManager.DirectionController trackPlayerCrosshair(ServerPlayer player) {
      return (level, beam) -> {
         if (player != null && player.isAlive() && player.level() == level) {
            double targetRange = Math.max(beam.maxRange, 64.0);
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getViewVector(1.0F);
            Vec3 end = eye.add(look.scale(targetRange));
            BlockHitResult blockHit = level.clip(new ClipContext(eye, end, Block.OUTLINE, Fluid.NONE, player));
            double blockDistSqr = blockHit.getType() == Type.MISS ? Double.MAX_VALUE : eye.distanceToSqr(blockHit.getLocation());
            AABB scanBox = player.getBoundingBox().expandTowards(look.scale(targetRange)).inflate(1.5);
            EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(
               player, eye, end, scanBox, e -> e != null && e.isAlive() && e.isPickable() && e != player, targetRange * targetRange
            );
            double entityDistSqr = entityHit == null ? Double.MAX_VALUE : eye.distanceToSqr(entityHit.getLocation());
            Vec3 targetPoint;
            if (entityHit != null && entityDistSqr <= blockDistSqr) {
               targetPoint = entityHit.getEntity().getBoundingBox().getCenter();
            } else if (blockHit.getType() != Type.MISS) {
               targetPoint = blockHit.getLocation();
            } else {
               targetPoint = end;
            }

            return targetPoint.subtract(beam.lastOrigin);
         } else {
            return beam.currentMainDirection;
         }
      };
   }

   public static DeathBeamManager.DirectionController spin(Vec3 baseDirection, Vec3 axis, double degreesPerTick) {
      Vec3 base = normalizeOr(baseDirection, DEFAULT_DOWN);
      Vec3 spinAxis = normalizeOr(axis, WORLD_UP);
      return (level, beam) -> rotateAroundAxis(base, spinAxis, Math.toRadians((double)beam.ticksLived * degreesPerTick));
   }

   public static DeathBeamManager.DirectionController spinAroundAxis(Vec3 axis, double angleDeg, double degreesPerTick) {
      Vec3 spinAxis = normalizeOr(axis, WORLD_UP);
      Vec3 base = directionAtAngleFromAxis(spinAxis, angleDeg);
      return spin(base, spinAxis, degreesPerTick);
   }

   public static DeathBeamManager.DirectionController sweep(Vec3 centerDirection, Vec3 axis, double halfAngleDeg, double degreesPerTick) {
      Vec3 base = normalizeOr(centerDirection, DEFAULT_DOWN);
      Vec3 sweepAxis = normalizeOr(axis, WORLD_UP);
      double half = Math.max(0.0, halfAngleDeg);
      double speed = Math.max(0.0, degreesPerTick);
      return (level, beam) -> {
         if (!(half <= 0.0) && !(speed <= 0.0)) {
            double span = half * 2.0;
            double travel = (double)beam.ticksLived * speed;
            double wrapped = span <= 0.0 ? 0.0 : positiveModulo(travel, span * 2.0);
            double offsetDeg = wrapped <= span ? -half + wrapped : half - (wrapped - span);
            return rotateAroundAxis(base, sweepAxis, Math.toRadians(offsetDeg));
         } else {
            return base;
         }
      };
   }

   public static DeathBeamManager.DirectionController sweepAroundAxis(Vec3 axis, double halfAngleDeg, double degreesPerTick) {
      Vec3 sweepAxis = normalizeOr(axis, WORLD_UP);
      Vec3 center = sweepBaseDirection(sweepAxis);
      return sweep(center, sweepAxis, halfAngleDeg, degreesPerTick);
   }

   @SubscribeEvent
   public static void onLevelTick(LevelTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.level instanceof ServerLevel level) {
            List<DeathBeamManager.BeamInstance> list = ACTIVE.get(level.dimension());
            if (list != null && !list.isEmpty()) {
               Iterator<DeathBeamManager.BeamInstance> it = list.iterator();

               while (it.hasNext()) {
                  DeathBeamManager.BeamInstance beam = it.next();
                  if (beam != null && !beam.removed) {
                     beam.tick(level);
                     if (beam.removed) {
                        removeBeam(level, beam);
                        it.remove();
                     } else {
                        syncBeam(level, beam);
                     }
                  } else {
                     if (beam != null) {
                        removeBeam(level, beam);
                     }

                     it.remove();
                  }
               }

               if (list.isEmpty()) {
                  ACTIVE.remove(level.dimension());
               }
            }
         }
      }
   }

   private static void playBeamSpawnSound(ServerLevel level, Vec3 pos) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ENERGY_CHARGE_SOUND_ID);
      if (sound != null) {
         float pitch = 0.94F + level.random.nextFloat() * 0.12F;
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, 2.0F, pitch);
      }
   }

   private static void spawnWeakBreakFlames(ServerLevel level, BlockPos pos) {
      level.sendParticles(ParticleTypes.FLAME, (double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 2, 0.15, 0.15, 0.15, 0.01);
   }

   private static void playBeamTipImpactFx(ServerLevel level, Vec3 pos) {
      level.playSound(null, pos.x, pos.y, pos.z, SoundEvents.GENERIC_EXPLODE, SoundSource.BLOCKS, 1.5F, 0.5F);
      level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, pos.x, pos.y, pos.z, 1, 0.0, 0.0, 0.0, 0.0);
   }

   private static List<DeathBeamManager.BeamInstance> listFor(ServerLevel level) {
      return ACTIVE.computeIfAbsent(level.dimension(), k -> new ArrayList<>());
   }

   private static void syncBeam(ServerLevel level, DeathBeamManager.BeamInstance beam) {
      DeathBeamPackets.SyncMessage msg = DeathBeamPackets.SyncMessage.from(level, beam);

      for (ServerPlayer player : level.players()) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   private static void removeBeam(ServerLevel level, DeathBeamManager.BeamInstance beam) {
      DeathBeamPackets.RemoveMessage msg = new DeathBeamPackets.RemoveMessage(beam.id);

      for (ServerPlayer player : level.players()) {
         DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), msg);
      }
   }

   private static DamageSource plasmaDamage(ServerLevel level, Entity owner) {
      return owner != null
         ? new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PLASMA_DAMAGE_KEY), owner)
         : new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(PLASMA_DAMAGE_KEY));
   }

   private static boolean isDull(Entity entity) {
      return entity != null && entity.getType().is(DULL_ENTITY_TAG);
   }

   private static boolean isFireBlock(BlockState state) {
      return state.is(Blocks.FIRE) || state.is(Blocks.SOUL_FIRE);
   }

   private static boolean isWeakBreakableBlock(ServerLevel level, BlockPos pos, BlockState state) {
      if (state.isAir() || isFireBlock(state)) {
         return false;
      } else if (level.getBlockEntity(pos) != null) {
         return false;
      } else {
         float hardness = state.getDestroySpeed(level, pos);
         return hardness >= 0.0F && hardness < 1.0F;
      }
   }

   private static void tryPlaceFire(ServerLevel level, BlockPos pos) {
      BlockState state = level.getBlockState(pos);
      if (!isFireBlock(state)) {
         if (state.isAir() || state.canBeReplaced()) {
            BlockState fireState = BaseFireBlock.getState(level, pos);
            if (fireState.canSurvive(level, pos)) {
               level.setBlock(pos, fireState, 3);
            }
         }
      }
   }

   private static boolean lineHitsEntity(Vec3 start, Vec3 end, double radius, Entity entity) {
      return entity.getBoundingBox().inflate(radius + 0.25).clip(start, end).isPresent();
   }

   public static Vec3 normalizeOr(Vec3 v, Vec3 fallback) {
      return v != null && !(v.lengthSqr() < 1.0E-8) ? v.normalize() : fallback;
   }

   private static double clampDot(double v) {
      return Mth.clamp(v, -1.0, 1.0);
   }

   private static double positiveModulo(double a, double b) {
      if (b == 0.0) {
         return 0.0;
      } else {
         double result = a % b;
         return result < 0.0 ? result + b : result;
      }
   }

   private static Vec3 randomOffsetFromDirection(ServerLevel level, Vec3 desiredDirection, Vec3 fallbackDirection) {
      Vec3 base = normalizeOr(desiredDirection, normalizeOr(fallbackDirection, DEFAULT_DOWN));
      Vec3 sideA = safePerpendicular(base);
      Vec3 sideB = normalizeOr(base.cross(sideA), WORLD_X);
      double offsetDeg = 10.0 + level.random.nextDouble() * 5.0;
      double offsetRad = Math.toRadians(offsetDeg);
      double roll = level.random.nextDouble() * Math.PI * 2.0;
      Vec3 sideways = normalizeOr(sideA.scale(Math.cos(roll)).add(sideB.scale(Math.sin(roll))), sideA);
      return normalizeOr(base.scale(Math.cos(offsetRad)).add(sideways.scale(Math.sin(offsetRad))), base);
   }

   public static Vec3 safePerpendicular(Vec3 v) {
      Vec3 n = normalizeOr(v, DEFAULT_DOWN);
      Vec3 ref = Math.abs(n.y) < 0.98 ? WORLD_UP : WORLD_X;
      Vec3 axis = n.cross(ref);
      if (axis.lengthSqr() < 1.0E-8) {
         axis = n.cross(WORLD_X);
      }

      return normalizeOr(axis, WORLD_X);
   }

   public static Vec3 rotateAroundAxis(Vec3 vector, Vec3 axis, double angleRad) {
      Vec3 nAxis = normalizeOr(axis, WORLD_UP);
      double cos = Math.cos(angleRad);
      double sin = Math.sin(angleRad);
      Vec3 term1 = vector.scale(cos);
      Vec3 term2 = nAxis.cross(vector).scale(sin);
      Vec3 term3 = nAxis.scale(nAxis.dot(vector) * (1.0 - cos));
      return term1.add(term2).add(term3);
   }

   private static Vec3 rotateToward(Vec3 current, Vec3 desired, double maxDegreesPerTick) {
      Vec3 cur = normalizeOr(current, DEFAULT_DOWN);
      Vec3 dst = normalizeOr(desired, cur);
      if (maxDegreesPerTick <= 0.0) {
         return cur;
      } else {
         double angle = Math.acos(clampDot(cur.dot(dst)));
         if (angle <= 1.0E-7) {
            return dst;
         } else {
            double maxRad = Math.toRadians(maxDegreesPerTick);
            if (angle <= maxRad) {
               return dst;
            } else {
               Vec3 axis = cur.cross(dst);
               if (axis.lengthSqr() < 1.0E-8) {
                  axis = safePerpendicular(cur);
               }

               return normalizeOr(rotateAroundAxis(cur, axis, maxRad), dst);
            }
         }
      }
   }

   public static class BeamInstance {
      public final UUID id = UUID.randomUUID();
      public final Entity owner;
      public final int durationTicks;
      public final int introTicks;
      public final int fadeTicks;
      public final double beamThickness;
      public final float damagePerPulse;
      public final double maxRange;
      public final double trackingSpeedDegPerTick;
      public final int branches;
      public final Vec3 branchAxis;
      public final DeathBeamManager.OriginController originController;
      public final DeathBeamManager.DirectionController directionController;
      public int ticksLived = 0;
      public boolean removed = false;
      public Vec3 lastOrigin;
      public Vec3 currentMainDirection;
      public boolean impactActive = false;
      public Vec3 impactPos = Vec3.ZERO;
      private final boolean entityTrackingFairStart;
      private final int entityTrackingTrackStartTick;
      private final Vec3 entityTrackingOffsetDirection;

      private BeamInstance(ServerLevel level, Vec3 initialOrigin, DeathBeamManager.Settings settings) {
         this.owner = settings.owner;
         this.durationTicks = settings.durationTicks;
         this.introTicks = settings.introTicks;
         this.fadeTicks = settings.fadeTicks;
         this.beamThickness = settings.beamThickness;
         this.damagePerPulse = settings.damagePerPulse;
         this.maxRange = settings.maxRange;
         this.trackingSpeedDegPerTick = settings.trackingSpeedDegPerTick;
         this.branches = settings.branches;
         this.branchAxis = DeathBeamManager.normalizeOr(settings.branchAxis, DeathBeamManager.WORLD_UP);
         this.originController = settings.originController == null ? DeathBeamManager.fixedOrigin(initialOrigin) : settings.originController;
         this.directionController = settings.directionController == null
            ? DeathBeamManager.fixedDirection(settings.initialDirection)
            : settings.directionController;
         this.lastOrigin = initialOrigin == null ? Vec3.ZERO : initialOrigin;
         this.currentMainDirection = DeathBeamManager.normalizeOr(settings.initialDirection, DeathBeamManager.DEFAULT_DOWN);
         this.entityTrackingFairStart = this.directionController instanceof DeathBeamManager.EntityTrackingDirectionController;
         this.entityTrackingTrackStartTick = this.entityTrackingFairStart ? this.introTicks + 10 : this.introTicks;
         if (this.entityTrackingFairStart) {
            DeathBeamManager.EntityTrackingDirectionController tracking = (DeathBeamManager.EntityTrackingDirectionController)this.directionController;
            Vec3 desired = tracking.getRawTargetDirection(level, this, this.currentMainDirection);
            this.entityTrackingOffsetDirection = DeathBeamManager.randomOffsetFromDirection(level, desired, this.currentMainDirection);
            this.currentMainDirection = this.entityTrackingOffsetDirection;
         } else {
            this.entityTrackingOffsetDirection = null;
         }
      }

      public void remove() {
         this.removed = true;
      }

      public float getIntroProgress() {
         return this.introTicks <= 0 ? 1.0F : Mth.clamp((float)(this.ticksLived + 1) / (float)this.introTicks, 0.0F, 1.0F);
      }

      public float getFadeProgress() {
         if (this.fadeTicks <= 0) {
            return 1.0F;
         } else {
            int fadeStart = Math.max(0, this.durationTicks - this.fadeTicks);
            if (this.ticksLived < fadeStart) {
               return 1.0F;
            } else {
               float t = (float)(this.ticksLived - fadeStart + 1) / (float)this.fadeTicks;
               return Mth.clamp(1.0F - t, 0.0F, 1.0F);
            }
         }
      }

      public float getRenderAlpha() {
         return this.getFadeProgress();
      }

      public double getCurrentSphereRadius() {
         return this.beamThickness * 1.2 * (double)this.getIntroProgress();
      }

      public double getCollisionRadius() {
         return this.beamThickness * 0.42;
      }

      public boolean beamIsActive() {
         return this.ticksLived >= this.introTicks && (!this.entityTrackingFairStart || this.ticksLived >= this.entityTrackingTrackStartTick);
      }

      private boolean isEntityTrackingFairStartActive() {
         return this.entityTrackingFairStart && this.ticksLived < this.entityTrackingTrackStartTick;
      }

      public Vec3 getBranchDirection(int branchIndex) {
         if (this.branches > 1 && branchIndex > 0) {
            double stepDeg = 360.0 / (double)this.branches;
            double offsetDeg = stepDeg * (double)branchIndex;
            return DeathBeamManager.normalizeOr(
               DeathBeamManager.rotateAroundAxis(this.currentMainDirection, this.branchAxis, Math.toRadians(offsetDeg)), this.currentMainDirection
            );
         } else {
            return this.currentMainDirection;
         }
      }

      private void tick(ServerLevel level) {
         Vec3 newOrigin = this.originController.getOrigin(level, this);
         if (newOrigin != null) {
            this.lastOrigin = newOrigin;
         }

         Vec3 desired = this.directionController.getDesiredDirection(level, this);
         if (desired != null && desired.lengthSqr() > 1.0E-8) {
            this.currentMainDirection = DeathBeamManager.rotateToward(this.currentMainDirection, desired, this.trackingSpeedDegPerTick);
         }

         this.impactActive = false;
         this.impactPos = this.lastOrigin.add(this.currentMainDirection.scale(this.maxRange));
         if (this.beamIsActive()) {
            this.updateImpactState(level);
            if ((this.ticksLived - this.introTicks & 1) == 0) {
               this.pulseEntities(level);
            }

            if ((this.ticksLived - this.introTicks) % 4 == 0) {
               this.pulseBlocks(level);
            }
         }

         this.ticksLived++;
         if (this.ticksLived >= this.durationTicks) {
            this.removed = true;
         }
      }

      private void updateImpactState(ServerLevel level) {
         double radius = this.getCollisionRadius();
         boolean found = false;
         double bestDistSqr = Double.MAX_VALUE;
         Vec3 bestPos = null;

         for (int branch = 0; branch < this.branches; branch++) {
            Vec3 dir = this.getBranchDirection(branch);
            Vec3 start = this.lastOrigin;
            Vec3 end = start.add(dir.scale(this.maxRange));
            BlockHitResult blockHit = level.clip(new ClipContext(start, end, Block.COLLIDER, Fluid.NONE, this.owner));
            if (blockHit.getType() != Type.MISS) {
               Vec3 hitPos = blockHit.getLocation();
               double d2 = start.distanceToSqr(hitPos);
               if (d2 < bestDistSqr) {
                  bestDistSqr = d2;
                  bestPos = hitPos;
                  found = true;
               }
            }

            AABB scanBox = new AABB(start, end).inflate(radius + 1.5);

            for (LivingEntity target : level.getEntitiesOfClass(
               LivingEntity.class, scanBox, e -> e != null && e.isAlive() && e != this.owner && !DeathBeamManager.isDull(e)
            )) {
               Optional<Vec3> hit = target.getBoundingBox().inflate(radius + 0.25).clip(start, end);
               if (!hit.isEmpty()) {
                  Vec3 hitPos = hit.get();
                  double d2 = start.distanceToSqr(hitPos);
                  if (d2 < bestDistSqr) {
                     bestDistSqr = d2;
                     bestPos = hitPos;
                     found = true;
                  }
               }
            }
         }

         this.impactActive = found;
         if (bestPos != null) {
            this.impactPos = bestPos;
         }
      }

      private void pulseEntities(ServerLevel level) {
         double radius = this.getCollisionRadius();
         Set<Integer> hitIds = new HashSet<>();

         for (int i = 0; i < this.branches; i++) {
            Vec3 dir = this.getBranchDirection(i);
            Vec3 end = this.lastOrigin.add(dir.scale(this.maxRange));
            AABB scanBox = new AABB(this.lastOrigin, end).inflate(radius + 2.0);

            for (LivingEntity entity : level.getEntitiesOfClass(
               LivingEntity.class, scanBox, e -> e != null && e.isAlive() && e != this.owner && !DeathBeamManager.isDull(e)
            )) {
               if (hitIds.add(entity.getId()) && DeathBeamManager.lineHitsEntity(this.lastOrigin, end, radius, entity)) {
                  entity.hurt(DeathBeamManager.plasmaDamage(level, this.owner), this.damagePerPulse);
                  entity.setSecondsOnFire(4);
               }
            }
         }
      }

      private void pulseBlocks(ServerLevel level) {
         double radius = this.getCollisionRadius();
         double step = Math.max(0.75, radius * 0.65);
         int ir = Math.max(0, Mth.ceil(radius));
         int breaksRemaining = 8;
         Set<Long> visited = new HashSet<>();
         Vec3 tipFxPos = null;
         double tipFxDistSqr = -1.0;

         for (int branch = 0; branch < this.branches && breaksRemaining > 0; branch++) {
            Vec3 dir = this.getBranchDirection(branch);

            for (double dist = 0.0; dist <= this.maxRange && breaksRemaining > 0; dist += step) {
               Vec3 point = this.lastOrigin.add(dir.scale(dist));
               int px = Mth.floor(point.x);
               int py = Mth.floor(point.y);
               int pz = Mth.floor(point.z);

               for (int ox = -ir; ox <= ir && breaksRemaining > 0; ox++) {
                  for (int oy = -ir; oy <= ir && breaksRemaining > 0; oy++) {
                     for (int oz = -ir; oz <= ir && breaksRemaining > 0; oz++) {
                        double dx = (double)ox + 0.5;
                        double dy = (double)oy + 0.5;
                        double dz = (double)oz + 0.5;
                        if (!(dx * dx + dy * dy + dz * dz > (radius + 0.866) * (radius + 0.866))) {
                           int bx = px + ox;
                           int by = py + oy;
                           int bz = pz + oz;
                           long key = BlockPos.asLong(bx, by, bz);
                           if (visited.add(key)) {
                              BlockPos pos = new BlockPos(bx, by, bz);
                              BlockState state = level.getBlockState(pos);
                              if (DeathBeamManager.isWeakBreakableBlock(level, pos, state)) {
                                 level.removeBlock(pos, false);
                                 DeathBeamManager.spawnWeakBreakFlames(level, pos);
                                 Vec3 brokenPos = Vec3.atCenterOf(pos);
                                 double distSqr = brokenPos.distanceToSqr(this.lastOrigin);
                                 if (distSqr > tipFxDistSqr) {
                                    tipFxDistSqr = distSqr;
                                    tipFxPos = brokenPos;
                                 }

                                 breaksRemaining--;
                                 state = level.getBlockState(pos);
                              }

                              if (state.isAir() || state.canBeReplaced()) {
                                 DeathBeamManager.tryPlaceFire(level, pos);
                              }
                           }
                        }
                     }
                  }
               }
            }
         }

         if (tipFxPos != null) {
            DeathBeamManager.playBeamTipImpactFx(level, tipFxPos);
         }
      }
   }

   @FunctionalInterface
   public interface DirectionController {
      Vec3 getDesiredDirection(ServerLevel var1, DeathBeamManager.BeamInstance var2);
   }

   private static final class EntityTrackingDirectionController implements DeathBeamManager.DirectionController {
      private final Entity entity;

      private EntityTrackingDirectionController(Entity entity) {
         this.entity = entity;
      }

      @Override
      public Vec3 getDesiredDirection(ServerLevel level, DeathBeamManager.BeamInstance beam) {
         if (!this.isValid(level)) {
            return beam.currentMainDirection;
         } else if (beam.isEntityTrackingFairStartActive()) {
            return beam.entityTrackingOffsetDirection != null ? beam.entityTrackingOffsetDirection : beam.currentMainDirection;
         } else {
            return this.getRawTargetDirection(level, beam, beam.currentMainDirection);
         }
      }

      private boolean isValid(ServerLevel level) {
         return this.entity != null && this.entity.isAlive() && this.entity.level() == level;
      }

      private Vec3 getRawTargetDirection(ServerLevel level, DeathBeamManager.BeamInstance beam, Vec3 fallback) {
         if (!this.isValid(level)) {
            return fallback;
         } else {
            Vec3 target = this.entity.getBoundingBox().getCenter();
            Vec3 desired = target.subtract(beam.lastOrigin);
            return desired.lengthSqr() > 1.0E-8 ? desired : fallback;
         }
      }
   }

   @FunctionalInterface
   public interface OriginController {
      Vec3 getOrigin(ServerLevel var1, DeathBeamManager.BeamInstance var2);
   }

   public static class Settings {
      private Entity owner = null;
      private int durationTicks = 40;
      private int introTicks = 20;
      private int fadeTicks = 10;
      private double beamThickness = 1.0;
      private float damagePerPulse = 4.0F;
      private double maxRange = 24.0;
      private double trackingSpeedDegPerTick = 8.0;
      private int branches = 1;
      private Vec3 branchAxis = DeathBeamManager.WORLD_UP;
      private Vec3 initialDirection = DeathBeamManager.DEFAULT_DOWN;
      private DeathBeamManager.OriginController originController = null;
      private DeathBeamManager.DirectionController directionController = DeathBeamManager.fixedDirection(DeathBeamManager.DEFAULT_DOWN);

      public DeathBeamManager.Settings owner(Entity owner) {
         this.owner = owner;
         return this;
      }

      public DeathBeamManager.Settings durationTicks(int durationTicks) {
         this.durationTicks = Math.max(1, durationTicks);
         return this;
      }

      public DeathBeamManager.Settings introTicks(int introTicks) {
         this.introTicks = Math.max(0, introTicks);
         return this;
      }

      public DeathBeamManager.Settings fadeTicks(int fadeTicks) {
         this.fadeTicks = Math.max(0, fadeTicks);
         return this;
      }

      public DeathBeamManager.Settings beamThickness(double beamThickness) {
         this.beamThickness = Math.max(0.05, beamThickness);
         return this;
      }

      public DeathBeamManager.Settings damagePerPulse(float damagePerPulse) {
         this.damagePerPulse = Math.max(0.0F, damagePerPulse);
         return this;
      }

      public DeathBeamManager.Settings maxRange(double maxRange) {
         this.maxRange = Math.max(0.5, maxRange);
         return this;
      }

      public DeathBeamManager.Settings trackingSpeedDegPerTick(double trackingSpeedDegPerTick) {
         this.trackingSpeedDegPerTick = Math.max(0.0, trackingSpeedDegPerTick);
         return this;
      }

      public DeathBeamManager.Settings branches(int branches) {
         this.branches = Math.max(1, branches);
         return this;
      }

      public DeathBeamManager.Settings branchAxis(Vec3 branchAxis) {
         this.branchAxis = DeathBeamManager.normalizeOr(branchAxis, DeathBeamManager.WORLD_UP);
         return this;
      }

      public DeathBeamManager.Settings initialDirection(Vec3 initialDirection) {
         this.initialDirection = DeathBeamManager.normalizeOr(initialDirection, DeathBeamManager.DEFAULT_DOWN);
         return this;
      }

      public DeathBeamManager.Settings originController(DeathBeamManager.OriginController originController) {
         this.originController = originController;
         return this;
      }

      public DeathBeamManager.Settings directionController(DeathBeamManager.DirectionController directionController) {
         if (directionController != null) {
            this.directionController = directionController;
         }

         return this;
      }
   }
}
