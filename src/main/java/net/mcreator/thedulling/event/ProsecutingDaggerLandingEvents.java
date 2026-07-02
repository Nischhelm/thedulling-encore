package net.mcreator.thedulling.event;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class ProsecutingDaggerLandingEvents {
   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         if (event.player.level() instanceof ServerLevel level) {
            Player player = event.player;
            CompoundTag data = player.getPersistentData();
            if (data.getBoolean("thedulling_prosecuting_dagger_leap_active")) {
               int timeout = data.getInt("thedulling_prosecuting_dagger_timeout");
               if (timeout <= 0) {
                  clearLeapTags(data);
               } else {
                  data.putInt("thedulling_prosecuting_dagger_timeout", timeout - 1);
                  int arm = data.getInt("thedulling_prosecuting_dagger_arm_ticks");
                  if (arm > 0) {
                     data.putInt("thedulling_prosecuting_dagger_arm_ticks", arm - 1);
                  } else if (player.onGround()) {
                     AABB box = player.getBoundingBox().inflate(5.0);

                     for (Mob mob : level.getEntitiesOfClass(Mob.class, box, m -> m.isAlive() && !m.isAlliedTo(player))) {
                        mob.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 100, 1, false, true));
                     }

                     level.sendParticles(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(), 24, 0.45, 0.08, 0.45, 0.02);
                     level.playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7F, 1.6F);
                     player.fallDistance = 0.0F;
                     clearLeapTags(data);
                  }
               }
            }
         }
      }
   }

   private static void clearLeapTags(CompoundTag data) {
      data.remove("thedulling_prosecuting_dagger_leap_active");
      data.remove("thedulling_prosecuting_dagger_arm_ticks");
      data.remove("thedulling_prosecuting_dagger_timeout");
   }
}
