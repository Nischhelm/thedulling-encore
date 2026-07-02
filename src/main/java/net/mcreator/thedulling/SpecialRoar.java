package net.mcreator.thedulling;

import net.mcreator.thedulling.entity.ColossusEntity;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.registries.ForgeRegistries;

public class SpecialRoar implements IColossusSpecial {
   @Override
   public int id() {
      return 2;
   }

   @Override
   public int durationTicks(ColossusEntity col) {
      return 80;
   }

   private static MobEffect effectById(String id) {
      return (MobEffect)ForgeRegistries.MOB_EFFECTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", id));
   }

   @Override
   public void start(ColossusEntity col, LivingEntity target) {
      col.disableIdleGoals();
      col.hardStop();
      SoundEvent roar = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "colossusroar"));
      if (roar != null) {
         col.playSound(roar, 100.0F, 1.0F);
      }
   }

   @Override
   public boolean tick(ColossusEntity col) {
      col.hardStop();
      return false;
   }

   @Override
   public void finish(ColossusEntity col) {
      AABB box = col.getBoundingBox().inflate(16.0);

      for (LivingEntity le : col.level().getEntitiesOfClass(LivingEntity.class, box)) {
         if (le != col) {
            boolean hasDull = le.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get());
            if (!hasDull) {
               MobEffect nycto = effectById("persecuted");
               MobEffect crush = effectById("armor_crush");
               le.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 300, 0));
               if (nycto != null) {
                  le.addEffect(new MobEffectInstance(nycto, 300, 0));
               }

               if (crush != null) {
                  le.addEffect(new MobEffectInstance(crush, 300, 0));
               }

               le.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 0));
            } else {
               le.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 200, 2));
               le.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1));
            }
         }
      }

      col.enableIdleGoals();
   }
}
