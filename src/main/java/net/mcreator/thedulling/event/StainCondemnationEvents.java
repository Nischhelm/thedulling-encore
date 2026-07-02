package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraftforge.event.entity.EntityStruckByLightningEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class StainCondemnationEvents {
   private static final String STAIN_BOLT_OWNER_NBT = "thedulling_stain_bolt_owner";
   private static final TagKey<EntityType<?>> DULL_TAG_MC = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("minecraft", "dull"));

   private static boolean isDull(LivingEntity e) {
      if (e == null) {
         return false;
      } else if (e.getTags().contains("dull")) {
         return true;
      } else if (e.getType().is(DULL_TAG_MC)) {
         return true;
      } else {
         try {
            AttributeInstance inst = e.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
            return inst != null && inst.getValue() > 0.0;
         } catch (Throwable var2) {
            return false;
         }
      }
   }

   @SubscribeEvent
   public static void onStruckByLightning(EntityStruckByLightningEvent event) {
      if (event.getEntity() instanceof LivingEntity victim) {
         if (!victim.level().isClientSide) {
            LightningBolt bolt = event.getLightning();
            if (bolt != null) {
               CompoundTag pd = bolt.getPersistentData();
               if (pd.hasUUID("thedulling_stain_bolt_owner")) {
                  if (!isDull(victim)) {
                     try {
                        victim.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.CONDEMNATION.get(), 600, 0));
                     } catch (Throwable var5) {
                     }
                  }
               }
            }
         }
      }
   }
}
