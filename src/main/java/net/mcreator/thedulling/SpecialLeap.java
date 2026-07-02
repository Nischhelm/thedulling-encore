package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.ColossusEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public class SpecialLeap implements IColossusSpecial {
   private int startTick;
   private boolean shotDone;
   private boolean leftGround;

   @Override
   public int id() {
      return 4;
   }

   @Override
   public int durationTicks(ColossusEntity col) {
      return 200;
   }

   @Override
   public void start(ColossusEntity col, LivingEntity target) {
      col.disableIdleGoals();
      col.hardStop();
      col.setDeltaMovement(0.0, 1.35, 0.0);
      col.hasImpulse = true;
      this.startTick = col.tickCount;
      this.shotDone = false;
      this.leftGround = false;
   }

   @Override
   public boolean tick(ColossusEntity col) {
      if (!this.leftGround && !col.onGround()) {
         this.leftGround = true;
      }

      LivingEntity target = col.getTarget();
      if (!this.shotDone && col.tickCount - this.startTick >= 10 && !col.onGround() && target != null && target.isAlive()) {
         this.shootThreeDullblasts(col, target);
         this.shotDone = true;
      }

      if (this.leftGround && col.onGround()) {
         this.landingExplosionNoDull(col, 9.0F);
         return true;
      } else {
         return false;
      }
   }

   @Override
   public void finish(ColossusEntity col) {
      col.enableIdleGoals();
   }

   private void shootThreeDullblasts(ColossusEntity col, LivingEntity target) {
      if (!col.level().isClientSide) {
         Vec3 start = col.getEyePosition(1.0F);
         Vec3 aim = target.getEyePosition(1.0F);
         Vec3 dir = aim.subtract(start).normalize();
         float ang = (float)Math.toRadians(10.0);
         Vec3 left = dir.yRot(ang);
         Vec3 right = dir.yRot(-ang);
         Vec3[] dirs = new Vec3[]{left, dir, right};

         for (Vec3 d : dirs) {
            if (((EntityType)ThedullingModEntities.DARK_ENERGY_PROJECTILE.get()).create(col.level()) instanceof Projectile proj) {
               proj.setOwner(col);
               proj.setPos(start.x, start.y, start.z);
               proj.shoot(d.x, d.y, d.z, 1.2F, 0.0F);
               col.level().addFreshEntity(proj);
            }
         }
      }
   }

   private void landingExplosionNoDull(ColossusEntity col, float power) {
      if (col.level() instanceof ServerLevel sl) {
         Vec3 var17 = col.position();
         sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, var17.x, var17.y + 0.5, var17.z, 1, 0.0, 0.0, 0.0, 0.0);
         col.level().playSound(null, col.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 4.0F, 1.0F);
         double radius = (double)power * 2.0;
         AABB box = new AABB(var17.x - radius, var17.y - radius, var17.z - radius, var17.x + radius, var17.y + radius, var17.z + radius);

         for (LivingEntity le : col.level().getEntitiesOfClass(LivingEntity.class, box)) {
            if (le != col && !le.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get())) {
               double dist = (double)le.distanceTo(col);
               if (!(dist > radius)) {
                  double scale = 1.0 - dist / radius;
                  float damage = (float)(40.0 * scale);
                  le.hurt(col.damageSources().mobAttack(col), damage);
                  Vec3 push = le.position().subtract(var17);
                  if (push.lengthSqr() > 1.0E-4) {
                     Vec3 kb = push.normalize().scale(1.2 * scale);
                     le.setDeltaMovement(le.getDeltaMovement().add(kb.x, 0.35 * scale, kb.z));
                     le.hasImpulse = true;
                  }
               }
            }
         }
      }
   }
}
