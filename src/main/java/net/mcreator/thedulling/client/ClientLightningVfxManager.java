package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.SpawnLightningVfxS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class ClientLightningVfxManager {
   private static final List<ClientLightningVfxManager.Instance> INSTANCES = new ArrayList<>();

   public static void spawn(SpawnLightningVfxS2CPacket message) {
      ClientLevel level = Minecraft.getInstance().level;
      if (level != null && message != null) {
         INSTANCES.add(
            new ClientLightningVfxManager.Instance(
               message.start,
               message.end,
               level.getGameTime(),
               message.durationTicks,
               message.segments,
               message.jaggedness,
               message.thickness,
               message.layers,
               message.flickerEveryTicks,
               message.seed,
               message.r,
               message.g,
               message.b,
               message.alpha,
               message.fadeOut
            )
         );
      }
   }

   public static boolean hasActive() {
      return !INSTANCES.isEmpty();
   }

   public static void render(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, long gameTime) {
      if (consumer != null && matrix != null && cameraPos != null) {
         Iterator<ClientLightningVfxManager.Instance> iterator = INSTANCES.iterator();

         while (iterator.hasNext()) {
            ClientLightningVfxManager.Instance instance = iterator.next();
            int age = (int)(gameTime - instance.startGameTime);
            if (age >= instance.durationTicks) {
               iterator.remove();
            } else {
               double lifeProgress = (double)age / (double)Math.max(1, instance.durationTicks);
               int alpha = instance.alpha;
               if (instance.fadeOut) {
                  alpha = (int)((double)alpha * (1.0 - lifeProgress));
               }

               if (alpha > 0) {
                  long flickerGroup = (long)(age / Math.max(1, instance.flickerEveryTicks));
                  long seed = instance.seed + flickerGroup * 91815541L;
                  ProceduralLightningRenderer.drawLayeredBolt(
                     consumer,
                     matrix,
                     cameraPos,
                     instance.start,
                     instance.end,
                     instance.segments,
                     instance.jaggedness,
                     instance.thickness,
                     instance.layers,
                     seed,
                     instance.r,
                     instance.g,
                     instance.b,
                     alpha
                  );
               }
            }
         }
      }
   }

   private static class Instance {
      private final Vec3 start;
      private final Vec3 end;
      private final long startGameTime;
      private final int durationTicks;
      private final int segments;
      private final double jaggedness;
      private final double thickness;
      private final int layers;
      private final int flickerEveryTicks;
      private final long seed;
      private final int r;
      private final int g;
      private final int b;
      private final int alpha;
      private final boolean fadeOut;

      private Instance(
         Vec3 start,
         Vec3 end,
         long startGameTime,
         int durationTicks,
         int segments,
         double jaggedness,
         double thickness,
         int layers,
         int flickerEveryTicks,
         long seed,
         int r,
         int g,
         int b,
         int alpha,
         boolean fadeOut
      ) {
         this.start = start;
         this.end = end;
         this.startGameTime = startGameTime;
         this.durationTicks = Math.max(1, durationTicks);
         this.segments = Math.max(1, segments);
         this.jaggedness = Math.max(0.0, jaggedness);
         this.thickness = Math.max(0.001, thickness);
         this.layers = Math.max(1, layers);
         this.flickerEveryTicks = Math.max(1, flickerEveryTicks);
         this.seed = seed;
         this.r = clampColor(r);
         this.g = clampColor(g);
         this.b = clampColor(b);
         this.alpha = clampColor(alpha);
         this.fadeOut = fadeOut;
      }

      private static int clampColor(int value) {
         return Math.max(0, Math.min(255, value));
      }
   }
}
