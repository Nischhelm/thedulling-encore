package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.StargazerAnchoriteEntity;
import net.mcreator.thedulling.entity.TorturedSoulEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StargazerSoulCollapseRingAttack implements StargazerAnchoriteAttack {
   public static final int ID = 3;
   private static final int DURATION_TICKS = 60;
   private int collapsesStarted = 0;

   @Override
   public int getAttackId() {
      return 3;
   }

   @Override
   public int getDurationTicks() {
      return 60;
   }

   @Override
   public void start(StargazerAnchoriteEntity mob, LivingEntity target) {
      this.collapsesStarted = 0;
      mob.setStargazerIdleAnimation("idlechant");
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      this.startCollapse(mob, 0.0);
   }

   @Override
   public void tick(StargazerAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null && target.isAlive()) {
         mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }

      if (attackTick == 20 && this.collapsesStarted < 2) {
         this.startCollapse(mob, Math.PI / 8);
      }
   }

   @Override
   public void stop(StargazerAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetStargazerIdleAnimation();
   }

   private void startCollapse(StargazerAnchoriteEntity mob, double ringAngleOffset) {
      if (mob.level() instanceof ServerLevel level) {
         Vec3 var6 = mob.getBoundingBox().getCenter();
         this.collapsesStarted++;
         NullifierCollapseAttackHelper.start(level, mob, var6, (callbackLevel, owner, collapseCenter) -> {
            if (owner instanceof StargazerAnchoriteEntity stargazer && stargazer.isAlive()) {
               shootSoulRing(callbackLevel, stargazer, ringAngleOffset);
            }
         });
      }
   }

   private static void shootSoulRing(ServerLevel level, StargazerAnchoriteEntity mob, double angleOffset) {
      Vec3 origin = mob.position().add(0.0, (double)mob.getBbHeight() * 0.62 - 1.0, 0.0);

      for (int i = 0; i < 8; i++) {
         double angle = angleOffset + (Math.PI * 2) * (double)i / 8.0;
         Vec3 dir = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)).normalize();
         TorturedSoulEntity projectile = (TorturedSoulEntity)((EntityType)ThedullingModEntities.TORTURED_SOUL.get()).create(level);
         if (projectile != null) {
            projectile.setOwner(mob);
            projectile.moveTo(origin.x, origin.y, origin.z, mob.getYRot(), mob.getXRot());
            projectile.shoot(dir.x, dir.y, dir.z, 0.55F, 0.0F);
            level.addFreshEntity(projectile);
         }
      }
   }
}
