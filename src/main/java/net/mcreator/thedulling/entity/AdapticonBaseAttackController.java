package net.mcreator.thedulling.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public final class AdapticonBaseAttackController {
   public static final int ATTACK_NONE = 0;
   public static final int ATTACK_DEATH_BEAM = 1;
   public static final int ATTACK_SHOCKWAVE = 2;
   public static final int ATTACK_DARK_ENERGY = 3;
   public static final int ATTACK_CHARGE_SHOCKWAVES = 4;
   public static final int ATTACK_BLACK_HOLE = 5;
   private static final int ATTACK_GAP_TICKS = 80;

   private AdapticonBaseAttackController() {
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level) {
      if (self != null && self.isAlive()) {
         LivingEntity target = self.getTarget();
         if (target != null && target.isAlive()) {
            if (!self.hadValidCombatTargetLastTick()) {
               self.setHadValidCombatTargetLastTick(true);
               if (self.getCurrentBaseAttack() == 0) {
                  self.setBaseAttackCooldownTicks(80);
               }
            }

            if (self.getCurrentBaseAttack() == 0) {
               int cooldown = self.getBaseAttackCooldownTicks();
               if (cooldown > 0) {
                  self.setBaseAttackCooldownTicks(cooldown - 1);
               } else {
                  startRandomAttack(self, level);
               }
            } else {
               int t = self.getCurrentBaseAttackTicks();
               switch (self.getCurrentBaseAttack()) {
                  case 1:
                     AdapticonDeathBeamAttack.tick(self, level, t);
                     break;
                  case 2:
                     AdapticonShockwaveAttack.tick(self, level, t);
                     break;
                  case 3:
                     AdapticonDarkEnergyAttack.tick(self, level, t);
                     break;
                  case 4:
                     AdapticonChargeShockwaveAttack.tick(self, level, t);
                     break;
                  case 5:
                     AdapticonBlackHoleAttack.tick(self, level, t);
                     break;
                  default:
                     endCurrentAttack(self);
                     return;
               }

               if (self.getCurrentBaseAttack() != 0) {
                  self.setCurrentBaseAttackTicks(t + 1);
               }
            }
         } else {
            if (self.getCurrentBaseAttack() != 0) {
               endCurrentAttack(self);
            }

            self.setHadValidCombatTargetLastTick(false);
            if (self.getBaseAttackCooldownTicks() < 80) {
               self.setBaseAttackCooldownTicks(80);
            }
         }
      }
   }

   private static void startRandomAttack(TheAdapticonEntity self, ServerLevel level) {
      int[] pool = new int[]{1, 2, 3, 4, 5};
      int choice = pool[self.getRandom().nextInt(pool.length)];

      while (pool.length > 1 && choice == self.getLastBaseAttack()) {
         choice = pool[self.getRandom().nextInt(pool.length)];
      }

      self.setCurrentBaseAttack(choice);
      self.setCurrentBaseAttackTicks(0);
      self.setBaseAttackCooldownTicks(0);
      switch (choice) {
         case 1:
            AdapticonDeathBeamAttack.start(self, level);
            break;
         case 2:
            AdapticonShockwaveAttack.start(self, level);
            break;
         case 3:
            AdapticonDarkEnergyAttack.start(self, level);
            break;
         case 4:
            AdapticonChargeShockwaveAttack.start(self, level);
            break;
         case 5:
            AdapticonBlackHoleAttack.start(self, level);
            break;
         default:
            endCurrentAttack(self);
      }
   }

   public static void endCurrentAttack(TheAdapticonEntity self) {
      int finished = self.getCurrentBaseAttack();
      if (self.getAdapticonPhase() >= 3) {
         self.setLastBaseAttack(finished);
         self.setCurrentBaseAttack(0);
         self.setCurrentBaseAttackTicks(0);
      } else {
         self.resetVisualState();
         self.setLastBaseAttack(finished);
         self.setCurrentBaseAttack(0);
         self.setCurrentBaseAttackTicks(0);
         self.setBaseAttackCooldownTicks(80);
      }
   }
}
