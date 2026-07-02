package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModAttributes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.item.ItemStack;

public class HERETICMobEffect extends MobEffect {
   private static final ResourceKey<DamageType> HERETIC_DAMAGE_TYPE_KEY = ResourceKey.create(
      Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "heretic_damage")
   );

   public HERETICMobEffect() {
      super(MobEffectCategory.HARMFUL, 2250035);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration % 20 == 0;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (!entity.level().isClientSide) {
         if (entity instanceof OwnableEntity own && own.getOwner() != null) {
            return;
         }

         if (entity instanceof AbstractHorse ah && ah.isTamed()) {
            return;
         }

         AttributeInstance inst = entity.getAttribute((Attribute)ThedullingModAttributes.DULL.get());
         if (inst == null || !(inst.getValue() > 0.0)) {
            float maxHp = entity.getMaxHealth();
            if (!(maxHp <= 0.0F)) {
               float amount = Math.min(10.0F, Math.max(1.0F, maxHp * 0.1F));
               if (entity.level() instanceof ServerLevel serverLevel) {
                  DamageSource hereticSource = new DamageSource(
                     serverLevel.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(HERETIC_DAMAGE_TYPE_KEY)
                  );
                  entity.hurt(hereticSource, amount);
               } else {
                  entity.hurt(entity.damageSources().generic(), amount);
               }
            }
         }
      }
   }
}
