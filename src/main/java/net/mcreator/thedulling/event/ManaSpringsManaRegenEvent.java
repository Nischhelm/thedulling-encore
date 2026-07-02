package net.mcreator.thedulling.event;

import net.mcreator.thedulling.init.ThedullingModMobEffects;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ManaSpringsManaRegenEvent {
   private static final ResourceKey<Biome> MANA_SPRINGS_BIOME = ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thedulling", "mana_springs"));

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         if (player != null && !player.level().isClientSide()) {
            boolean inManaSprings = player.level().getBiome(player.blockPosition()).is(MANA_SPRINGS_BIOME);
            if (inManaSprings) {
               boolean inWater = player.isInWater() || player.isUnderWater();
               if (inWater) {
                  MobEffectInstance current = player.getEffect((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get());
                  if (current == null || current.getDuration() <= 220 || current.getAmplifier() != 0) {
                     player.addEffect(new MobEffectInstance((MobEffect)ThedullingModMobEffects.MANA_REGENERATION.get(), 800, 0, false, true, true));
                  }
               }
            }
         }
      }
   }
}
