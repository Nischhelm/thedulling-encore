package net.mcreator.thedulling;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.event.entity.living.LivingEvent.LivingVisibilityEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class PersecutedAggroRangeEvents {
   private static final TagKey<EntityType<?>> DULL_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   private PersecutedAggroRangeEvents() {
   }

   @SubscribeEvent
   public static void onLivingVisibility(LivingVisibilityEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide) {
         if (victim.hasEffect((MobEffect)ThedullingModMobEffects.PERSECUTED.get())) {
            if (event.getLookingEntity() instanceof LivingEntity lookingLiving) {
               if (lookingLiving.getType().is(DULL_TAG)) {
                  event.modifyVisibility(2.0);
               }
            }
         }
      }
   }
}
