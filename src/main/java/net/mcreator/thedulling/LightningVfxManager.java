package net.mcreator.thedulling;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;

public class LightningVfxManager {
   public static void start(ServerLevel level, Vec3 start, Vec3 end) {
      start(level, start, end, LightningVfxManager.Settings.defaults());
   }

   public static void start(ServerLevel level, Vec3 start, Vec3 end, LightningVfxManager.Settings settings) {
      if (level != null && start != null && end != null) {
         if (DullingNetwork.CHANNEL != null) {
            if (settings == null) {
               settings = LightningVfxManager.Settings.defaults();
            }

            if (settings.seed == 0L) {
               settings.seed = RandomSource.create().nextLong();
            }

            Vec3 middle = start.add(end).scale(0.5);
            double renderDistanceSqr = settings.renderDistance * settings.renderDistance;
            SpawnLightningVfxS2CPacket packet = new SpawnLightningVfxS2CPacket(
               start,
               end,
               settings.durationTicks,
               settings.segments,
               settings.jaggedness,
               settings.thickness,
               settings.layers,
               settings.flickerEveryTicks,
               settings.seed,
               settings.r,
               settings.g,
               settings.b,
               settings.alpha,
               settings.fadeOut
            );

            for (ServerPlayer player : level.players()) {
               if (player.distanceToSqr(middle.x, middle.y, middle.z) <= renderDistanceSqr) {
                  DullingNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
               }
            }
         }
      }
   }

   public static class Settings {
      private int durationTicks = 8;
      private int segments = 8;
      private double jaggedness = 0.35;
      private double thickness = 0.06;
      private int layers = 2;
      private int flickerEveryTicks = 2;
      private long seed = 0L;
      private int r = 255;
      private int g = 255;
      private int b = 255;
      private int alpha = 255;
      private boolean fadeOut = true;
      private double renderDistance = 96.0;

      public static LightningVfxManager.Settings defaults() {
         return new LightningVfxManager.Settings();
      }

      public LightningVfxManager.Settings durationTicks(int durationTicks) {
         this.durationTicks = Math.max(1, durationTicks);
         return this;
      }

      public LightningVfxManager.Settings segments(int segments) {
         this.segments = Math.max(1, segments);
         return this;
      }

      public LightningVfxManager.Settings jaggedness(double jaggedness) {
         this.jaggedness = Math.max(0.0, jaggedness);
         return this;
      }

      public LightningVfxManager.Settings thickness(double thickness) {
         this.thickness = Math.max(0.001, thickness);
         return this;
      }

      public LightningVfxManager.Settings layers(int layers) {
         this.layers = Math.max(1, layers);
         return this;
      }

      public LightningVfxManager.Settings flickerEveryTicks(int flickerEveryTicks) {
         this.flickerEveryTicks = Math.max(1, flickerEveryTicks);
         return this;
      }

      public LightningVfxManager.Settings seed(long seed) {
         this.seed = seed;
         return this;
      }

      public LightningVfxManager.Settings color(int r, int g, int b) {
         this.r = clampColor(r);
         this.g = clampColor(g);
         this.b = clampColor(b);
         return this;
      }

      public LightningVfxManager.Settings alpha(int alpha) {
         this.alpha = clampColor(alpha);
         return this;
      }

      public LightningVfxManager.Settings fadeOut(boolean fadeOut) {
         this.fadeOut = fadeOut;
         return this;
      }

      public LightningVfxManager.Settings renderDistance(double renderDistance) {
         this.renderDistance = Math.max(8.0, renderDistance);
         return this;
      }

      private static int clampColor(int value) {
         return Math.max(0, Math.min(255, value));
      }
   }
}
