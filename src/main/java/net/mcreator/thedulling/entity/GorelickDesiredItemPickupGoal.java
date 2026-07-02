package net.mcreator.thedulling.entity;

import java.util.EnumSet;
import java.util.List;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.Goal.Flag;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;

public class GorelickDesiredItemPickupGoal extends Goal {
   private final GorelickEntity mob;
   private final double speed;
   private final double range;
   private ItemEntity targetItem;
   private int nextSearchTick = 0;
   private int repathTick = 0;

   public GorelickDesiredItemPickupGoal(GorelickEntity mob, double speed, double range) {
      this.mob = mob;
      this.speed = speed;
      this.range = range;
      this.setFlags(EnumSet.of(Flag.MOVE));
   }

   public boolean canUse() {
      if (this.mob.level().isClientSide) {
         return false;
      } else if (this.mob.getTarget() == null && !this.mob.isAggressive()) {
         if (this.mob.tickCount < this.nextSearchTick) {
            return false;
         } else {
            this.nextSearchTick = this.mob.tickCount + 20;
            List<ItemEntity> items = this.mob
               .level()
               .getEntitiesOfClass(
                  ItemEntity.class, this.mob.getBoundingBox().inflate(this.range, 2.0, this.range), e -> e != null && e.isAlive() && !e.getItem().isEmpty()
               );
            ItemEntity best = null;
            double bestDist = Double.MAX_VALUE;

            for (ItemEntity it : items) {
               ItemStack st = it.getItem();
               if (this.mob.isDesiredPickup(st) && this.mob.wantsToPickUp(st)) {
                  double d = this.mob.distanceToSqr(it);
                  if (d < bestDist) {
                     bestDist = d;
                     best = it;
                  }
               }
            }

            this.targetItem = best;
            return this.targetItem != null;
         }
      } else {
         return false;
      }
   }

   public boolean canContinueToUse() {
      if (this.mob.level().isClientSide) {
         return false;
      } else {
         return this.mob.getTarget() == null && !this.mob.isAggressive()
            ? this.targetItem != null && this.targetItem.isAlive() && !this.targetItem.getItem().isEmpty()
            : false;
      }
   }

   public void start() {
      this.repathTick = 0;
      if (this.targetItem != null) {
         this.mob.getNavigation().moveTo(this.targetItem, this.speed);
      }
   }

   public void tick() {
      if (this.targetItem != null && this.targetItem.isAlive()) {
         if (--this.repathTick <= 0) {
            this.repathTick = 10;
            this.mob.getNavigation().moveTo(this.targetItem, this.speed);
         }

         if (this.mob.distanceToSqr(this.targetItem) <= 1.6) {
            this.mob.forcePickupItem(this.targetItem);
         }
      }
   }

   public void stop() {
      this.targetItem = null;
      this.mob.getNavigation().stop();
   }

   public boolean requiresUpdateEveryTick() {
      return true;
   }
}
