package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import net.mcreator.thedulling.client.KerAttackRenderTypes;
import net.mcreator.thedulling.network.KeresLeaderSpawnVfxS2CPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class KeresLeaderSpawnVfxRenderer {
   private static final List<KeresLeaderSpawnVfxRenderer.Effect> EFFECTS = new LinkedList<>();
   private static final int RADIAL = 22;
   private static final int Y_SEGMENTS = 28;

   private KeresLeaderSpawnVfxRenderer() {
   }

   public static void addEffect(KeresLeaderSpawnVfxS2CPacket packet) {
      EFFECTS.add(new KeresLeaderSpawnVfxRenderer.Effect(packet));
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         if (!EFFECTS.isEmpty()) {
            Iterator<KeresLeaderSpawnVfxRenderer.Effect> iterator = EFFECTS.iterator();

            while (iterator.hasNext()) {
               KeresLeaderSpawnVfxRenderer.Effect effect = iterator.next();
               effect.age++;
               if (effect.age > effect.duration) {
                  iterator.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && !EFFECTS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 camera = event.getCamera().getPosition();
            float partial = event.getPartialTick();
            float time = (float)level.getGameTime() + partial;
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer vc = bufferSource.getBuffer(KerAttackRenderTypes.kerEnergy());

            for (KeresLeaderSpawnVfxRenderer.Effect effect : EFFECTS) {
               float age = (float)effect.age + partial;
               float fade = envelope(age, effect.duration);
               if (!(fade <= 0.001F)) {
                  renderColumn(poseStack, vc, camera, effect, time, fade);
               }
            }

            bufferSource.endBatch(KerAttackRenderTypes.kerEnergy());
         }
      }
   }

   private static void renderColumn(PoseStack poseStack, VertexConsumer vc, Vec3 camera, KeresLeaderSpawnVfxRenderer.Effect effect, float time, float fade) {
      Vec3 center = effect.pos.subtract(camera);
      poseStack.pushPose();
      poseStack.translate(center.x, center.y, center.z);
      float scale = effect.scale;
      float height = 44.0F * scale;
      float yMin = -2.0F * scale;
      float yMax = yMin + height;
      renderColumnLayer(poseStack, vc, yMin, yMax, 4.4F * scale * fade, 1.0F, 0.44F, 0.06F, 0.23F * fade, time, effect.seed, 0.34F);
      renderColumnLayer(poseStack, vc, yMin, yMax, 3.2F * scale * fade, 1.0F, 0.62F, 0.13F, 0.36F * fade, time + 6.0F, effect.seed + 9L, 0.26F);
      renderColumnLayer(poseStack, vc, yMin, yMax, 2.05F * scale * fade, 1.0F, 0.85F, 0.4F, 0.55F * fade, time + 12.0F, effect.seed + 19L, 0.18F);
      renderColumnLayer(poseStack, vc, yMin, yMax, 0.95F * scale * fade, 1.0F, 1.0F, 0.88F, 0.9F * fade, time + 18.0F, effect.seed + 31L, 0.08F);
      poseStack.popPose();
   }

   private static void renderColumnLayer(
      PoseStack poseStack,
      VertexConsumer vc,
      float yMin,
      float yMax,
      float baseRadius,
      float r,
      float g,
      float b,
      float a,
      float time,
      long seed,
      float rippleStrength
   ) {
      if (!(baseRadius <= 0.01F)) {
         Matrix4f matrix = poseStack.last().pose();

         for (int ySeg = 0; ySeg < 28; ySeg++) {
            float v0 = (float)ySeg / 28.0F;
            float v1 = (float)(ySeg + 1) / 28.0F;
            float y0 = Mth.lerp(v0, yMin, yMax);
            float y1 = Mth.lerp(v1, yMin, yMax);

            for (int i = 0; i < 22; i++) {
               float u0 = (float)i / 22.0F;
               float u1 = (float)(i + 1) / 22.0F;
               float a0 = u0 * (float) (Math.PI * 2);
               float a1 = u1 * (float) (Math.PI * 2);
               float r00 = columnRadius(baseRadius, v0, a0, time, seed, rippleStrength);
               float r01 = columnRadius(baseRadius, v0, a1, time, seed, rippleStrength);
               float r10 = columnRadius(baseRadius, v1, a0, time, seed, rippleStrength);
               float r11 = columnRadius(baseRadius, v1, a1, time, seed, rippleStrength);
               vertex(matrix, vc, Mth.cos(a0) * r00, y0, Mth.sin(a0) * r00, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a1) * r01, y0, Mth.sin(a1) * r01, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a1) * r11, y1, Mth.sin(a1) * r11, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a0) * r10, y1, Mth.sin(a0) * r10, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a0) * r10, y1, Mth.sin(a0) * r10, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a1) * r11, y1, Mth.sin(a1) * r11, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a1) * r01, y0, Mth.sin(a1) * r01, r, g, b, a);
               vertex(matrix, vc, Mth.cos(a0) * r00, y0, Mth.sin(a0) * r00, r, g, b, a);
            }
         }
      }
   }

   private static float columnRadius(float base, float y01, float angle, float time, long seed, float rippleStrength) {
      float waist = 0.86F + 0.18F * Mth.sin(y01 * (float) Math.PI) + 0.1F * Mth.sin(y01 * (float) Math.PI * 5.0F + (float)(seed % 23L));
      float spinA = time * 0.42F + y01 * 18.0F + angle * 3.0F + (float)(seed % 37L);
      float spinB = time * -0.28F + y01 * 27.0F - angle * 5.0F + (float)(seed % 19L);
      float spinC = time * 0.17F - y01 * 43.0F + angle * 8.0F + (float)(seed % 11L);
      float ripple = 1.0F + rippleStrength * Mth.sin(spinA) + rippleStrength * 0.65F * Mth.sin(spinB) + rippleStrength * 0.35F * Mth.sin(spinC);
      return base * waist * ripple;
   }

   private static float envelope(float age, int duration) {
      float in = smooth(Mth.clamp(age / 5.0F, 0.0F, 1.0F));
      float out = 1.0F - smooth(Mth.clamp((age - ((float)duration - 5.0F)) / 5.0F, 0.0F, 1.0F));
      return in * out;
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void vertex(Matrix4f matrix, VertexConsumer vc, float x, float y, float z, float r, float g, float b, float a) {
      vc.vertex(matrix, x, y, z).color(r, g, b, a).endVertex();
   }

   private static final class Effect {
      private final Vec3 pos;
      private final int duration;
      private final float scale;
      private final long seed;
      private int age = 0;

      private Effect(KeresLeaderSpawnVfxS2CPacket packet) {
         this.pos = new Vec3(packet.x, packet.y, packet.z);
         this.duration = Math.max(1, packet.duration);
         this.scale = packet.scale;
         this.seed = packet.seed;
      }
   }
}
