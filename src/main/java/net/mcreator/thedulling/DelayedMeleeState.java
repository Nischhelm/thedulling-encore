package net.mcreator.thedulling;

public interface DelayedMeleeState {
   void startDelayedMelee();

   void stopDelayedMelee();

   void setDelayedMeleeTick(int var1);

   boolean isDelayedMeleeAttacking();
}
