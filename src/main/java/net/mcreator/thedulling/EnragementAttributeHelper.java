package net.mcreator.thedulling;

import java.util.UUID;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;

public class EnragementAttributeHelper {
   private static final UUID ENRAGED_DAMAGE_UUID = UUID.fromString("3cc77fb5-0ba3-4ae4-a3d1-125fcf5f6d11");
   private static final UUID ENRAGED_ATTACK_KNOCKBACK_UUID = UUID.fromString("a5aa9d08-01bd-4f4a-8f54-105f02a8f3a4");

   public static void applyFodderMeleeBoost(LivingEntity entity) {
      if (entity != null && !entity.level().isClientSide()) {
         if (EnragementManager.isEnraged(entity)) {
            ensureDamageBonus(entity);
            ensureKnockbackBonus(entity);
         } else {
            removeDamageBonus(entity);
            removeKnockbackBonus(entity);
         }
      }
   }

   private static void ensureDamageBonus(LivingEntity entity) {
      AttributeInstance damage = entity.getAttribute(Attributes.ATTACK_DAMAGE);
      if (damage != null && damage.getModifier(ENRAGED_DAMAGE_UUID) == null) {
         damage.addPermanentModifier(new AttributeModifier(ENRAGED_DAMAGE_UUID, "Dulling enraged fodder melee damage", 2.0, Operation.ADDITION));
      }
   }

   private static void ensureKnockbackBonus(LivingEntity entity) {
      AttributeInstance knockback = entity.getAttribute(Attributes.ATTACK_KNOCKBACK);
      if (knockback != null && knockback.getModifier(ENRAGED_ATTACK_KNOCKBACK_UUID) == null) {
         knockback.addPermanentModifier(
            new AttributeModifier(ENRAGED_ATTACK_KNOCKBACK_UUID, "Dulling enraged fodder attack knockback", 1.0, Operation.MULTIPLY_TOTAL)
         );
      }
   }

   private static void removeDamageBonus(LivingEntity entity) {
      AttributeInstance damage = entity.getAttribute(Attributes.ATTACK_DAMAGE);
      if (damage != null && damage.getModifier(ENRAGED_DAMAGE_UUID) != null) {
         damage.removeModifier(ENRAGED_DAMAGE_UUID);
      }
   }

   private static void removeKnockbackBonus(LivingEntity entity) {
      AttributeInstance knockback = entity.getAttribute(Attributes.ATTACK_KNOCKBACK);
      if (knockback != null && knockback.getModifier(ENRAGED_ATTACK_KNOCKBACK_UUID) != null) {
         knockback.removeModifier(ENRAGED_ATTACK_KNOCKBACK_UUID);
      }
   }
}
