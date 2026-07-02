package net.mcreator.thedulling.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public final class AdapticonIceModeController {
   public static final int ATTACK_NONE = 0;
   public static final int ATTACK_ICE_BOULDER = 1;
   public static final int ATTACK_FROSTSHOT_FANS = 2;
   public static final int ATTACK_SPIKE_X = 3;
   private static final int ATTACK_GAP_TICKS = 80;

   private AdapticonIceModeController() {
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
                  AdapticonIceBoulderAttack.tick(self, level, t);
                  break;
               case 2:
                  AdapticonIceFrostshotFanAttack.tick(self, level, t);
                  break;
               case 3:
                  AdapticonIceSpikeXAttack.tick(self, level, t);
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
            AdapticonIceBoulderAttack.start(self, level);
            break;
         case 2:
            AdapticonIceFrostshotFanAttack.start(self, level);
            break;
         case 3:
            AdapticonIceSpikeXAttack.start(self, level);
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
