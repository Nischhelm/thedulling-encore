package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.MissionaryEntity;
import net.minecraft.server.level.ServerLevel;

public class MissionaryPortalTacticsGoal extends PortalTacticsGoal {
   private final MissionaryEntity missionary;
   private boolean spawnedEscapePylon = false;

   public MissionaryPortalTacticsGoal(MissionaryEntity missionary) {
      super(missionary);
      this.missionary = missionary;
   }

   @Override
   protected boolean usesSizeChangingForCorridors() {
      return true;
   }

   @Override
   protected void requestSmall(int ticks) {
      this.missionary.requestMissionaryPortalShrink(ticks);
   }

   @Override
   protected void stopSmall() {
      this.missionary.stopMissionaryPortalShrink();
   }

   @Override
   protected boolean isSmallEnough() {
      return this.missionary.isMissionaryPortalSmallEnough();
   }

   @Override
   protected boolean isFullSizeAgain() {
      return this.missionary.isMissionaryFullSizeAgain();
   }

   @Override
   protected boolean shouldCreatePrivatePortals() {
      return true;
   }

   @Override
   protected void onEscapeBegin() {
      this.spawnedEscapePylon = false;
      this.missionary.setMissionaryEscapeRecovering(true);
      this.missionary.setTarget(null);
   }

   @Override
   protected void onAfterPortalExit(ServerLevel level, boolean escape) {
      this.missionary.disableMissionaryPortalsTemporarily(200);
      if (escape) {
         this.missionary.setMissionaryEscapeRecovering(true);
         this.missionary.setTarget(null);
      }
   }

   @Override
   protected void onExpandFinished(ServerLevel level, boolean escape) {
      if (escape) {
         this.missionary.setMissionaryEscapeRecovering(true);
         this.missionary.setTarget(null);
         if (!this.spawnedEscapePylon) {
            this.missionary.spawnMissionaryHealingPylon();
            this.spawnedEscapePylon = true;
         }
      }
   }

   @Override
   protected void resetToIdle() {
      super.resetToIdle();
      this.spawnedEscapePylon = false;
   }
}
