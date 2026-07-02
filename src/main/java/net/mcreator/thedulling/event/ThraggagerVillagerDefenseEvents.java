package net.mcreator.thedulling.event;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ThraggagerVillagerDefenseEvents {
   private static final Map<UUID, Long> VILLAGER_THREATS = new ConcurrentHashMap<>();
   private static final long VILLAGER_THREAT_TICKS = 24000L;

   public static boolean isMarkedVillagerThreat(LivingEntity entity) {
      if (entity == null) {
         return false;
      } else {
         Long expiresAt = VILLAGER_THREATS.get(entity.getUUID());
         if (expiresAt == null) {
            return false;
         } else {
            long now = entity.level().getGameTime();
            if (now > expiresAt) {
               VILLAGER_THREATS.remove(entity.getUUID());
               return false;
            } else {
               return true;
            }
         }
      }
   }

   private static void markVillagerThreat(LivingEntity entity) {
      if (entity != null) {
         long now = entity.level().getGameTime();
         VILLAGER_THREATS.put(entity.getUUID(), now + 24000L);
      }
   }

   @SubscribeEvent
   public static void onVillagerHurt(LivingHurtEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         if (event.getEntity() instanceof Villager) {
            if (event.getSource().getEntity() instanceof LivingEntity livingAttacker && !(livingAttacker instanceof Villager)) {
               markVillagerThreat(livingAttacker);
            }
         }
      }
   }

   @SubscribeEvent
   public static void onVillagerDeath(LivingDeathEvent event) {
      if (!event.getEntity().level().isClientSide()) {
         if (event.getEntity() instanceof Villager) {
            if (event.getSource().getEntity() instanceof LivingEntity livingKiller && !(livingKiller instanceof Villager)) {
               markVillagerThreat(livingKiller);
            }
         }
      }
   }
}
