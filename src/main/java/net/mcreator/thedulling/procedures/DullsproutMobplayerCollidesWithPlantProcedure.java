package net.mcreator.thedulling.procedures;

import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;

public class DullsproutMobplayerCollidesWithPlantProcedure {
   private static final String NBT_LAST_APPLY_TICK = "thedulling_dullsprout_last_apply";

   public static void execute(Entity entity) {
      if (entity instanceof LivingEntity living) {
         if (!living.level().isClientSide()) {
            long now = living.level().getGameTime();
            CompoundTag data = living.getPersistentData();
            long last = data.getLong("thedulling_dullsprout_last_apply");
            if (now - last >= 10L) {
               data.putLong("thedulling_dullsprout_last_apply", now);
               boolean isDullAlly = living.getAttributes().hasAttribute((Attribute)ThedullingModAttributes.DULL.get());
               if (isDullAlly) {
                  living.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0, true, true));
               } else {
                  if (living.getMaxHealth() >= 200.0F) {
                     return;
                  }

                  living.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.HERETIC.get(), 20, 0, true, true));
               }
            }
         }
      }
   }
}
