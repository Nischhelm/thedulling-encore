package net.mcreator.thedulling.potion;

import java.util.ArrayList;
import java.util.List;
import net.mcreator.thedulling.client.ScreenShakeManager;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.ForgeRegistries;

public class NyctophobiaMobEffect extends MobEffect {
   private static final int HEARTBEAT_INTERVAL_TICKS = 100;

   public NyctophobiaMobEffect() {
      super(MobEffectCategory.HARMFUL, -16777216);
   }

   public List<ItemStack> getCurativeItems() {
      return new ArrayList<>();
   }

   public boolean isDurationEffectTick(int duration, int amplifier) {
      return true;
   }

   public void applyEffectTick(LivingEntity entity, int amplifier) {
      if (FMLEnvironment.dist == Dist.CLIENT) {
         NyctophobiaMobEffect.ClientHooks.tickClientEffects(entity, amplifier);
      }

      if (!entity.level().isClientSide) {
         long now = ((ServerLevel)entity.level()).getGameTime();
         if (now % 100L == 0L) {
            SoundEvent snd = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "heartbeat"));
            if (snd != null) {
               entity.level().playSound(null, entity.blockPosition(), snd, SoundSource.NEUTRAL, 0.4F, 1.0F);
            }
         }
      }
   }

   @OnlyIn(Dist.CLIENT)
   private static final class ClientHooks {
      private static long nextHeartbeatTick = 0L;

      @OnlyIn(Dist.CLIENT)
      static void tickClientEffects(LivingEntity entity, int amplifier) {
         if (entity != null && entity.level() != null && entity.level().isClientSide) {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && entity.getId() == mc.player.getId()) {
               float baseIntensity = 0.45F + 0.15F * (float)Math.max(0, amplifier);
               int burstTicks = 6;
               ScreenShakeManager.startShake(burstTicks, baseIntensity);
               long now = mc.level.getGameTime();
               if (now >= nextHeartbeatTick) {
                  SoundEvent snd = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(ResourceLocation.fromNamespaceAndPath("thedulling", "heartbeat"));
                  if (snd != null) {
                     mc.level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(), snd, SoundSource.NEUTRAL, 1.0F, 1.0F, false);
                  }

                  nextHeartbeatTick = now + 100L;
               }
            }
         }
      }
   }
}
