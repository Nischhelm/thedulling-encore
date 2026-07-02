package net.mcreator.thedulling.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap.Types;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class BloodRainSoundHandler {
   public static int MIN_SOUND_DELAY = 18;
   public static int MAX_SOUND_DELAY = 36;
   public static float EXPOSED_VOLUME = 0.45F;
   public static float COVERED_VOLUME = 0.22F;
   public static float PITCH = 0.85F;
   private static final RandomSource RANDOM = RandomSource.create();
   private static int soundDelay = 0;

   private BloodRainSoundHandler() {
   }

   public static void clientTick() {
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      if (level != null && minecraft.player != null) {
         if (level.dimension() == Level.OVERWORLD && BloodRainClientState.shouldRenderIn(level)) {
            float strength = BloodRainClientState.getVisualStrength();
            if (!(strength <= 0.05F)) {
               if (soundDelay > 0) {
                  soundDelay--;
               } else {
                  soundDelay = Mth.nextInt(RANDOM, MIN_SOUND_DELAY, MAX_SOUND_DELAY);
                  BlockPos playerPos = minecraft.player.blockPosition();
                  boolean exposed = level.canSeeSky(playerPos);
                  int surfaceY = level.getHeight(Types.MOTION_BLOCKING, playerPos.getX(), playerPos.getZ());
                  boolean rainIsAboveRoof = !exposed && surfaceY > playerPos.getY();
                  if (exposed) {
                     level.playLocalSound(
                        minecraft.player.getX(),
                        minecraft.player.getY(),
                        minecraft.player.getZ(),
                        SoundEvents.WEATHER_RAIN,
                        SoundSource.WEATHER,
                        EXPOSED_VOLUME * strength,
                        PITCH,
                        false
                     );
                  } else if (rainIsAboveRoof) {
                     level.playLocalSound(
                        minecraft.player.getX(),
                        minecraft.player.getY(),
                        minecraft.player.getZ(),
                        SoundEvents.WEATHER_RAIN_ABOVE,
                        SoundSource.WEATHER,
                        COVERED_VOLUME * strength,
                        PITCH,
                        false
                     );
                  }
               }
            }
         } else {
            soundDelay = 0;
         }
      } else {
         soundDelay = 0;
      }
   }
}
