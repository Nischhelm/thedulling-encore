package net.mcreator.thedulling;

import net.mcreator.thedullingmixin.NearestAttackableTargetGoalAccessor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class OverworldRetaliationHandler {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   @SubscribeEvent
   public static void onEntityJoinLevel(EntityJoinLevelEvent event) {
      if (!event.getLevel().isClientSide()) {
         if (event.getEntity() instanceof Mob mob) {
            if (!mob.getType().is(DULL_TAG)) {
               if (!hasInjectedDullTargetGoal(mob)) {
                  int playerGoalPriority = findPlayerTargetPriority(mob);
                  if (playerGoalPriority != Integer.MAX_VALUE) {
                     mob.targetSelector.addGoal(playerGoalPriority, new OverworldRetaliationHandler.TargetDullEntitiesGoal(mob));
                  }
               }
            }
         }
      }
   }

   private static boolean hasInjectedDullTargetGoal(Mob mob) {
      for (WrappedGoal wrapped : mob.targetSelector.getAvailableGoals()) {
         if (wrapped.getGoal() instanceof OverworldRetaliationHandler.TargetDullEntitiesGoal) {
            return true;
         }
      }

      return false;
   }

   private static int findPlayerTargetPriority(Mob mob) {
      int best = Integer.MAX_VALUE;

      for (WrappedGoal wrapped : mob.targetSelector.getAvailableGoals()) {
         Goal goal = wrapped.getGoal();
         if (targetsPlayers(goal)) {
            best = Math.min(best, wrapped.getPriority());
         }
      }

      return best;
   }

   private static boolean targetsPlayers(Goal goal) {
      if (goal instanceof NearestAttackableTargetGoal<?> nearestGoal) {
         if (!(nearestGoal instanceof NearestAttackableTargetGoalAccessor accessor)) {
            return false;
         } else {
            Class<?> targetType = accessor.thedulling$getTargetType();
            return targetType != null && Player.class.isAssignableFrom(targetType);
         }
      } else {
         return false;
      }
   }

   private static class TargetDullEntitiesGoal extends NearestAttackableTargetGoal<LivingEntity> {
      public TargetDullEntitiesGoal(Mob mob) {
         super(
            mob,
            LivingEntity.class,
            true,
            target -> target != null && target.isAlive() && target.getType().is(OverworldRetaliationHandler.DULL_TAG) && target != mob && mob.canAttack(target)
         );
      }
   }
}
