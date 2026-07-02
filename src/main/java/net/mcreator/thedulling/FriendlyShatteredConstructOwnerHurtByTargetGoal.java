package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.FriendlyShatteredConstructEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

public class FriendlyShatteredConstructOwnerHurtByTargetGoal extends TargetGoal {
   private final FriendlyShatteredConstructEntity mob;
   private LivingEntity ownerLastHurtBy;
   private int timestamp;

   public FriendlyShatteredConstructOwnerHurtByTargetGoal(FriendlyShatteredConstructEntity mob) {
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
            this.ownerLastHurtBy = owner.getLastHurtByMob();
            int i = owner.getLastHurtByMobTimestamp();
            return this.ownerLastHurtBy != null
               && i != this.timestamp
               && this.canAttack(this.ownerLastHurtBy, TargetingConditions.DEFAULT)
               && this.mob.wantsToAttack(this.ownerLastHurtBy, owner);
         }
      }
   }

   public void start() {
      this.mob.setTarget(this.ownerLastHurtBy);
      LivingEntity owner = this.mob.getOwnerLiving();
      if (owner != null) {
         this.timestamp = owner.getLastHurtByMobTimestamp();
      }

      super.start();
   }
}
