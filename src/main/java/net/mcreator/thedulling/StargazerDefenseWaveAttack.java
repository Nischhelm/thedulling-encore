package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.StargazerAnchoriteEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

public class StargazerDefenseWaveAttack implements StargazerAnchoriteAttack {
   public static final int ID = 2;
   private static final int DURATION_TICKS = 20;

   @Override
   public int getAttackId() {
      return 2;
   }

   @Override
   public int getDurationTicks() {
      return 20;
   }

   @Override
   public void start(StargazerAnchoriteEntity mob, LivingEntity target) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      mob.swing(InteractionHand.MAIN_HAND, true);
      if (mob.level() instanceof ServerLevel level) {
         Vec3 var5 = mob.position().add(0.0, (double)mob.getBbHeight() * 0.5, 0.0);
         DefenseWaveManager.start(level, var5, mob);
      }
   }

   @Override
   public void tick(StargazerAnchoriteEntity mob, LivingEntity target, int attackTick) {
      mob.getNavigation().stop();
      mob.setDeltaMovement(mob.getDeltaMovement().multiply(0.0, 1.0, 0.0));
      if (target != null && target.isAlive()) {
         mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
      }
   }

   @Override
   public void stop(StargazerAnchoriteEntity mob) {
      mob.getNavigation().stop();
      mob.resetStargazerIdleAnimation();
   }
}
