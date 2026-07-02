package net.mcreator.thedulling;

import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.phys.AABB;

public class ThroughWallsNearestTargetGoal<T extends LivingEntity> extends NearestAttackableTargetGoal<T> {
   @Nullable
   private final Predicate<LivingEntity> extraSelector;

   public ThroughWallsNearestTargetGoal(
      Mob mob, Class<T> targetType, int randomInterval, boolean mustSee, boolean mustReach, @Nullable Predicate<LivingEntity> selector
   ) {
      super(mob, targetType, randomInterval, mustSee, mustReach, selector);
      this.extraSelector = selector;
      this.targetConditions = TargetingConditions.forCombat().range(this.getFollowDistance()).ignoreLineOfSight().selector(selector);
   }

   public boolean canUse() {
      this.targetConditions = TargetingConditions.forCombat().range(this.getFollowDistance()).ignoreLineOfSight().selector(this.extraSelector);
      return super.canUse();
   }

   protected AABB getTargetSearchArea(double targetDistance) {
      return this.mob.getBoundingBox().inflate(targetDistance, targetDistance, targetDistance);
   }
}
