package net.mcreator.thedulling.client;

import net.mcreator.thedulling.init.ThedullingModParticleTypes;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BloodRainSplashHandler {
   public static int SPLASH_ATTEMPTS_PER_TICK = 4;
   public static int SPLASH_RADIUS = 10;
   public static int MIN_PARTICLES_PER_SPLASH = 2;
   public static int MAX_PARTICLES_PER_SPLASH = 3;
   public static double HORIZONTAL_VELOCITY = 0.035;
   public static double UPWARD_VELOCITY_MIN = 0.025;
   public static double UPWARD_VELOCITY_MAX = 0.075;
   private static final RandomSource RANDOM = RandomSource.create();

   private BloodRainSplashHandler() {
   }

   public static void clientTick() {
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      if (level != null && minecraft.player != null) {
         if (BloodRainClientState.shouldRenderIn(level)) {
            if (level.dimension() == Level.OVERWORLD) {
               float strength = BloodRainClientState.getVisualStrength();
               if (!(strength <= 0.05F)) {
                  int attempts = Math.max(1, (int)((float)SPLASH_ATTEMPTS_PER_TICK * strength));
                  int playerX = minecraft.player.blockPosition().getX();
                  int playerZ = minecraft.player.blockPosition().getZ();

                  for (int i = 0; i < attempts; i++) {
                     int x = playerX + RANDOM.nextInt(SPLASH_RADIUS * 2 + 1) - SPLASH_RADIUS;
                     int z = playerZ + RANDOM.nextInt(SPLASH_RADIUS * 2 + 1) - SPLASH_RADIUS;
                     BlockPos chunkCheckPos = new BlockPos(x, level.getMinBuildHeight(), z);
                     if (level.hasChunkAt(chunkCheckPos)) {
                        int surfaceY = level.getHeight(Types.MOTION_BLOCKING, x, z);
                        BlockPos surfacePos = new BlockPos(x, surfaceY, z);
                        BlockPos blockBelow = surfacePos.below();
                        if (level.canSeeSky(surfacePos) && level.getBlockState(blockBelow).isFaceSturdy(level, blockBelow, Direction.UP)) {
                           double splashX = (double)x + RANDOM.nextDouble();
                           double splashY = (double)surfaceY + 0.05;
                           double splashZ = (double)z + RANDOM.nextDouble();
                           spawnBloodSplash(level, splashX, splashY, splashZ);
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private static void spawnBloodSplash(ClientLevel level, double x, double y, double z) {
      int count = MIN_PARTICLES_PER_SPLASH;
      if (MAX_PARTICLES_PER_SPLASH > MIN_PARTICLES_PER_SPLASH) {
         count += RANDOM.nextInt(MAX_PARTICLES_PER_SPLASH - MIN_PARTICLES_PER_SPLASH + 1);
      }

      for (int i = 0; i < count; i++) {
         double angle = RANDOM.nextDouble() * Math.PI * 2.0;
         double speed = HORIZONTAL_VELOCITY * (0.35 + RANDOM.nextDouble());
         double vx = Math.cos(angle) * speed;
         double vz = Math.sin(angle) * speed;
         double vy = UPWARD_VELOCITY_MIN + RANDOM.nextDouble() * (UPWARD_VELOCITY_MAX - UPWARD_VELOCITY_MIN);
         level.addParticle((ParticleOptions)ThedullingModParticleTypes.BLOOD.get(), x, y, z, vx, vy, vz);
      }
   }
}
