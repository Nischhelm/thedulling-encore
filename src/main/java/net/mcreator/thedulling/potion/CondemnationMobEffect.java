package net.mcreator.thedulling.potion;

import net.mcreator.thedulling.ThedullingDamageTypes;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeMap;

public class CondemnationMobEffect extends MobEffect {
   public static final String NBT_STORED_DAMAGE = "thedulling_condemn_stored_damage";
   public static final String NBT_PAYOUT_GUARD = "thedulling_condemn_payout_guard";
   public static final String NBT_MSG_CD_UNTIL = "thedulling_condemn_msg_cd_until";
   public static final String NBT_ACTIVE_FLAG = "thedulling_condemn_active";

   public CondemnationMobEffect() {
      super(MobEffectCategory.HARMFUL, -6612736);
   }

   public void addAttributeModifiers(LivingEntity entity, AttributeMap attributeMap, int amplifier) {
      super.addAttributeModifiers(entity, attributeMap, amplifier);
      if (!entity.level().isClientSide) {
         CompoundTag data = entity.getPersistentData();
         boolean wasAlreadyActive = data.getBoolean("thedulling_condemn_active");
         data.putBoolean("thedulling_condemn_active", true);
         data.putFloat("thedulling_condemn_stored_damage", 0.0F);
         data.putBoolean("thedulling_condemn_payout_guard", false);
         if (!wasAlreadyActive && entity instanceof ServerPlayer sp) {
            long now = entity.level().getGameTime();
            long cdUntil = data.getLong("thedulling_condemn_msg_cd_until");
            if (now >= cdUntil) {
               sp.displayClientMessage(
                  Component.literal("You are condemned: half the damage you take will be dealt again when this ends.").withStyle(ChatFormatting.RED), false
               );
               data.putLong("thedulling_condemn_msg_cd_until", now + 30L);
            }
         }
      }
   }

   public void removeAttributeModifiers(LivingEntity entity, AttributeMap attributeMap, int amplifier) {
      super.removeAttributeModifiers(entity, attributeMap, amplifier);
      if (!entity.level().isClientSide) {
         CompoundTag data = entity.getPersistentData();
         float stored = data.getFloat("thedulling_condemn_stored_damage");
         data.remove("thedulling_condemn_stored_damage");
         data.remove("thedulling_condemn_active");
         if (!entity.isAlive()) {
            data.remove("thedulling_condemn_payout_guard");
         } else {
            if (stored > 0.0F) {
               float payout = stored * 0.5F;
               data.putBoolean("thedulling_condemn_payout_guard", true);
               entity.hurt(ThedullingDamageTypes.condemning(entity.level()), payout);
               data.putBoolean("thedulling_condemn_payout_guard", false);
            }

            data.remove("thedulling_condemn_payout_guard");
         }
      }
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return duration % 5 == 0;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (entity.level() instanceof ServerLevel sl) {
         double var10 = entity.getX();
         double y = entity.getY() + (double)entity.getBbHeight() * 0.6;
         double z = entity.getZ();
         sl.sendParticles((SimpleParticleType)ThedullingModParticleTypes.CONDEMN.get(), var10, y, z, 2, 0.35, 0.45, 0.35, 0.0);
      }
   }
}
