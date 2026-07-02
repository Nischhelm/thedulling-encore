package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.DimensionalEnergyEntity;
import net.mcreator.thedulling.entity.SkycallerEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class SkycallerDimensionalVolleyAttack implements SkycallerAttackManager.SkycallerAttack {
   private static final String ID = "dimensional_volley";
   private static final int ATTACK_DURATION_TICKS = 50;
   private static final int FIRE_INTERVAL_TICKS = 10;
   private static final double INITIAL_SPEED = 0.5;
   private final SkycallerEntity mob;
   private int tick;

   public SkycallerDimensionalVolleyAttack(SkycallerEntity mob) {
      this.mob = mob;
   }

   @Override
   public String getId() {
      return "dimensional_volley";
   }

   @Override
   public void start() {
      this.tick = 0;
      this.mob.setIdleAnimationName("spinningidle");
   }

   @Override
   public void tick() {
      if (this.mob.level() instanceof ServerLevel level) {
         if (this.tick % 10 == 0) {
            this.fireDimensionalEnergy(level);
         }

         this.tick++;
      } else {
         this.tick++;
      }
   }

   @Override
   public void stop() {
      this.mob.resetIdleAnimationName();
   }

   @Override
   public boolean isFinished() {
      return this.tick >= 50;
   }

   private void fireDimensionalEnergy(ServerLevel level) {
      LivingEntity target = this.mob.getTarget();
      if (target != null && target.isAlive()) {
         DimensionalEnergyEntity projectile = new DimensionalEnergyEntity(
            (EntityType<? extends DimensionalEnergyEntity>)ThedullingModEntities.DIMENSIONAL_ENERGY.get(), level
         );
         Vec3 spawnPos = new Vec3(this.mob.getX(), this.mob.getY() + (double)this.mob.getBbHeight() * 0.55, this.mob.getZ());
         projectile.moveTo(spawnPos.x, spawnPos.y, spawnPos.z, this.mob.getYRot(), this.mob.getXRot());
         Vec3 aimAt = target.position().add(0.0, (double)target.getBbHeight() * 0.5, 0.0);
         Vec3 initialVelocity = aimAt.subtract(spawnPos).normalize().scale(0.5);
         projectile.initFromShooter(this.mob, target, initialVelocity);
         level.addFreshEntity(projectile);
      }
   }
}
