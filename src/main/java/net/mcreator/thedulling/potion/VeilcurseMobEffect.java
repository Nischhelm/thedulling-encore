package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.init.ThedullingModEntities;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;

public class VeilcurseMobEffect extends MobEffect {
   public VeilcurseMobEffect() {
      super(MobEffectCategory.HARMFUL, -1);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration % 5 == 0;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (!entity.level().isClientSide) {
         if (entity.level() instanceof ServerLevel server) {
            if (server.getRandom().nextInt(10) == 0) {
               Entity veil = ((EntityType)ThedullingModEntities.VEIL.get()).create(server);
               if (veil != null) {
                  veil.moveTo(entity.getX(), entity.getY(), entity.getZ(), entity.getYRot(), 0.0F);
                  if (veil instanceof Mob mob) {
                     mob.finalizeSpawn(server, server.getCurrentDifficultyAt(mob.blockPosition()), MobSpawnType.TRIGGERED, null, null);
                  }

                  server.addFreshEntity(veil);
               }
            }
         }
      }
   }
}
