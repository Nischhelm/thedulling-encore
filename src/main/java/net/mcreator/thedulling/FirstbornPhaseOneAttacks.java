package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.mcreator.thedulling.entity.LightningOrbEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.Level.ExplosionInteraction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.registries.ForgeRegistries;

public final class FirstbornPhaseOneAttacks {
   private static final ResourceKey<DamageType> HERETIC_DAMAGE = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "heretic_damage")
   );

   private FirstbornPhaseOneAttacks() {
   }

   private static void shootLightningOrb(FirstbornAvatarEntity firstborn, ServerLevel level) {
      LivingEntity target = firstborn.getTarget();
      if (target instanceof Player player && player.isAlive() && !player.isSpectator() && !player.isCreative()) {
         Vec3 origin = entityCenter(firstborn);
         Vec3 aim = target.getEyePosition().subtract(origin);
         if (aim.lengthSqr() < 1.0E-7) {
            return;
         }

         aim = aim.normalize();
         playSound(level, origin, "electricity", 2.0F, 0.88F + firstborn.getRandom().nextFloat() * 0.24F);
         LightningOrbEntity.shoot(level, firstborn, origin.add(aim.scale(1.25)), aim);
         return;
      }
   }

   private static void startRaycastAnchorTendrils(
      FirstbornAvatarEntity firstborn, ServerLevel level, int count, double minRadius, double maxRadius, int extendTicks, int holdTicks, int retractTicks
   ) {
      for (int i = 0; i < count; i++) {
         Vec3 anchor = raycastRandomNearbyGroundAnchor(firstborn, level, maxRadius + 6.0);
         if (anchor != null) {
            FirstbornVortexTendrilManager.extendToPosition(firstborn, anchor, extendTicks, holdTicks, retractTicks);
         }
      }
   }

   private static Vec3 pickBlockFaceNearTarget(ServerLevel level, Vec3 targetPos, FirstbornAvatarEntity firstborn) {
      for (int i = 0; i < 20; i++) {
         Vec3 direction = randomUnitVector(firstborn);
         Vec3 to = targetPos.add(direction.scale(3.5));
         BlockHitResult hit = level.clip(new ClipContext(targetPos, to, Block.COLLIDER, Fluid.NONE, firstborn));
         if (hit.getType() != Type.MISS) {
            return hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.08));
         }
      }

      for (int ix = 0; ix < 30; ix++) {
         double x = targetPos.x + randomRange(firstborn, -3.0, 3.0);
         double y = targetPos.y + randomRange(firstborn, -3.0, 3.0);
         double z = targetPos.z + randomRange(firstborn, -3.0, 3.0);
         BlockPos pos = BlockPos.containing(x, y, z);
         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(level, pos).isEmpty()) {
            return Vec3.atCenterOf(pos).add(0.0, 0.5, 0.0);
         }
      }

      return null;
   }

   private static Vec3 raycastRandomNearbyGroundAnchor(FirstbornAvatarEntity firstborn, ServerLevel level, double rayLength) {
      Vec3 origin = entityCenter(firstborn);

      for (int i = 0; i < 24; i++) {
         double angle = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
         double outward = 0.35 + firstborn.getRandom().nextDouble() * 0.75;
         double down = 0.35 + firstborn.getRandom().nextDouble() * 0.85;
         Vec3 direction = new Vec3(Math.cos(angle) * outward, -down, Math.sin(angle) * outward).normalize();
         BlockHitResult hit = level.clip(new ClipContext(origin, origin.add(direction.scale(rayLength)), Block.COLLIDER, Fluid.NONE, firstborn));
         if (hit.getType() != Type.MISS) {
            return hit.getLocation().add(Vec3.atLowerCornerOf(hit.getDirection().getNormal()).scale(0.08));
         }
      }

      return null;
   }

   private static Vec3 resolveHoverPoint(FirstbornAvatarEntity firstborn, double heightAboveGround) {
      if (firstborn.level() instanceof ServerLevel level) {
         Vec3 below = findGroundBelow(level, firstborn.position(), 96);
         return below == null
            ? firstborn.position().subtract(0.0, heightAboveGround, 0.0)
            : new Vec3(firstborn.getX(), below.y + heightAboveGround, firstborn.getZ());
      } else {
         return firstborn.position();
      }
   }

   private static Vec3 findGroundBelow(ServerLevel level, Vec3 pos, int range) {
      return findGroundAt(level, pos.x, pos.z, pos.y, range);
   }

   private static Vec3 findGroundAt(ServerLevel level, double x, double z, double startY, int range) {
      int blockX = Mth.floor(x);
      int blockZ = Mth.floor(z);
      int top = Mth.clamp(Mth.floor(startY + (double)range * 0.35), level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
      int bottom = Mth.clamp(Mth.floor(startY - (double)range), level.getMinBuildHeight(), level.getMaxBuildHeight() - 1);
      MutableBlockPos pos = new MutableBlockPos();

      for (int y = top; y >= bottom; y--) {
         pos.set(blockX, y, blockZ);
         BlockState state = level.getBlockState(pos);
         if (!state.isAir() && state.getFluidState().isEmpty() && !state.getCollisionShape(level, pos).isEmpty()) {
            return new Vec3(x, (double)y + 1.0, z);
         }
      }

      Vec3 from = new Vec3(x, startY + 8.0, z);
      Vec3 to = new Vec3(x, Math.max((double)level.getMinBuildHeight(), startY - (double)range), z);
      BlockHitResult hit = level.clip(new ClipContext(from, to, Block.COLLIDER, Fluid.NONE, null));
      return hit.getType() != Type.MISS ? hit.getLocation() : null;
   }

   private static boolean isDullAlly(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else if (entity instanceof FirstbornAvatarEntity) {
         return true;
      } else {
         return !entity.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())
            ? false
            : entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get()).getValue() > 0.0;
      }
   }

   private static Vec3 entityCenter(Entity entity) {
      return entity.position().add(0.0, (double)entity.getBbHeight() * 0.5, 0.0);
   }

   private static DamageSource hereticDamage(ServerLevel level, Entity source) {
      return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HERETIC_DAMAGE), source, source);
   }

   private static void spawnProjectileEntity(ServerLevel level, EntityType<?> type, Entity owner, Vec3 origin, Vec3 direction, double speed) {
      if (!(direction.lengthSqr() < 1.0E-7)) {
         direction = direction.normalize();
         Entity entity = type.create(level);
         if (entity != null) {
            entity.setPos(origin.x, origin.y, origin.z);
            if (entity instanceof Projectile projectile) {
               if (owner != null) {
                  projectile.setOwner(owner);
               }

               projectile.shoot(direction.x, direction.y, direction.z, (float)speed, 0.0F);
            } else {
               entity.setDeltaMovement(direction.scale(speed));
            }

            entity.setYRot((float)(Mth.atan2(direction.z, direction.x) * (180.0 / Math.PI)) - 90.0F);
            entity.setXRot((float)(-(Mth.atan2(direction.y, Math.sqrt(direction.x * direction.x + direction.z * direction.z)) * (180.0 / Math.PI))));
            entity.hasImpulse = true;
            level.addFreshEntity(entity);
         }
      }
   }

   private static Vec3 randomDirectionInCone(FirstbornAvatarEntity firstborn, Vec3 forward, double maxAngleRadians) {
      forward = forward.normalize();
      Vec3 helper = Math.abs(forward.y) > 0.94 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 right = forward.cross(helper).normalize();
      Vec3 up = right.cross(forward).normalize();
      double cosMax = Math.cos(maxAngleRadians);
      double cosTheta = cosMax + firstborn.getRandom().nextDouble() * (1.0 - cosMax);
      double sinTheta = Math.sqrt(Math.max(0.0, 1.0 - cosTheta * cosTheta));
      double phi = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
      return forward.scale(cosTheta).add(right.scale(Math.cos(phi) * sinTheta)).add(up.scale(Math.sin(phi) * sinTheta)).normalize();
   }

   private static Vec3 randomUnitVector(FirstbornAvatarEntity firstborn) {
      double y = randomRange(firstborn, -1.0, 1.0);
      double theta = firstborn.getRandom().nextDouble() * Math.PI * 2.0;
      double flat = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      return new Vec3(Math.cos(theta) * flat, y, Math.sin(theta) * flat).normalize();
   }

   private static Vec3 lerpVec(Vec3 a, Vec3 b, double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return new Vec3(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t, a.z + (b.z - a.z) * t);
   }

   private static double smooth(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return t * t * (3.0 - 2.0 * t);
   }

   private static double randomRange(FirstbornAvatarEntity firstborn, double min, double max) {
      return min + firstborn.getRandom().nextDouble() * (max - min);
   }

   private static void playSound(ServerLevel level, Vec3 pos, String soundName, float volume, float pitch) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", soundName));
      if (sound != null) {
         level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.HOSTILE, volume, pitch);
      }
   }

   public static final class AnchorOrbBarrageAttack implements FirstbornPhaseOneAttacks.PhaseOneAttack {
      private static final int LOWER_TICKS = 30;
      private static final int EXTEND_TICKS = 18;
      private static final int HOLD_TICKS = 100;
      private static final int RETRACT_TICKS = 24;
      private static final int TOTAL_TICKS = 180;
      private int tick = 0;
      private Vec3 hoverPoint = null;
      private boolean anchorsStarted = false;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.anchorsStarted = false;
         this.hoverPoint = FirstbornPhaseOneAttacks.resolveHoverPoint(firstborn, 8.0);
         firstborn.beginManagedFirstbornAttack(2, "idleconcealed");
         if (this.hoverPoint != null) {
            firstborn.setForcedWorldHoverPosition(this.hoverPoint);
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            firstborn.tickManagedFirstbornAttack(this.tick);
            if (this.hoverPoint == null) {
               this.hoverPoint = FirstbornPhaseOneAttacks.resolveHoverPoint(firstborn, 5.0);
            }

            if (this.hoverPoint != null) {
               firstborn.setForcedWorldHoverPosition(this.hoverPoint);
            }

            if (!this.anchorsStarted && this.tick >= 30) {
               this.anchorsStarted = true;
               FirstbornPhaseOneAttacks.startRaycastAnchorTendrils(firstborn, level, 4, 6.0, 13.0, 18, 100, 24);
            }

            int anchorStart = 48;
            int anchorEnd = anchorStart + 100;
            if (this.tick >= anchorStart && this.tick < anchorEnd && (this.tick - anchorStart) % 10 == 0) {
               FirstbornPhaseOneAttacks.shootLightningOrb(firstborn, level);
            }

            this.tick++;
            return this.tick <= 180;
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.clearForcedWorldHoverPosition();
      }
   }

   public static final class DelayedTendrilStabAttack implements FirstbornPhaseOneAttacks.PhaseOneAttack {
      private static final int TOTAL_TICKS = 96;
      private static final int AIM_DELAY_TICKS = 5;
      private static final int STRIKE_INTERVAL_TICKS = 10;
      private static final int EXTEND_TICKS = 5;
      private static final int HOLD_TICKS = 1;
      private static final int RETRACT_TICKS = 12;
      private static final float DAMAGE = 40.0F;
      private final List<FirstbornPhaseOneAttacks.DelayedTendrilStabAttack.PendingStrike> strikes = new ArrayList<>();
      private int tick = 0;
      private double oldRadius = 20.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.strikes.clear();
         this.oldRadius = firstborn.preferredTargetXZRadius;
         firstborn.setTargetXZRadius(Math.max(3.0, this.oldRadius - 5.0));
         firstborn.randomizeHoverOffsetNow();
         firstborn.beginManagedFirstbornAttack(5, "idleconcealed");
         if (firstborn.level() instanceof ServerLevel level) {
            FirstbornPhaseOneAttacks.playSound(
               level, FirstbornPhaseOneAttacks.entityCenter(firstborn), "hungryfirstborn", 2.0F, 0.9F + firstborn.getRandom().nextFloat() * 0.2F
            );
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            firstborn.tickManagedFirstbornAttack(this.tick);
            LivingEntity target = firstborn.getTarget();
            if (target != null && target.isAlive() && this.tick % 10 == 0 && this.tick < 76) {
               Vec3 delayedAimPoint = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               this.strikes.add(new FirstbornPhaseOneAttacks.DelayedTendrilStabAttack.PendingStrike(delayedAimPoint, this.tick + 5));
            }

            for (FirstbornPhaseOneAttacks.DelayedTendrilStabAttack.PendingStrike strike : this.strikes) {
               if (!strike.launched && this.tick >= strike.launchTick) {
                  strike.launched = true;
                  strike.localAge = 0;
                  FirstbornVortexTendrilManager.extendToPosition(firstborn, strike.aimPoint, 5, 1, 12);
               }

               if (strike.launched && !strike.hit && strike.localAge <= 5) {
                  testStrikeHit(level, firstborn, strike);
               }

               if (strike.launched) {
                  strike.localAge++;
               }
            }

            this.strikes.removeIf(strikex -> strikex.launched && strikex.localAge > 20);
            this.tick++;
            return this.tick <= 96;
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setTargetXZRadius(this.oldRadius);
         firstborn.randomizeHoverOffsetNow();
         this.strikes.clear();
      }

      private static void testStrikeHit(
         ServerLevel level, FirstbornAvatarEntity firstborn, FirstbornPhaseOneAttacks.DelayedTendrilStabAttack.PendingStrike strike
      ) {
         LivingEntity target = firstborn.getTarget();
         if (target instanceof Player player && player.isAlive() && !player.isSpectator() && !player.isCreative()) {
            Vec3 root = FirstbornPhaseOneAttacks.entityCenter(firstborn);
            double progress = FirstbornPhaseOneAttacks.smooth((double)strike.localAge / 5.0);
            Vec3 tip = FirstbornPhaseOneAttacks.lerpVec(root, strike.aimPoint, progress);
            if (target.getBoundingBox().inflate(0.55).contains(tip)) {
               strike.hit = true;
               target.hurt(FirstbornPhaseOneAttacks.hereticDamage(level, firstborn), 40.0F);
            }

            return;
         }
      }

      private static final class PendingStrike {
         final Vec3 aimPoint;
         final int launchTick;
         boolean launched = false;
         boolean hit = false;
         int localAge = 0;

         PendingStrike(Vec3 aimPoint, int launchTick) {
            this.aimPoint = aimPoint;
            this.launchTick = launchTick;
         }
      }
   }

   public static final class DevourTendrilsAttack implements FirstbornPhaseOneAttacks.PhaseOneAttack {
      private static final double SEARCH_RADIUS = 40.0;
      private static final int MAX_TARGETS = 6;
      private static final int GRAB_INTERVAL_TICKS = 14;
      private static final int EXTEND_TICKS = 16;
      private static final int HOLD_TICKS = 2;
      private static final int RETRACT_TICKS = 38;
      private final List<LivingEntity> targets = new ArrayList<>();
      private int tick = 0;
      private int nextIndex = 0;
      private int duration = 30;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.nextIndex = 0;
         this.targets.clear();
         firstborn.beginManagedFirstbornAttack(1, "idleconcealed");
         if (firstborn.level() instanceof ServerLevel level) {
            List<LivingEntity> found = level.getEntitiesOfClass(
               LivingEntity.class, firstborn.getBoundingBox().inflate(40.0), entityx -> isValidDevourTarget(firstborn, entityx)
            );
            found.sort(Comparator.comparingDouble(firstborn::distanceToSqr));

            for (LivingEntity entity : found) {
               if (this.targets.size() >= 6) {
                  break;
               }

               this.targets.add(entity);
            }

            this.duration = 35 + this.targets.size() * 14 + 16 + 2 + 38;
            if (!this.targets.isEmpty()) {
               FirstbornPhaseOneAttacks.playSound(
                  level, FirstbornPhaseOneAttacks.entityCenter(firstborn), "hungryfirstborn", 2.0F, 0.9F + firstborn.getRandom().nextFloat() * 0.2F
               );
            }
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (!(firstborn.level() instanceof ServerLevel)) {
            return false;
         } else {
            firstborn.tickManagedFirstbornAttack(this.tick);
            if (this.nextIndex < this.targets.size() && this.tick >= this.nextIndex * 14) {
               LivingEntity target = this.targets.get(this.nextIndex);
               if (isValidDevourTarget(firstborn, target)) {
                  FirstbornVortexTendrilManager.grabAndConsume(firstborn, target, 16, 2, 38, 0.85, 10.0F);
               }

               this.nextIndex++;
            }

            this.tick++;
            return this.tick <= this.duration;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         this.targets.clear();
      }

      private static boolean isValidDevourTarget(FirstbornAvatarEntity firstborn, LivingEntity entity) {
         if (entity == null || entity == firstborn || !entity.isAlive() || entity.isRemoved()) {
            return false;
         } else if (entity instanceof Player) {
            return false;
         } else {
            return entity instanceof FirstbornAvatarEntity ? false : !FirstbornPhaseOneAttacks.isDullAlly(entity);
         }
      }
   }

   public static final class GroundBurstAnchorExplosionAttack implements FirstbornPhaseOneAttacks.PhaseOneAttack {
      private static final int LOWER_TICKS = 24;
      private static final int EXTEND_TICKS = 14;
      private static final int HOLD_TICKS = 20;
      private static final int RETRACT_TICKS = 9;
      private static final int TOTAL_TICKS = 75;
      private final List<Vec3> anchors = new ArrayList<>();
      private int tick = 0;
      private boolean anchorsStarted = false;
      private boolean exploded = false;
      private Vec3 hoverPoint = null;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.anchorsStarted = false;
         this.exploded = false;
         this.anchors.clear();
         this.hoverPoint = FirstbornPhaseOneAttacks.resolveHoverPoint(firstborn, 5.0);
         firstborn.beginManagedFirstbornAttack(4, "idleconcealed");
         if (this.hoverPoint != null) {
            firstborn.setForcedWorldHoverPosition(this.hoverPoint);
         }
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (!(firstborn.level() instanceof ServerLevel level)) {
            return false;
         } else {
            firstborn.tickManagedFirstbornAttack(this.tick);
            if (this.hoverPoint == null) {
               this.hoverPoint = FirstbornPhaseOneAttacks.resolveHoverPoint(firstborn, 5.0);
            }

            if (this.hoverPoint != null) {
               firstborn.setForcedWorldHoverPosition(this.hoverPoint);
            }

            if (!this.anchorsStarted && this.tick >= 24) {
               this.anchorsStarted = true;

               for (int i = 0; i < 6; i++) {
                  Vec3 anchor = FirstbornPhaseOneAttacks.raycastRandomNearbyGroundAnchor(firstborn, level, 18.0);
                  if (anchor != null) {
                     this.anchors.add(anchor);
                     FirstbornVortexTendrilManager.extendToPosition(firstborn, anchor, 14, 20, 9);
                  }
               }
            }

            if (!this.exploded && this.tick >= 58) {
               this.exploded = true;

               for (Vec3 anchor : this.anchors) {
                  float power = 1.0F + firstborn.getRandom().nextFloat();
                  level.explode(firstborn, anchor.x, anchor.y, anchor.z, power, ExplosionInteraction.MOB);
               }
            }

            this.tick++;
            return this.tick <= 75;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.clearForcedWorldHoverPosition();
         this.anchors.clear();
      }
   }

   public interface PhaseOneAttack {
      void start(FirstbornAvatarEntity var1);

      boolean tick(FirstbornAvatarEntity var1);

      void stop(FirstbornAvatarEntity var1);
   }

   public static final class SoulSpreadAttack implements FirstbornPhaseOneAttacks.PhaseOneAttack {
      private static final int TOTAL_TICKS = 32;
      private static final double CONE_DEGREES = 60.0;
      private static final double PROJECTILE_SPEED = 1.05;
      private int tick = 0;
      private boolean fired = false;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.fired = false;
         firstborn.beginManagedFirstbornAttack(6, "idleconcealed");
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (firstborn.level() instanceof ServerLevel level) {
            firstborn.tickManagedFirstbornAttack(this.tick);
            if (!this.fired) {
               this.fired = true;
               fireSoulSpread(firstborn, level);
            }

            this.tick++;
            return this.tick <= 32;
         } else {
            return false;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
      }

      private static void fireSoulSpread(FirstbornAvatarEntity firstborn, ServerLevel level) {
         LivingEntity target = firstborn.getTarget();
         if (target instanceof Player player && player.isAlive() && !player.isSpectator() && !player.isCreative()) {
            Vec3 origin = FirstbornPhaseOneAttacks.entityCenter(firstborn);
            Vec3 baseDirection = target.getEyePosition().subtract(origin);
            if (baseDirection.lengthSqr() < 1.0E-7) {
               return;
            }

            baseDirection = baseDirection.normalize();
            level.playSound(
               null, origin.x, origin.y, origin.z, SoundEvents.PHANTOM_DEATH, SoundSource.HOSTILE, 2.0F, 0.2F + firstborn.getRandom().nextFloat() * 0.1F
            );
            FirstbornPhaseOneAttacks.playSound(level, origin, "shadowexplosion", 2.0F, 0.9F + firstborn.getRandom().nextFloat() * 0.2F);
            EntityType<?> type = (EntityType<?>)ForgeRegistries.ENTITY_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "tortured_soul"));
            if (type == null) {
               return;
            }

            int count = 11 + firstborn.getRandom().nextInt(9);

            for (int i = 0; i < count; i++) {
               Vec3 direction = FirstbornPhaseOneAttacks.randomDirectionInCone(firstborn, baseDirection, Math.toRadians(30.0));
               FirstbornPhaseOneAttacks.spawnProjectileEntity(level, type, firstborn, origin, direction, 1.05);
            }

            return;
         }
      }
   }

   public static final class TargetFaceAnchorExplosionAttack implements FirstbornPhaseOneAttacks.PhaseOneAttack {
      private static final int EXTEND_TICKS = 16;
      private static final int HOLD_TICKS = 30;
      private static final int RETRACT_TICKS = 9;
      private static final int TOTAL_TICKS = 63;
      private final List<Vec3> anchors = new ArrayList<>();
      private int tick = 0;
      private boolean anchorsStarted = false;
      private boolean exploded = false;
      private double oldRadius = 20.0;

      @Override
      public void start(FirstbornAvatarEntity firstborn) {
         this.tick = 0;
         this.anchorsStarted = false;
         this.exploded = false;
         this.anchors.clear();
         this.oldRadius = firstborn.preferredTargetXZRadius;
         firstborn.setTargetXZRadius(Math.max(3.0, this.oldRadius - 5.0));
         firstborn.randomizeHoverOffsetNow();
         firstborn.beginManagedFirstbornAttack(3, "idleconcealed");
      }

      @Override
      public boolean tick(FirstbornAvatarEntity firstborn) {
         if (!(firstborn.level() instanceof ServerLevel level)) {
            return false;
         } else {
            firstborn.tickManagedFirstbornAttack(this.tick);
            if (!this.anchorsStarted) {
               this.anchorsStarted = true;
               LivingEntity target = firstborn.getTarget();
               Vec3 targetPos = target == null ? firstborn.position() : target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);

               for (int i = 0; i < 3; i++) {
                  Vec3 anchor = FirstbornPhaseOneAttacks.pickBlockFaceNearTarget(level, targetPos, firstborn);
                  if (anchor != null) {
                     this.anchors.add(anchor);
                     FirstbornVortexTendrilManager.extendToPosition(firstborn, anchor, 16, 30, 9);
                  }
               }
            }

            if (!this.exploded && this.tick >= 46) {
               this.exploded = true;

               for (Vec3 anchor : this.anchors) {
                  float power = 3.0F + firstborn.getRandom().nextFloat();
                  level.explode(firstborn, anchor.x, anchor.y, anchor.z, power, ExplosionInteraction.MOB);
               }
            }

            this.tick++;
            return this.tick <= 63;
         }
      }

      @Override
      public void stop(FirstbornAvatarEntity firstborn) {
         firstborn.setTargetXZRadius(this.oldRadius);
         firstborn.randomizeHoverOffsetNow();
         this.anchors.clear();
      }
   }
}
