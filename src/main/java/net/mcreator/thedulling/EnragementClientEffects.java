package net.mcreator.thedulling;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public class EnragementClientEffects {
   private static final Random RANDOM = new Random();
   private static final List<Entity> CACHED_ENRAGED = new ArrayList<>();
   private static int scanCooldown = 0;
   private static double particleBudget = 0.0;

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         if (minecraft.level != null && !minecraft.isPaused()) {
            ClientLevel level = minecraft.level;
            EnragementClient.cleanup();
            if (--scanCooldown <= 0) {
               scanCooldown = 5;
               rebuildCache(level);
            }

            int count = CACHED_ENRAGED.size();
            if (count > 0) {
               double particlesPerSecond = Mth.clamp((double)count * 0.15, 1.5, 8.0);
               particleBudget += particlesPerSecond / 20.0;

               while (particleBudget >= 1.0) {
                  particleBudget--;
                  spawnOneParticle(level);
               }
            }
         } else {
            CACHED_ENRAGED.clear();
            particleBudget = 0.0;
         }
      }
   }

   private static void rebuildCache(ClientLevel level) {
      CACHED_ENRAGED.clear();

      for (Entity entity : level.entitiesForRendering()) {
         if (entity != null && !entity.isRemoved() && EnragementClient.isEnraged(entity)) {
            CACHED_ENRAGED.add(entity);
         }
      }
   }

   private static void spawnOneParticle(ClientLevel level) {
      if (!CACHED_ENRAGED.isEmpty()) {
         Entity entity = CACHED_ENRAGED.get(RANDOM.nextInt(CACHED_ENRAGED.size()));
         if (entity != null && !entity.isRemoved()) {
            double radius = Math.max(0.25, (double)entity.getBbWidth() * 0.45);
            double x = entity.getX() + (RANDOM.nextDouble() - 0.5) * radius;
            double y = entity.getY() + (double)entity.getBbHeight() + 0.15 + RANDOM.nextDouble() * 0.45;
            double z = entity.getZ() + (RANDOM.nextDouble() - 0.5) * radius;
            double vx = (RANDOM.nextDouble() - 0.5) * 0.015;
            double vy = 0.015 + RANDOM.nextDouble() * 0.025;
            double vz = (RANDOM.nextDouble() - 0.5) * 0.015;
            level.addParticle((ParticleOptions)ThedullingModParticleTypes.ENRAGEMENT.get(), x, y, z, vx, vy, vz);
         }
      }
   }
}
