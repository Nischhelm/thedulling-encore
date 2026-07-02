package net.mcreator.thedulling.event;

import java.util.UUID;
import net.mcreator.thedulling.init.ThedullingModEnchantments;
import net.minecraft.tags.BlockTags;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public final class WraithSpeedEvents {
   private static final UUID WRAITH_SPEED_UUID = UUID.fromString("c6f77ac2-b2fe-45a3-a5a9-6d4d8b2d9f41");
   private static final double WRAITH_SPEED_BONUS = 1.1;

   private WraithSpeedEvents() {
   }

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (!player.level().isClientSide()) {
            if (player.isAlive()) {
               AttributeInstance movementSpeed = player.getAttribute(Attributes.MOVEMENT_SPEED);
               if (movementSpeed != null) {
                  boolean active = hasWraithSpeedEquipped(player)
                     && player.onGround()
                     && !player.isPassenger()
                     && !player.isFallFlying()
                     && !player.getAbilities().flying
                     && isOnSoulSpeedSurface(player);
                  AttributeModifier existingModifier = movementSpeed.getModifier(WRAITH_SPEED_UUID);
                  if (active) {
                     if (existingModifier == null) {
                        movementSpeed.addTransientModifier(new AttributeModifier(WRAITH_SPEED_UUID, "Wraith Speed bonus", 1.1, Operation.ADDITION));
                     }

                     MobEffectInstance currentResist = player.getEffect(MobEffects.DAMAGE_RESISTANCE);
                     if (currentResist == null || currentResist.getAmplifier() < 1 || currentResist.getDuration() <= 60) {
                        player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 200, 1, false, false, false));
                     }

                     MobEffectInstance currentFireRes = player.getEffect(MobEffects.FIRE_RESISTANCE);
                     if (currentFireRes == null || currentFireRes.getAmplifier() < 1 || currentFireRes.getDuration() <= 60) {
                        player.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 200, 1, false, false, false));
                     }
                  } else if (existingModifier != null) {
                     movementSpeed.removeModifier(WRAITH_SPEED_UUID);
                  }
               }
            }
         }
      }
   }

   private static boolean hasWraithSpeedEquipped(Player player) {
      for (ItemStack stack : player.getArmorSlots()) {
         if (EnchantmentHelper.getItemEnchantmentLevel((Enchantment)ThedullingModEnchantments.WRAITH_SPEED.get(), stack) > 0) {
            return true;
         }
      }

      return false;
   }

   private static boolean isOnSoulSpeedSurface(Player player) {
      BlockState feetState = player.getFeetBlockState();
      if (feetState.is(BlockTags.SOUL_SPEED_BLOCKS)) {
         return true;
      } else {
         BlockState onState = player.level().getBlockState(player.getOnPos());
         return onState.is(BlockTags.SOUL_SPEED_BLOCKS);
      }
   }
}
