package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ArcaneProtectionEvents {
   private static final int EQUIV_PROJECTILE_PROT_LEVEL_PER_PIECE = 10;
   private static final float DAMAGE_REDUCTION_PER_LEVEL = 0.08F;
   private static final float DAMAGE_REDUCTION_CAP = 0.8F;
   private static final float MAGIC_FLAT_REDUCTION = 0.5F;
   private static final int GLOWING_TICKS = 200;
   private static final int SLOWNESS_BASE_SECONDS = 5;
   private static final int SLOWNESS_SECONDS_PER_EXTRA_PIECE = 2;
   private static final int SLOWNESS_MAX_SECONDS = 11;
   private static final int SLOWNESS_AMPLIFIER = 1;
   private static final EquipmentSlot[] ARMOR_SLOTS = new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      LivingEntity victim = event.getEntity();
      if (!victim.level().isClientSide()) {
         int pieces = countArcanePieces(victim);
         if (pieces > 0) {
            DamageSource src = event.getSource();
            if (src.is(DamageTypeTags.IS_PROJECTILE)) {
               int totalVirtualLevel = pieces * 10;
               float reduction = Math.min(0.8F, 0.08F * (float)totalVirtualLevel);
               event.setAmount(event.getAmount() * (1.0F - reduction));
            }

            if (isMagicDamage(src)) {
               event.setAmount(event.getAmount() * 0.5F);
            }

            if (src.is(DamageTypeTags.IS_PROJECTILE) && src.getEntity() instanceof LivingEntity attacker && attacker != victim) {
               MobEffectInstance glow = attacker.getEffect(MobEffects.GLOWING);
               if (glow == null || glow.getDuration() < 200) {
                  attacker.addEffect(new MobEffectInstance(MobEffects.GLOWING, 200, 0, true, true, true));
               }

               int slowSeconds = 5 + 2 * (pieces - 1);
               if (slowSeconds > 11) {
                  slowSeconds = 11;
               }

               int slowTicks = slowSeconds * 20;
               MobEffectInstance slow = attacker.getEffect(MobEffects.MOVEMENT_SLOWDOWN);
               if (slow == null || slow.getAmplifier() < 1 || slow.getDuration() < slowTicks) {
                  attacker.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, slowTicks, 1, true, true, true));
               }
            }
         }
      }
   }

   private static boolean isMagicDamage(DamageSource src) {
      return src.is(DamageTypes.MAGIC) || src.is(DamageTypes.INDIRECT_MAGIC) || src.is(DamageTypes.DRAGON_BREATH) || src.is(DamageTypes.WITHER);
   }

   private static int countArcanePieces(LivingEntity ent) {
      int pieces = 0;

      for (EquipmentSlot slot : ARMOR_SLOTS) {
         ItemStack stack = ent.getItemBySlot(slot);
         if (!stack.isEmpty()) {
            int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.ARCANE_PROTECTION.get(), stack);
            if (lvl > 0) {
               pieces++;
            }
         }
      }

      return pieces;
   }
}
