package net.mcreator.thedulling.system;

import java.util.UUID;
import net.mcreator.thedulling.item.ShadowArmorItem;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.living.LivingEvent.LivingJumpEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ShadowArmorEffectsHandler {
   private static final int NV_REFRESH_TICKS = 220;
   private static final int DARK_LIGHT_MAX = 6;
   private static final int INVIS_LIGHT_MAX = 6;
   private static final UUID BOOTS_SPEED_UUID = UUID.fromString("4ec5933e-3d38-4a8e-a0e4-9a7da54879d1");
   private static final UUID LEGS_STEP_UUID = UUID.fromString("aa17700e-0556-4f46-b636-7c04c06d9d83");

   private ShadowArmorEffectsHandler() {
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide) {
            ShadowArmorEffectsHandler.ArmorState armor = ShadowArmorEffectsHandler.ArmorState.of(player);
            if (armor.hasHelmet) {
               player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 220, 0, false, false, true));
               if (player.hasEffect(MobEffects.BLINDNESS)) {
                  player.removeEffect(MobEffects.BLINDNESS);
               }
            }

            if (armor.fullSet) {
               int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
               if (light <= 6) {
                  player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 40, 0, false, false, true));
               }
            }

            applyMovementSpeedModifier(player, armor);
            applyStepHeightModifier(player, armor);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingHurt(LivingHurtEvent event) {
      if (event.getEntity() instanceof Player player) {
         if (!player.level().isClientSide) {
            ShadowArmorEffectsHandler.ArmorState armor = ShadowArmorEffectsHandler.ArmorState.of(player);
            if (armor.hasChestplate) {
               int light = player.level().getMaxLocalRawBrightness(player.blockPosition());
               if (light <= 6) {
                  float multiplier = armor.fullSet ? 0.6F : 0.8F;
                  event.setAmount(event.getAmount() * multiplier);
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLivingJump(LivingJumpEvent event) {
      if (event.getEntity() instanceof Player player) {
         ShadowArmorEffectsHandler.ArmorState armor = ShadowArmorEffectsHandler.ArmorState.of(player);
         if (armor.hasLeggings) {
            double heightMultiplier = armor.fullSet ? 2.0 : 1.5;
            double velocityMultiplier = Math.sqrt(heightMultiplier);
            Vec3 motion = player.getDeltaMovement();
            player.setDeltaMovement(motion.x, motion.y * velocityMultiplier, motion.z);
            player.hasImpulse = true;
         }
      }
   }

   private static void applyMovementSpeedModifier(Player player, ShadowArmorEffectsHandler.ArmorState armor) {
      AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
      if (speed != null) {
         speed.removeModifier(BOOTS_SPEED_UUID);
         if (armor.hasBoots) {
            double amount = armor.fullSet ? 1.0 : 0.5;
            speed.addTransientModifier(new AttributeModifier(BOOTS_SPEED_UUID, "Shadow armor movement speed", amount, Operation.MULTIPLY_TOTAL));
         }
      }
   }

   private static void applyStepHeightModifier(Player player, ShadowArmorEffectsHandler.ArmorState armor) {
      AttributeInstance stepHeight = player.getAttribute((Attribute)ForgeMod.STEP_HEIGHT_ADDITION.get());
      if (stepHeight != null) {
         stepHeight.removeModifier(LEGS_STEP_UUID);
         if (armor.hasLeggings) {
            double amount = armor.fullSet ? 1.0 : 0.5;
            stepHeight.addTransientModifier(new AttributeModifier(LEGS_STEP_UUID, "Shadow armor step height", amount, Operation.ADDITION));
         }
      }
   }

   private static final class ArmorState {
      private final boolean hasHelmet;
      private final boolean hasChestplate;
      private final boolean hasLeggings;
      private final boolean hasBoots;
      private final boolean fullSet;

      private ArmorState(boolean hasHelmet, boolean hasChestplate, boolean hasLeggings, boolean hasBoots) {
         this.hasHelmet = hasHelmet;
         this.hasChestplate = hasChestplate;
         this.hasLeggings = hasLeggings;
         this.hasBoots = hasBoots;
         this.fullSet = hasHelmet && hasChestplate && hasLeggings && hasBoots;
      }

      private static ShadowArmorEffectsHandler.ArmorState of(Player player) {
         ItemStack head = player.getItemBySlot(EquipmentSlot.HEAD);
         ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
         ItemStack legs = player.getItemBySlot(EquipmentSlot.LEGS);
         ItemStack feet = player.getItemBySlot(EquipmentSlot.FEET);
         boolean hasHelmet = head.getItem() instanceof ShadowArmorItem.Helmet;
         boolean hasChestplate = chest.getItem() instanceof ShadowArmorItem.Chestplate;
         boolean hasLeggings = legs.getItem() instanceof ShadowArmorItem.Leggings;
         boolean hasBoots = feet.getItem() instanceof ShadowArmorItem.Boots;
         return new ShadowArmorEffectsHandler.ArmorState(hasHelmet, hasChestplate, hasLeggings, hasBoots);
      }
   }
}
