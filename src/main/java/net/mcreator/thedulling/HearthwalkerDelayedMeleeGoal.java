package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.HearthwalkerEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class HearthwalkerDelayedMeleeGoal extends Goal {
   private final HearthwalkerEntity mob;
   private final double speed;
   private final boolean longMemory;
   private final HearthwalkerDriver driver;
   private final int animTicks;
   private final int hitTick;
   private final int cooldownTicks;
   private int animTick = 0;
   private int cooldown = 0;
   private boolean inAttack = false;
   private boolean didHit = false;
   private static final double SLAM_RADIUS = 9.0;
   private static final double SLAM_RADIUS_SQR = 81.0;
   private static final double SLAM_VERTICAL_INFLATE = 5.0;
   private static final double CONE_COS = Math.cos(Math.toRadians(55.0));
   private static final float START_FACE_DEG = 22.5F;
   private static final float AIM_TURN_DEG_PER_TICK = 4.0F;
   private float lockedYaw = 0.0F;
   private float lockedPitch = 0.0F;

   public HearthwalkerDelayedMeleeGoal(HearthwalkerEntity mob, double speed, boolean longMemory, int animTicks, int hitTick, int cooldownTicks) {
      this.mob = mob;
      this.speed = speed;
      this.longMemory = longMemory;
      this.animTicks = Math.max(1, animTicks);
      this.hitTick = Math.max(0, Math.min(hitTick, this.animTicks));
      this.cooldownTicks = Math.max(0, cooldownTicks);
      this.driver = new HearthwalkerDriver(mob);
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public boolean canUse() {
      return this.isValidTarget(this.mob.getTarget());
   }

   public boolean canContinueToUse() {
      LivingEntity target = this.mob.getTarget();
      if (!this.isValidTarget(target)) {
         return false;
      } else if (this.inAttack) {
         return true;
      } else {
         return this.longMemory ? true : this.mob.distanceToSqr(target) <= 16384.0;
      }
   }

   public void start() {
      this.animTick = 0;
      this.cooldown = 0;
      this.inAttack = false;
      this.didHit = false;
      this.mob.setAggressive(true);
      this.driver.reset();
   }

   public void stop() {
      this.animTick = 0;
      this.inAttack = false;
      this.didHit = false;
      if (!this.isValidTarget(this.mob.getTarget())) {
         this.mob.setAggressive(false);
      }

      this.mob.getNavigation().stop();
      this.driver.reset();
   }

   public void tick() {
      LivingEntity target = this.mob.getTarget();
      if (!this.isValidTarget(target)) {
         this.driver.stop();
      } else {
         this.mob.setAggressive(true);
         if (this.cooldown > 0) {
            this.cooldown--;
         }

         if (this.inAttack) {
            this.animTick++;
            this.mob.getNavigation().stop();
            Vec3 motion = this.mob.getDeltaMovement();
            this.mob.setDeltaMovement(0.0, motion.y, 0.0);
            this.driver.stop();
            this.mob.setYRot(this.lockedYaw);
            this.mob.setYHeadRot(this.lockedYaw);
            this.mob.yBodyRot = this.lockedYaw;
            this.mob.yBodyRotO = this.lockedYaw;
            this.mob.setXRot(this.lockedPitch);
            if (!this.didHit && this.animTick >= this.hitTick) {
               this.doConeSlam();
               this.didHit = true;
            }

            if (this.animTick >= this.animTicks) {
               this.inAttack = false;
               this.animTick = 0;
               this.didHit = false;
               this.cooldown = this.cooldownTicks;
            }
         } else {
            double dist2 = horizontalDistanceSqr(this.mob.position(), target.position());
            boolean inRange = dist2 <= 81.0;
            if (this.cooldown == 0 && inRange) {
               this.mob.getNavigation().stop();
               Vec3 motionx = this.mob.getDeltaMovement();
               this.mob.setDeltaMovement(0.0, motionx.y, 0.0);
               this.driver.stop();
               this.turnTowardTarget(target, 4.0F);
               if (this.isFacingTarget(target, 22.5F)) {
                  this.beginSlam();
               }
            } else {
               this.driver.tickTowards(target.position(), this.speed, 6.75);
            }
         }
      }
   }

   private void beginSlam() {
      this.inAttack = true;
      this.animTick = 0;
      this.didHit = false;
      this.lockedYaw = this.mob.getYRot();
      this.lockedPitch = this.mob.getXRot();
      this.mob.getNavigation().stop();
      Vec3 motion = this.mob.getDeltaMovement();
      this.mob.setDeltaMovement(0.0, motion.y, 0.0);
      this.mob.swing(InteractionHand.MAIN_HAND);
   }

   private void doConeSlam() {
      this.doImpactFX();
      float yawRad = (float)Math.toRadians((double)this.lockedYaw);
      Vec3 forward = new Vec3((double)(-Mth.sin(yawRad)), 0.0, (double)Mth.cos(yawRad));
      AABB box = this.mob.getBoundingBox().inflate(9.0, 5.0, 9.0);

      for (LivingEntity entity : this.mob.level().getEntitiesOfClass(LivingEntity.class, box, entityx -> {
         if (entityx == null || !entityx.isAlive()) {
            return false;
         } else if (entityx == this.mob) {
            return false;
         } else if (entityx instanceof HearthwalkerEntity) {
            return false;
         } else if (horizontalDistanceSqr(this.mob.position(), entityx.position()) > 81.0) {
            return false;
         } else {
            Vec3 to = entityx.position().subtract(this.mob.position());
            Vec3 toXZ = new Vec3(to.x, 0.0, to.z);
            if (toXZ.lengthSqr() < 1.0E-6) {
               return true;
            } else {
               Vec3 toDir = toXZ.normalize();
               double dot = forward.dot(toDir);
               return dot >= CONE_COS;
            }
         }
      })) {
         this.mob.doHurtTarget(entity);
      }
   }

   private void doImpactFX() {
      if (!this.mob.level().isClientSide) {
         this.mob.level().playSound(null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.65F, 0.55F);
         SoundEvent stomp = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "hearthwalkerstomp"));
         if (stomp != null) {
            this.mob
               .level()
               .playSound(
                  null, this.mob.getX(), this.mob.getY(), this.mob.getZ(), stomp, SoundSource.HOSTILE, 3.0F, 0.88F + this.mob.getRandom().nextFloat() * 0.18F
               );
         }
      }
   }

   private boolean isValidTarget(LivingEntity target) {
      if (target == null || !target.isAlive() || target.isRemoved()) {
         return false;
      } else {
         return target == this.mob ? false : !(target instanceof HearthwalkerEntity);
      }
   }

   private float getDesiredYawTo(LivingEntity target) {
      Vec3 to = target.position().subtract(this.mob.position());
      double dx = to.x;
      double dz = to.z;
      return dx * dx + dz * dz < 1.0E-6 ? this.mob.getYRot() : (float)(Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
   }

   private boolean isFacingTarget(LivingEntity target, float maxDeg) {
      float desired = this.getDesiredYawTo(target);
      float delta = Mth.wrapDegrees(desired - this.mob.getYRot());
      return Math.abs(delta) <= maxDeg;
   }

   private void turnTowardTarget(LivingEntity target, float maxDegPerTick) {
      float desired = this.getDesiredYawTo(target);
      float newYaw = Mth.approachDegrees(this.mob.getYRot(), desired, maxDegPerTick);
      this.mob.setYRot(newYaw);
      this.mob.setYHeadRot(newYaw);
      this.mob.yBodyRot = newYaw;
      this.mob.yBodyRotO = newYaw;
   }

   private static double horizontalDistanceSqr(Vec3 a, Vec3 b) {
      double dx = a.x - b.x;
      double dz = a.z - b.z;
      return dx * dx + dz * dz;
   }
}
