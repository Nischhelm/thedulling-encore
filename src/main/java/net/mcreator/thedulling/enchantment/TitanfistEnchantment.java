package net.mcreator.thedulling.enchantment;

import java.util.List;
import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentCategory;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.Enchantment.Rarity;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.EntityAttributeModificationEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

public class TitanfistEnchantment extends Enchantment {
   private static final EnchantmentCategory ENCHANTMENT_CATEGORY = EnchantmentCategory.create(
      "thedulling_titanfist", item -> Enchantments.KNOCKBACK.canEnchant(new ItemStack(item))
   );
   private static final UUID BLOCK_REACH_UUID = UUID.fromString("7a8d4f0e-6a5a-4e0f-8c8b-0cc2b2a4f2c1");
   private static final UUID ENTITY_REACH_UUID = UUID.fromString("c2c45b40-0e06-4c2c-bfc1-6fdc3bb2b4d7");
   private static final UUID ATTACK_KNOCKBACK_UUID = UUID.fromString("0f8d7c4d-1ef5-4fd6-a0b4-2f6c2a9fd21a");
   private static final String TF_KB_TICKS = "thedulling_titanfist_kbTicks";
   private static final String TF_KB_X = "thedulling_titanfist_kbX";
   private static final String TF_KB_Z = "thedulling_titanfist_kbZ";
   private static final String TF_KB_STR = "thedulling_titanfist_kbStr";

   public TitanfistEnchantment() {
      super(Rarity.VERY_RARE, ENCHANTMENT_CATEGORY, EquipmentSlot.values());
   }

   public int getMaxLevel() {
      return 1;
   }

   public int getMinCost(int level) {
      return 1 + level * 10;
   }

   public int getMaxCost(int level) {
      return 6 + level * 10;
   }

   protected boolean checkCompatibility(Enchantment enchantment) {
      return super.checkCompatibility(enchantment) && !List.of(Enchantments.KNOCKBACK).contains(enchantment);
   }

   public boolean isDiscoverable() {
      return false;
   }

   public boolean isTradeable() {
      return false;
   }

   @EventBusSubscriber
   public static class Events {
      @SubscribeEvent
      public static void onLivingTick(LivingTickEvent event) {
         LivingEntity victim = event.getEntity();
         if (victim != null && !victim.level().isClientSide) {
            CompoundTag tag = victim.getPersistentData();
            int ticks = tag.getInt("thedulling_titanfist_kbTicks");
            if (ticks > 0) {
               if (ticks > 1) {
                  tag.putInt("thedulling_titanfist_kbTicks", ticks - 1);
               } else {
                  tag.remove("thedulling_titanfist_kbTicks");
                  double strength = tag.getDouble("thedulling_titanfist_kbStr");
                  double x = tag.getDouble("thedulling_titanfist_kbX");
                  double z = tag.getDouble("thedulling_titanfist_kbZ");
                  tag.remove("thedulling_titanfist_kbStr");
                  tag.remove("thedulling_titanfist_kbX");
                  tag.remove("thedulling_titanfist_kbZ");
                  if (!(strength <= 0.0)) {
                     if (victim.isAlive()) {
                        victim.knockback(strength, x, z);
                     }
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void onLivingHurt(LivingHurtEvent event) {
         if (event.getEntity() != null && event.getSource() != null) {
            if (!event.getEntity().level().isClientSide()) {
               if (event.getSource().getEntity() instanceof LivingEntity attacker) {
                  Entity direct = event.getSource().getDirectEntity();
                  if (direct == null || direct == attacker) {
                     ItemStack main = attacker.getMainHandItem();
                     ItemStack off = attacker.getOffhandItem();
                     int lvlMain = main.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.TITANFIST.get(), main);
                     int lvlOff = off.isEmpty() ? 0 : EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.TITANFIST.get(), off);
                     int lvl = Math.max(lvlMain, lvlOff);
                     if (lvl > 0) {
                        LivingEntity victim = event.getEntity();
                        double strength = 2.35;
                        double dx = victim.getX() - attacker.getX();
                        double dz = victim.getZ() - attacker.getZ();
                        double len = Math.sqrt(dx * dx + dz * dz);
                        if (len < 1.0E-4) {
                           float yawRad = attacker.getYRot() * (float) (Math.PI / 180.0);
                           dx = (double)(-Mth.sin(yawRad));
                           dz = (double)Mth.cos(yawRad);
                           len = 1.0;
                        }

                        dx /= len;
                        dz /= len;
                        double resist = victim.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE);
                        double scale = Math.max(0.0, 1.0 - resist);
                        double vx = dx * strength * scale;
                        double vz = dz * strength * scale;
                        victim.push(vx, 0.1, vz);
                        victim.setOnGround(false);
                     }
                  }
               }
            }
         }
      }

      @SubscribeEvent
      public static void onItemAttributeModifiers(ItemAttributeModifierEvent event) {
         ItemStack stack = event.getItemStack();
         if (!stack.isEmpty()) {
            EquipmentSlot slot = event.getSlotType();
            if (slot == EquipmentSlot.MAINHAND || slot == EquipmentSlot.OFFHAND) {
               int lvl = EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.TITANFIST.get(), stack);
               if (lvl > 0) {
                  event.addModifier(
                     Attributes.ATTACK_KNOCKBACK,
                     new AttributeModifier(TitanfistEnchantment.ATTACK_KNOCKBACK_UUID, "thedulling:titanfist_attack_knockback", 3.0, Operation.ADDITION)
                  );
                  event.addModifier(
                     (Attribute)ForgeMod.BLOCK_REACH.get(),
                     new AttributeModifier(TitanfistEnchantment.BLOCK_REACH_UUID, "thedulling:titanfist_block_reach", 0.5, Operation.MULTIPLY_TOTAL)
                  );
                  event.addModifier(
                     (Attribute)ForgeMod.ENTITY_REACH.get(),
                     new AttributeModifier(TitanfistEnchantment.ENTITY_REACH_UUID, "thedulling:titanfist_entity_reach", 0.5, Operation.MULTIPLY_TOTAL)
                  );
               }
            }
         }
      }
   }

   @EventBusSubscriber(
      bus = Bus.MOD
   )
   public static class ModBusEvents {
      @SubscribeEvent
      public static void onEntityAttributeModification(EntityAttributeModificationEvent event) {
         event.add(EntityType.PLAYER, (Attribute)ForgeMod.BLOCK_REACH.get());
         event.add(EntityType.PLAYER, (Attribute)ForgeMod.ENTITY_REACH.get());
      }
   }
}
