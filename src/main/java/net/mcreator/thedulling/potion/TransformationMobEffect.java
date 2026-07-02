package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.entity.ThraggagerEntity;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;

public class TransformationMobEffect extends MobEffect {
   public TransformationMobEffect() {
      super(MobEffectCategory.BENEFICIAL, -65281);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (!entity.level().isClientSide) {
         if (entity instanceof Villager villager) {
            if (entity.level() instanceof ServerLevel serverLevel) {
               ThraggagerEntity thraggager = (ThraggagerEntity)((EntityType)ThedullingModEntities.THRAGGAGER.get()).create(serverLevel);
               if (thraggager == null) {
                  villager.removeEffect(this);
               } else {
                  thraggager.moveTo(villager.getX(), villager.getY(), villager.getZ(), villager.getYRot(), villager.getXRot());
                  thraggager.setYHeadRot(villager.getYHeadRot());
                  thraggager.setYBodyRot(villager.yBodyRot);
                  if (villager.hasCustomName()) {
                     thraggager.setCustomName(villager.getCustomName());
                     thraggager.setCustomNameVisible(villager.isCustomNameVisible());
                  }

                  serverLevel.playSound(
                     null, villager.getX(), villager.getY(), villager.getZ(), SoundEvents.ZOMBIE_VILLAGER_CURE, SoundSource.NEUTRAL, 1.0F, 1.0F
                  );
                  serverLevel.addFreshEntity(thraggager);
                  villager.discard();
               }
            }
         } else {
            entity.removeEffect(this);
         }
      }
   }
}
