package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.BurgeoningSporeEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class BirchToxinDeathEvents {
   @SubscribeEvent
   public static void onLivingDeath(LivingDeathEvent event) {
      LivingEntity entity = event.getEntity();
      if (entity.level() instanceof ServerLevel level) {
         if (entity.getEffect((MobEffect)ThedullingModMobEffects.BIRCH_TOXIN.get()) != null) {
            for (int i = 0; i < 3; i++) {
               BurgeoningSporeEntity spore = new BurgeoningSporeEntity((EntityType<BurgeoningSporeEntity>)ThedullingModEntities.BURGEONING_SPORE.get(), level);
               double x = entity.getX() + (level.random.nextDouble() - 0.5) * 1.5;
               double y = entity.getY() + 0.25 + level.random.nextDouble() * 0.5;
               double z = entity.getZ() + (level.random.nextDouble() - 0.5) * 1.5;
               spore.moveTo(x, y, z, level.random.nextFloat() * 360.0F, 0.0F);
               spore.setDeltaMovement(
                  (level.random.nextDouble() - 0.5) * 0.15, 0.04 + level.random.nextDouble() * 0.06, (level.random.nextDouble() - 0.5) * 0.15
               );
               level.addFreshEntity(spore);
            }
         }
      }
   }
}
