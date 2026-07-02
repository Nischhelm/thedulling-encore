package net.mcreator.thedulling.event;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.AttributeModifier.Operation;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class ShadowSneakEvents {
   private static final UUID SHADOW_SNEAK_SPEED_UUID = UUID.fromString("a1f7a2f2-2b4e-4d9e-9d8b-5f6b7e9283c1");
   private static final double SHADOW_SNEAK_SPEED_MULTIPLIER = 2.4;

   private ShadowSneakEvents() {
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            if (player.isAlive()) {
               AttributeInstance movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
               if (movementSpeed != null) {
                  boolean hasShadowSneak = hasShadowSneakEquipped(player);
                  boolean active = hasShadowSneak && player.isShiftKeyDown() && !player.isSpectator();
                  AttributeModifier existingModifier = movementSpeed.getModifier(SHADOW_SNEAK_SPEED_UUID);
                  if (active) {
                     if (existingModifier == null) {
                        movementSpeed.addTransientModifier(
                           new AttributeModifier(SHADOW_SNEAK_SPEED_UUID, "Shadow Sneak crouch speed", 2.4, Operation.MULTIPLY_TOTAL)
                        );
                     }

                     MobEffectInstance currentInvis = player.getEffect(MobEffects.INVISIBILITY);
                     if (currentInvis == null || currentInvis.getDuration() <= 60) {
                        player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 100, 0, false, false, false));
                     }
                  } else if (existingModifier != null) {
                     movementSpeed.removeModifier(SHADOW_SNEAK_SPEED_UUID);
                  }
               }
            }
         }
      }
   }

   private static boolean hasShadowSneakEquipped(Player player) {
      for (ItemStack stack : player.getArmorSlots()) {
         if (EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.SHADOW_SNEAK.get(), stack) > 0) {
            return true;
         }
      }

      return false;
   }
}
