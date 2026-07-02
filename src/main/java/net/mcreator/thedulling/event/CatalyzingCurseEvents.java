package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class CatalyzingCurseEvents {
   private static final int MIN_XP = 1;
   private static final int MAX_XP = 2;

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      LivingEntity victim = event.getEntity();
      if (!(event.getAmount() <= 0.0F)) {
         if (victim.hasEffect((MobEffect)ThedullingModMobEffects.CATALYZING_CURSE.get())) {
            spawnCatalyzingXp(victim);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity victim = event.getEntity();
      if (victim.hasEffect((MobEffect)ThedullingModMobEffects.CATALYZING_CURSE.get())) {
         spawnCatalyzingXp(victim);
      }
   }

   private static void spawnCatalyzingXp(LivingEntity victim) {
      if (victim.level() instanceof ServerLevel serverLevel) {
         int amount = 1 + victim.getRandom().nextInt(2);
         ExperienceOrb orb = new ExperienceOrb(serverLevel, victim.getX(), victim.getY() + 0.5, victim.getZ(), amount);
         serverLevel.addFreshEntity(orb);
      }
   }
}
