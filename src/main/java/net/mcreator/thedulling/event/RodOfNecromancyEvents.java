package net.mcreator.thedulling.event;

import net.mcreator.thedulling.RodOfNecromancyMinionManager;
import net.mcreator.thedulling.entity.BonelingEntity;
import net.mcreator.thedulling.entity.SavageSkeletonEntity;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class RodOfNecromancyEvents {
   @SubscribeEvent
   public static void onOwnerCombat(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      Entity attacker = event.getSource().getEntity();
      if (attacker instanceof ServerPlayer owner) {
         if (!RodOfNecromancyMinionManager.isOwnedMinion(owner, victim)) {
            RodOfNecromancyMinionManager.commandOwnedMinions(owner, victim);
         }
      } else {
         if (victim instanceof ServerPlayer owner
            && attacker instanceof LivingEntity livingAttacker
            && !RodOfNecromancyMinionManager.isOwnedMinion(owner, livingAttacker)) {
            RodOfNecromancyMinionManager.commandOwnedMinions(owner, livingAttacker);
         }
      }
   }

   @SubscribeEvent
   public static void onMinionAttack(LivingAttackEvent event) {
      LivingEntity victim = event.getEntity();
      Entity attacker = event.getSource().getEntity();
      if (attacker instanceof BonelingEntity boneling) {
         if (boneling.isInvalidMinionTarget(victim)) {
            event.setCanceled(true);
            boneling.setTarget(null);
         }
      } else {
         if (attacker instanceof SavageSkeletonEntity savage && savage.isNecromancyMinion() && savage.isInvalidMinionTarget(victim)) {
            event.setCanceled(true);
            savage.setTarget(null);
         }
      }
   }

   @SubscribeEvent
   public static void onMinionDrops(LivingDropsEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity instanceof BonelingEntity) {
         event.getDrops().clear();
      } else {
         if (entity instanceof SavageSkeletonEntity savage && savage.isNecromancyMinion()) {
            event.getDrops().clear();
         }
      }
   }

   @SubscribeEvent
   public static void onMinionXp(LivingExperienceDropEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity instanceof BonelingEntity) {
         event.setDroppedExperience(0);
      } else {
         if (entity instanceof SavageSkeletonEntity savage && savage.isNecromancyMinion()) {
            event.setDroppedExperience(0);
         }
      }
   }
}
