package net.mcreator.thedulling;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.registries.ForgeRegistries;

public final class OmegaAltarRitualHooks {
   private OmegaAltarRitualHooks() {
   }

   public static void beforeDispense(ServerLevel level, BlockPos pos, Enchantment input, Enchantment output) {
      SoundEvent omega = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "omegaaltar"));
      if (omega != null) {
         level.playSound(null, pos, omega, SoundSource.BLOCKS, 10.0F, 1.0F);
      }

      Player p = level.getNearestPlayer((double)pos.getX() + 0.5, (double)pos.getY() + 0.5, (double)pos.getZ() + 0.5, 16.0, false);
      if (p != null) {
         p.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 300, 0, false, false, true));
      }
   }

   public static void beforeActivation(ServerLevel level, BlockPos pos) {
      beforeDispense(level, pos, null, null);
   }
}
