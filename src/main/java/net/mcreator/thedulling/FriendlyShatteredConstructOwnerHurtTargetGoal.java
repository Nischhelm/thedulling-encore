package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

public class FriendlyShatteredConstructOwnerHurtTargetGoal extends TargetGoal {
   private final FriendlyShatteredConstructEntity mob;
   private LivingEntity ownerLastHurt;
   private int timestamp;

   public FriendlyShatteredConstructOwnerHurtTargetGoal(FriendlyShatteredConstructEntity mob) {
      super(mob, false);
      this.mob = mob;
   }

   public boolean canUse() {
      if (this.mob.isOrderedToStay()) {
         return false;
      } else {
         LivingEntity owner = this.mob.getOwnerLiving();
         if (owner == null) {
            return false;
         } else {
            this.ownerLastHurt = owner.getLastHurtMob();
            int i = owner.getLastHurtMobTimestamp();
            return this.ownerLastHurt != null
               && i != this.timestamp
               && this.canAttack(this.ownerLastHurt, TargetingConditions.DEFAULT)
               && this.mob.wantsToAttack(this.ownerLastHurt, owner);
         }
      }
   }

   public void start() {
      this.mob.setTarget(this.ownerLastHurt);
      LivingEntity owner = this.mob.getOwnerLiving();
      if (owner != null) {
         this.timestamp = owner.getLastHurtMobTimestamp();
      }

      super.start();
   }
}
