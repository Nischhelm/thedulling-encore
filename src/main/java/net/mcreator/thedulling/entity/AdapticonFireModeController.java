package net.mcreator.thedulling.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public final class AdapticonFireModeController {
   public static final int ATTACK_NONE = 0;
   public static final int ATTACK_MAGMA_BOULDER = 1;
   public static final int ATTACK_GHAST_FIREBALLS = 2;
   public static final int ATTACK_PLASMA_X = 3;
   private static final int ATTACK_GAP_TICKS = 80;

   private AdapticonFireModeController() {
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level) {
      LivingEntity target = self.getTarget();
      if (target != null && target.isAlive()) {
         if (self.getCurrentElementalAttack() == 0) {
            int cooldown = self.getElementalAttackCooldownTicks();
            if (cooldown > 0) {
               self.setElementalAttackCooldownTicks(cooldown - 1);
            } else {
               startRandomAttack(self, level);
            }
         } else {
            int t = self.getCurrentElementalAttackTicks();
            switch (self.getCurrentElementalAttack()) {
               case 1:
                  AdapticonFireMagmaBoulderAttack.tick(self, level, t);
                  break;
               case 2:
                  AdapticonFireGhastFireballAttack.tick(self, level, t);
                  break;
               case 3:
                  AdapticonFirePlasmaXAttack.tick(self, level, t);
                  break;
               default:
                  endCurrentAttack(self);
                  return;
            }

            if (self.getCurrentElementalAttack() != 0) {
               self.setCurrentElementalAttackTicks(t + 1);
            }
         }
      } else {
         if (self.getCurrentElementalAttack() != 0) {
            endCurrentAttack(self);
         }

         if (self.getElementalAttackCooldownTicks() < 80) {
            self.setElementalAttackCooldownTicks(80);
         }
      }
   }

   private static void startRandomAttack(TheAdapticonEntity self, ServerLevel level) {
      int[] pool = new int[]{1, 2, 3};
      int choice = pool[self.getRandom().nextInt(pool.length)];

      while (pool.length > 1 && choice == self.getLastElementalAttack()) {
         choice = pool[self.getRandom().nextInt(pool.length)];
      }

      self.setCurrentElementalAttack(choice);
      self.setCurrentElementalAttackTicks(0);
      self.setElementalAttackCooldownTicks(0);
      switch (choice) {
         case 1:
            AdapticonFireMagmaBoulderAttack.start(self, level);
            break;
         case 2:
            AdapticonFireGhastFireballAttack.start(self, level);
            break;
         case 3:
            AdapticonFirePlasmaXAttack.start(self, level);
            break;
         default:
            endCurrentAttack(self);
      }
   }

   public static void endCurrentAttack(TheAdapticonEntity self) {
      int finished = self.getCurrentElementalAttack();
      if (self.getAdapticonPhase() >= 3) {
         self.setCurrentElementalAttack(0);
         self.setCurrentElementalAttackTicks(0);
         self.setLastElementalAttack(finished);
      } else {
         AdapticonCombatController.applyCurrentModeVisuals(self);
         self.setCurrentElementalAttack(0);
         self.setCurrentElementalAttackTicks(0);
         self.setLastElementalAttack(finished);
         self.setElementalAttackCooldownTicks(80);
      }
   }
}
