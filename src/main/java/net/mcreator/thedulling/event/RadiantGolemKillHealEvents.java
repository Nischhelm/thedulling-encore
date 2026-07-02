package net.mcreator.thedulling.event;

import net.mcreator.thedulling.entity.RadiantGolemEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class RadiantGolemKillHealEvents {
   private static final float KILL_HEAL_AMOUNT = 15.0F;

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      if (event != null && event.getEntity() != null && !event.getEntity().level().isClientSide) {
         RadiantGolemEntity golem = getRadiantGolemKiller(event);
         if (golem != null && golem.isAlive()) {
            if (event.getEntity() != golem) {
               golem.heal(15.0F);
            }
         }
      }
   }

   private static RadiantGolemEntity getRadiantGolemKiller(LivingDeathEvent event) {
      Entity sourceEntity = event.getSource().getEntity();
      if (sourceEntity instanceof RadiantGolemEntity) {
         return (RadiantGolemEntity)sourceEntity;
      } else {
         if (event.getSource().getDirectEntity() instanceof Projectile projectile) {
            Entity var5 = projectile.getOwner();
            if (var5 instanceof RadiantGolemEntity) {
               return (RadiantGolemEntity)var5;
            }
         }

         return null;
      }
   }
}
