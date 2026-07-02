package net.mcreator.thedulling.event;

import net.mcreator.thedulling.MoonGravityManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.event.TickEvent.PlayerTickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE
)
public class MoonGravityEvents {
   private static final String WAS_ON_GROUND_TAG = "MoonGravityWasOnGround";

   @SubscribeEvent
   public static void onPlayerTick(PlayerTickEvent event) {
      if (event.phase == Phase.END) {
         Player player = event.player;
         CompoundTag data = player.getPersistentData();
         boolean onGround = player.onGround();
         boolean wasOnGround = data.getBoolean("MoonGravityWasOnGround");

         try {
            if (!MoonGravityManager.hasMoonGravity(player) || shouldIgnoreMoonGravity(player)) {
               data.putBoolean("MoonGravityWasOnGround", onGround);
               return;
            }

            Vec3 motion = player.getDeltaMovement();
            double x = motion.x;
            double y = motion.y;
            double z = motion.z;
            boolean justLeftGround = !onGround && wasOnGround && y > 0.0;
            if (justLeftGround) {
               y *= 1.22;
            }

            if (!onGround) {
               if (y > 0.0) {
                  y += 0.022;
               } else {
                  y += 0.045;
                  if (y < -0.24) {
                     y = -0.24;
                  }
               }

               player.setDeltaMovement(x, y, z);
               player.fallDistance *= 0.35F;
            }
         } finally {
            data.putBoolean("MoonGravityWasOnGround", onGround);
         }
      }
   }

   @SubscribeEvent
   public static void onLivingFall(LivingFallEvent event) {
      if (event.getEntity() instanceof Player player) {
         if (MoonGravityManager.hasMoonGravity(player)) {
            event.setDistance(event.getDistance() * 0.35F);
         }
      }
   }

   private static boolean shouldIgnoreMoonGravity(Player player) {
      return player.getAbilities().flying
         || player.isFallFlying()
         || player.isPassenger()
         || player.isInWaterOrBubble()
         || player.onClimbable()
         || player.isSpectator();
   }
}
