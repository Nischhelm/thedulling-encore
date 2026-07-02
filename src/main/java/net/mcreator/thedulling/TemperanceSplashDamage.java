package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class TemperanceSplashDamage {
   private static final String REENTRY_GUARD = "thedulling_temperance_splash";

   @SubscribeEvent
   public static void onLivingDamage(LivingDamageEvent event) {
      if (!event.getEntity().level().isClientSide) {
         LivingEntity primaryTarget = event.getEntity();
         DamageSource source = event.getSource();
         Entity srcEntity = source.getEntity();
         if (srcEntity instanceof LivingEntity attacker) {
            if (source.getDirectEntity() == srcEntity) {
               if (attacker.getMainHandItem().getItem() == ThedullingModItems.TEMPERANCE.get()) {
                  if (!attacker.getPersistentData().getBoolean("thedulling_temperance_splash")) {
                     if (attacker.getRandom().nextInt(100) == 0) {
                        SoundEvent bonk = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "bonk"));
                        if (bonk != null) {
                           primaryTarget.level().playSound(null, primaryTarget.blockPosition(), bonk, SoundSource.PLAYERS, 1.0F, 1.0F);
                        }
                     }

                     float splashDamage = event.getAmount() * 0.5F;
                     if (!(splashDamage <= 0.0F)) {
                        attacker.getPersistentData().putBoolean("thedulling_temperance_splash", true);

                        try {
                           double radius = 3.0;
                           double radiusSqr = 9.0;
                           AABB box = primaryTarget.getBoundingBox().inflate(3.0);
                           EntityType<?> hitType = primaryTarget.getType();

                           for (LivingEntity nearby : primaryTarget.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e != primaryTarget)) {
                              if (!(nearby.distanceToSqr(primaryTarget) > 9.0)) {
                                 boolean isMonster = nearby instanceof Monster;
                                 boolean sameSpecies = nearby.getType() == hitType;
                                 if (isMonster || sameSpecies) {
                                    nearby.hurt(source, splashDamage);
                                 }
                              }
                           }
                        } finally {
                           attacker.getPersistentData().remove("thedulling_temperance_splash");
                        }
                     }
                  }
               }
            }
         }
      }
   }
}
