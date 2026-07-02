package net.mcreator.thedulling.entity;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;

public final class AdapticonOmniModeController {
   private static final int ATTACK_GAP_TICKS = 60;
   private static final int FIRE_MAGMA_BOULDER = 101;
   private static final int FIRE_GHAST_FIREBALLS = 102;
   private static final int FIRE_PLASMA_X = 103;
   private static final int ICE_BOULDER = 201;
   private static final int ICE_FROSTSHOT_FANS = 202;
   private static final int ICE_SPIKE_X = 203;
   private static final int PLAGUE_VENOM_SPIKES = 301;
   private static final int PLAGUE_TORTURED_SOUL_CONE = 302;
   private static final int PLAGUE_RINGS_AND_SKULLS = 303;

   private AdapticonOmniModeController() {
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level) {
      self.ensurePhaseThreeDaySpeed();
      LivingEntity target = self.getTarget();
      if (target == null || !target.isAlive()) {
         clearOmniAttackState(self);
         self.resetVisualState();
         if (self.getBaseAttackCooldownTicks() < 60) {
            self.setBaseAttackCooldownTicks(60);
         }
      } else if (self.getCurrentBaseAttack() == 0 && self.getCurrentElementalAttack() == 0) {
         int cooldown = self.getBaseAttackCooldownTicks();
         if (cooldown > 0) {
            self.setBaseAttackCooldownTicks(cooldown - 1);
         } else {
            startPairedAttack(self, level);
         }
      } else {
         int baseTicks = self.getCurrentBaseAttackTicks();
         switch (self.getCurrentBaseAttack()) {
            case 1:
               AdapticonDeathBeamAttack.tick(self, level, baseTicks);
               break;
            case 2:
               AdapticonShockwaveAttack.tick(self, level, baseTicks);
               break;
            case 3:
               AdapticonDarkEnergyAttack.tick(self, level, baseTicks);
               break;
            case 4:
               AdapticonChargeShockwaveAttack.tick(self, level, baseTicks);
               break;
            case 5:
               AdapticonBlackHoleAttack.tick(self, level, baseTicks);
         }

         if (self.getCurrentBaseAttack() != 0) {
            self.setCurrentBaseAttackTicks(baseTicks + 1);
         }

         int elementalTicks = self.getCurrentElementalAttackTicks();
         switch (self.getCurrentElementalAttack()) {
            case 101:
               AdapticonFireMagmaBoulderAttack.tick(self, level, elementalTicks);
               break;
            case 102:
               AdapticonFireGhastFireballAttack.tick(self, level, elementalTicks);
               break;
            case 103:
               AdapticonFirePlasmaXAttack.tick(self, level, elementalTicks);
               break;
            case 201:
               AdapticonIceBoulderAttack.tick(self, level, elementalTicks);
               break;
            case 202:
               AdapticonIceFrostshotFanAttack.tick(self, level, elementalTicks);
               break;
            case 203:
               AdapticonIceSpikeXAttack.tick(self, level, elementalTicks);
               break;
            case 301:
               AdapticonPlagueVenomSpikeAttack.tick(self, level, elementalTicks);
               break;
            case 302:
               AdapticonPlagueTorturedSoulConeAttack.tick(self, level, elementalTicks);
               break;
            case 303:
               AdapticonPlagueRingsAndSkullsAttack.tick(self, level, elementalTicks);
         }

         if (self.getCurrentElementalAttack() != 0) {
            self.setCurrentElementalAttackTicks(elementalTicks + 1);
         }

         if (self.getCurrentBaseAttack() == 0 && self.getCurrentElementalAttack() == 0) {
            self.resetVisualState();
            self.setTexture("theadapticonmain1");
            self.setBaseAttackCooldownTicks(60);
         }
      }
   }

   private static void startPairedAttack(TheAdapticonEntity self, ServerLevel level) {
      startBaseAttack(self, level, pickRandomBaseAttack(self));
      startElementalAttack(self, level, pickRandomElementalAttack(self));
   }

   private static int pickRandomBaseAttack(TheAdapticonEntity self) {
      int[] pool = new int[]{1, 2, 3, 4, 5};
      int choice = pool[self.getRandom().nextInt(pool.length)];

      while (pool.length > 1 && choice == self.getLastBaseAttack()) {
         choice = pool[self.getRandom().nextInt(pool.length)];
      }

      return choice;
   }

   private static int pickRandomElementalAttack(TheAdapticonEntity self) {
      int[] pool = new int[]{101, 102, 103, 201, 202, 203, 301, 302, 303};
      int choice = pool[self.getRandom().nextInt(pool.length)];

      while (pool.length > 1 && choice == self.getLastElementalAttack()) {
         choice = pool[self.getRandom().nextInt(pool.length)];
      }

      return choice;
   }

   private static void startBaseAttack(TheAdapticonEntity self, ServerLevel level, int attack) {
      self.setCurrentBaseAttack(attack);
      self.setCurrentBaseAttackTicks(0);
      switch (attack) {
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
            self.setCurrentBaseAttack(0);
            self.setCurrentBaseAttackTicks(0);
      }
   }

   private static void startElementalAttack(TheAdapticonEntity self, ServerLevel level, int attack) {
      self.setCurrentElementMode(0);
      self.setCurrentElementalAttack(attack);
      self.setCurrentElementalAttackTicks(0);
      switch (attack) {
         case 101:
            AdapticonFireMagmaBoulderAttack.start(self, level);
            break;
         case 102:
            AdapticonFireGhastFireballAttack.start(self, level);
            break;
         case 103:
            AdapticonFirePlasmaXAttack.start(self, level);
            break;
         case 201:
            AdapticonIceBoulderAttack.start(self, level);
            break;
         case 202:
            AdapticonIceFrostshotFanAttack.start(self, level);
            break;
         case 203:
            AdapticonIceSpikeXAttack.start(self, level);
            break;
         case 301:
            AdapticonPlagueVenomSpikeAttack.start(self, level);
            break;
         case 302:
            AdapticonPlagueTorturedSoulConeAttack.start(self, level);
            break;
         case 303:
            AdapticonPlagueRingsAndSkullsAttack.start(self, level);
            break;
         default:
            self.setCurrentElementalAttack(0);
            self.setCurrentElementalAttackTicks(0);
      }
   }

   private static void clearOmniAttackState(TheAdapticonEntity self) {
      if (self.getCurrentBaseAttack() != 0) {
         self.setLastBaseAttack(self.getCurrentBaseAttack());
      }

      if (self.getCurrentElementalAttack() != 0) {
         self.setLastElementalAttack(self.getCurrentElementalAttack());
      }

      self.setCurrentBaseAttack(0);
      self.setCurrentBaseAttackTicks(0);
      self.setCurrentElementalAttack(0);
      self.setCurrentElementalAttackTicks(0);
   }
}
