package net.mcreator.thedulling.entity;

import net.mcreator.thedulling.DullingNetwork;
import net.mcreator.thedulling.ScreenShakeS2CPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.registries.ForgeRegistries;

public final class AdapticonCombatController {
   public static final int PHASE_ONE = 1;
   public static final int PHASE_TWO = 2;
   public static final int PHASE_THREE = 3;
   public static final int ELEMENT_NONE = 0;
   public static final int ELEMENT_FIRE = 1;
   public static final int ELEMENT_ICE = 2;
   public static final int ELEMENT_PLAGUE = 3;
   private static final int PHASE_SHIFT_SHAKE_TICKS = 30;
   private static final float PHASE_SHIFT_SHAKE_INTENSITY = 1.8F;
   private static final float PHASE_SHIFT_SHRIEK_VOLUME = 5.0F;
   private static final float PHASE_SHIFT_SHRIEK_PITCH = 0.8F;
   private static final int ELEMENT_SWITCH_INTERVAL = 320;

   private AdapticonCombatController() {
   }

   private static void playPhaseShiftShriekAndShake(TheAdapticonEntity self, ServerLevel level) {
      SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "adapticonshriek"));
      if (sound != null) {
         level.playSound(null, self.getX(), self.getY(), self.getZ(), sound, SoundSource.HOSTILE, 5.0F, 0.8F);
      }

      double range = Math.max(1.0, self.getAttributeValue(Attributes.FOLLOW_RANGE));
      double rangeSqr = range * range;

      for (ServerPlayer player : level.players()) {
         if (!player.isSpectator() && !(player.distanceToSqr(self) > rangeSqr)) {
            DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new ScreenShakeS2CPacket(30, 1.8F));
         }
      }
   }

   public static void tick(TheAdapticonEntity self, ServerLevel level) {
      if (self != null && self.isAlive()) {
         if (self.getAdapticonPhase() < 3 && self.getHealth() <= self.getMaxHealth() * 0.2F) {
            enterPhaseThree(self, level);
         }

         if (self.getAdapticonPhase() < 2 && self.getHealth() <= self.getMaxHealth() * 0.6F) {
            enterPhaseTwo(self, level);
         }

         if (self.getAdapticonPhase() >= 3) {
            AdapticonOmniModeController.tick(self, level);
         } else if (self.getAdapticonPhase() >= 2) {
            tickPhaseTwo(self, level);
         } else {
            AdapticonBaseAttackController.tick(self, level);
         }
      }
   }

   private static void enterPhaseTwo(TheAdapticonEntity self, ServerLevel level) {
      if (self.getCurrentBaseAttack() != 0) {
         AdapticonBaseAttackController.endCurrentAttack(self);
      }

      self.setAdapticonPhase(2);
      self.setCurrentElementalAttack(0);
      self.setCurrentElementalAttackTicks(0);
      self.setLastElementalAttack(0);
      self.setElementalAttackCooldownTicks(80);
      self.setElementalModeSwitchTicks(0);
      playPhaseShiftShriekAndShake(self, level);
      switchElementMode(self, level, pickNextElementMode(self.getCurrentElementMode(), self));
   }

   private static void enterPhaseThree(TheAdapticonEntity self, ServerLevel level) {
      if (self.getCurrentBaseAttack() != 0) {
         AdapticonBaseAttackController.endCurrentAttack(self);
      }

      if (self.getCurrentElementalAttack() != 0) {
         switch (self.getCurrentElementMode()) {
            case 1:
               AdapticonFireModeController.endCurrentAttack(self);
               break;
            case 2:
               AdapticonIceModeController.endCurrentAttack(self);
               break;
            case 3:
               AdapticonPlagueModeController.endCurrentAttack(self);
               break;
            default:
               self.setCurrentElementalAttack(0);
               self.setCurrentElementalAttackTicks(0);
         }
      }

      self.setAdapticonPhase(3);
      self.setCurrentElementMode(0);
      self.setElementalModeSwitchTicks(0);
      self.setCurrentElementalAttack(0);
      self.setCurrentElementalAttackTicks(0);
      self.setLastElementalAttack(0);
      self.setBaseAttackCooldownTicks(60);
      self.setFlightLoopAnimation("flying");
      self.setTexture("theadapticonmain1");
      self.addTag("thedulling_enchanted");
      self.setPhaseThreeDaySpeedActive(true);
      self.ensurePhaseThreeDaySpeed();
      playPhaseShiftShriekAndShake(self, level);
   }

   private static void tickPhaseTwo(TheAdapticonEntity self, ServerLevel level) {
      int switchTicks = self.getElementalModeSwitchTicks() - 1;
      self.setElementalModeSwitchTicks(switchTicks);
      if (switchTicks <= 0) {
         switchElementMode(self, level, pickNextElementMode(self.getCurrentElementMode(), self));
      }

      switch (self.getCurrentElementMode()) {
         case 1:
            AdapticonFireModeController.tick(self, level);
            break;
         case 2:
            AdapticonIceModeController.tick(self, level);
            break;
         case 3:
            AdapticonPlagueModeController.tick(self, level);
            break;
         default:
            switchElementMode(self, level, 1);
      }
   }

   private static int pickNextElementMode(int currentMode, TheAdapticonEntity self) {
      int[] availableModes = new int[]{1, 2, 3};
      if (availableModes.length == 1) {
         return availableModes[0];
      } else {
         int choice = availableModes[self.getRandom().nextInt(availableModes.length)];

         while (choice == currentMode) {
            choice = availableModes[self.getRandom().nextInt(availableModes.length)];
         }

         return choice;
      }
   }

   public static void switchElementMode(TheAdapticonEntity self, ServerLevel level, int mode) {
      self.setCurrentElementMode(mode);
      self.setElementalModeSwitchTicks(320);
      summonModeSwapLightning(self, level);
      applyElementModeVisuals(self, mode);
   }

   public static void applyCurrentModeVisuals(TheAdapticonEntity self) {
      applyElementModeVisuals(self, self.getCurrentElementMode());
   }

   public static void applyElementModeVisuals(TheAdapticonEntity self, int mode) {
      switch (mode) {
         case 1:
            self.setTexture("theadapticonmainfire");
            break;
         case 2:
            self.setTexture("theadapticonmainice");
            break;
         case 3:
            self.setTexture("theadapticonmainplague");
            break;
         default:
            self.setTexture("theadapticonmain1");
      }

      self.setFlightLoopAnimation("flying");
   }

   private static void summonModeSwapLightning(TheAdapticonEntity self, ServerLevel level) {
      LightningBolt bolt = (LightningBolt)EntityType.LIGHTNING_BOLT.create(level);
      if (bolt != null) {
         bolt.moveTo(self.getX(), self.getY(), self.getZ());
         level.addFreshEntity(bolt);
      }
   }
}
