package net.mcreator.thedulling;

import java.util.EnumSet;
import net.mcreator.thedulling.entity.DimensionalEnergyEntity;
import net.mcreator.thedulling.entity.MissionaryEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.registries.ForgeRegistries;

public class MissionaryRangedAttackGoal extends Goal {
   private static final double OPTIMAL_MIN_DIST = 4.0;
   private static final double OPTIMAL_MAX_DIST = 8.0;
   private static final double TOO_CLOSE_DIST = 3.0;
   private static final int CAST_DURATION_TICKS = 35;
   private static final int FIRE_TICK = 15;
   private static final int SHOCKWAVE_DELAY_TICKS = 5;
   private static final int MIN_RANGED_COOLDOWN = 30;
   private static final int MAX_RANGED_COOLDOWN = 70;
   private static final double PROJECTILE_SPEED = 0.4;
   private static final TagKey<EntityType<?>> DULL_TYPES = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));
   private final MissionaryEntity missionary;
   private final double moveSpeed;
   private int rangedCooldown = 0;
   private int castTick = 0;
   private boolean firedProjectile = false;
   private int tooCloseTicks = 0;

   public MissionaryRangedAttackGoal(MissionaryEntity missionary, double moveSpeed) {
      this.missionary = missionary;
      this.moveSpeed = moveSpeed;
      this.setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
   }

   public boolean canUse() {
      LivingEntity target = this.missionary.getTarget();
      return target != null && target.isAlive();
   }

   public boolean canContinueToUse() {
      return this.canUse();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }

   public void start() {
      this.missionary.setAggressive(true);
      this.tooCloseTicks = 0;
   }

   public void stop() {
      this.missionary.setAggressive(false);
      this.missionary.getNavigation().stop();
      this.castTick = 0;
      this.firedProjectile = false;
      this.tooCloseTicks = 0;
   }

   public void tick() {
      LivingEntity target = this.missionary.getTarget();
      if (target != null && target.isAlive()) {
         if (this.rangedCooldown > 0) {
            this.rangedCooldown--;
         }

         this.missionary.getLookControl().setLookAt(target, 30.0F, 30.0F);
         if (this.castTick > 0) {
            this.tickCasting(target);
         } else {
            double distSqr = this.missionary.distanceToSqr(target);
            double tooCloseSqr = 9.0;
            double minSqr = 16.0;
            double maxSqr = 64.0;
            if (distSqr <= tooCloseSqr) {
               this.missionary.getNavigation().stop();
               Vec3 vel = this.missionary.getDeltaMovement();
               this.missionary.setDeltaMovement(0.0, vel.y, 0.0);
               this.tooCloseTicks++;
               if (this.tooCloseTicks >= 5) {
                  this.doShockwave();
                  this.tooCloseTicks = 0;
               }
            } else {
               this.tooCloseTicks = 0;
               if (distSqr < minSqr) {
                  this.retreatFrom(target);
               } else if (!(distSqr > maxSqr) && this.missionary.hasLineOfSight(target)) {
                  this.missionary.getNavigation().stop();
                  if (this.rangedCooldown <= 0) {
                     this.startCast();
                  }
               } else {
                  this.missionary.getNavigation().moveTo(target, this.moveSpeed);
               }
            }
         }
      }
   }

   private void startCast() {
      this.castTick = 1;
      this.firedProjectile = false;
      this.missionary.getNavigation().stop();
      this.missionary.swing(InteractionHand.MAIN_HAND, true);
      SoundEvent spellcast = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "spellcast"));
      if (spellcast != null) {
         this.missionary.playSound(spellcast, 1.0F, 0.85F + this.missionary.getRandom().nextFloat() * 0.25F);
      }
   }

   private void tickCasting(LivingEntity target) {
      this.missionary.getNavigation().stop();
      Vec3 vel = this.missionary.getDeltaMovement();
      this.missionary.setDeltaMovement(0.0, vel.y, 0.0);
      this.missionary.getLookControl().setLookAt(target, 30.0F, 30.0F);
      this.emitCastingParticles();
      if (!this.firedProjectile && this.castTick >= 15) {
         this.fireDimensionalEnergy(target);
         this.firedProjectile = true;
      }

      this.castTick++;
      if (this.castTick > 35) {
         this.castTick = 0;
         this.firedProjectile = false;
         this.rangedCooldown = 30 + this.missionary.getRandom().nextInt(41);
      }
   }

   private void emitCastingParticles() {
      if (this.missionary.level() instanceof ServerLevel sl) {
         ParticleType<?> eyeParticle = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "effect"));
         if (eyeParticle instanceof SimpleParticleType simple) {
            for (int i = 0; i < 2; i++) {
               double px = this.missionary.getX() + (this.missionary.getRandom().nextDouble() - 0.5) * 3.0;
               double py = this.missionary.getY() + 0.9 + (this.missionary.getRandom().nextDouble() - 0.5) * 3.0;
               double pz = this.missionary.getZ() + (this.missionary.getRandom().nextDouble() - 0.5) * 3.0;
               sl.sendParticles(simple, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
            }
         }
      }
   }

   private void fireDimensionalEnergy(LivingEntity target) {
      if (this.missionary.level() instanceof ServerLevel sl) {
         if (target != null && target.isAlive()) {
            DimensionalEnergyEntity projectile = (DimensionalEnergyEntity)((EntityType)ThedullingModEntities.DIMENSIONAL_ENERGY.get()).create(sl);
            if (projectile != null) {
               Vec3 targetPos = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
               Vec3 spawnPos = this.missionary.position().add(0.0, (double)this.missionary.getBbHeight() * 0.55, 0.0);
               Vec3 dir = targetPos.subtract(spawnPos);
               if (dir.lengthSqr() < 1.0E-8) {
                  dir = this.missionary.getLookAngle();
               }

               dir = dir.normalize();
               Vec3 initialVelocity = dir.scale(0.4);
               Vec3 placedPos = spawnPos.add(dir.scale(0.5));
               projectile.moveTo(placedPos.x, placedPos.y, placedPos.z, this.missionary.getYRot(), this.missionary.getXRot());
               projectile.initFromShooter(this.missionary, target, initialVelocity);
               sl.addFreshEntity(projectile);
               if (EnragementManager.isEnraged(this.missionary)) {
                  int remainingTicks = EnragementManager.getRemainingTicks(this.missionary);
                  if (remainingTicks == -1) {
                     EnragementManager.start(projectile);
                  } else if (remainingTicks > 0) {
                     EnragementManager.start(projectile, remainingTicks);
                  }
               }
            }
         }
      }
   }

   private void retreatFrom(LivingEntity target) {
      Vec3 away = this.missionary.position().subtract(target.position());
      if (away.lengthSqr() < 1.0E-8) {
         away = this.missionary.getLookAngle().scale(-1.0);
      }

      away = away.normalize();
      Vec3 retreatPos = this.missionary.position().add(away.scale(4.0));
      this.missionary.getNavigation().moveTo(retreatPos.x, retreatPos.y, retreatPos.z, this.moveSpeed);
   }

   private void doShockwave() {
      if (this.missionary.level() instanceof ServerLevel sl) {
         sl.playSound(
            null, this.missionary.getX(), this.missionary.getY(), this.missionary.getZ(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.0F, 1.5F
         );
         sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, this.missionary.getX(), this.missionary.getY() + 0.2, this.missionary.getZ(), 1, 0.0, 0.0, 0.0, 0.0);
         ParticleType<?> eyeParticle = (ParticleType<?>)ForgeRegistries.PARTICLE_TYPES.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "ripple"));
         if (eyeParticle instanceof SimpleParticleType simple) {
            sl.sendParticles(simple, this.missionary.getX(), this.missionary.getY() + 0.7, this.missionary.getZ(), 32, 3.0, 1.0, 3.0, 0.02);
         }

         AABB box = this.missionary.getBoundingBox().inflate(3.0);

         for (Entity e : sl.getEntities(this.missionary, box, this::canShockwaveHit)) {
            Vec3 push = e.position().subtract(this.missionary.position());
            push = new Vec3(push.x, 0.0, push.z);
            if (push.lengthSqr() < 1.0E-8) {
               double angle = this.missionary.getRandom().nextDouble() * Math.PI * 2.0;
               push = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
            }

            push = push.normalize();
            Vec3 current = e.getDeltaMovement();
            e.setDeltaMovement(current.x + push.x * 1.8, Math.max(current.y, 0.75), current.z + push.z * 1.8);
            e.hurtMarked = true;
            e.hasImpulse = true;
         }
      }
   }

   private boolean canShockwaveHit(Entity e) {
      if (e == null || e == this.missionary) {
         return false;
      } else {
         return !e.isAlive() ? false : !e.getType().is(DULL_TYPES);
      }
   }
}
