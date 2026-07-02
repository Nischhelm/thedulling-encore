package net.mcreator.thedulling;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingIn;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class HolyVassalGlyphRenderer {
   private static final ResourceLocation SMALL_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/glyphsmall.png");
   private static final ResourceLocation LARGE_TEXTURE = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/glyphlarge.png");
   private static final RenderType SMALL_RENDER_TYPE = RenderType.entityTranslucentEmissive(SMALL_TEXTURE);
   private static final RenderType LARGE_RENDER_TYPE = RenderType.entityTranslucentEmissive(LARGE_TEXTURE);
   private static final Map<Integer, HolyVassalGlyphRenderer.GlyphEffect> GLYPHS = new HashMap<>();
   private static Object LAST_CLIENT_LEVEL = null;
   private static final float GLYPH_PACKET_INTERVAL_TICKS = 4.0F;
   private static final float GLYPH_SPIN_PERIOD_TICKS = 40.0F;

   private HolyVassalGlyphRenderer() {
   }

   private static void clearGlyphs() {
      GLYPHS.clear();
      LAST_CLIENT_LEVEL = null;
   }

   private static void syncClientLevelIdentity() {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level == null) {
         clearGlyphs();
      } else {
         if (LAST_CLIENT_LEVEL != mc.level) {
            GLYPHS.clear();
            LAST_CLIENT_LEVEL = mc.level;
         }
      }
   }

   @SubscribeEvent
   public static void onClientLogout(LoggingOut event) {
      clearGlyphs();
   }

   @SubscribeEvent
   public static void onClientLogin(LoggingIn event) {
      clearGlyphs();
   }

   public static void handlePacket(HolyVassalGlyphS2CPacket msg) {
      Minecraft mc = Minecraft.getInstance();
      syncClientLevelIdentity();
      if (msg.remove) {
         GLYPHS.remove(msg.entityId);
      } else {
         long now = mc.level == null ? 0L : mc.level.getGameTime();
         HolyVassalGlyphRenderer.GlyphEffect old = GLYPHS.get(msg.entityId);
         if (old == null) {
            GLYPHS.put(msg.entityId, new HolyVassalGlyphRenderer.GlyphEffect(msg.x, msg.y, msg.z, msg.x, msg.y, msg.z, msg.age, msg.duration, now));
         } else {
            Vec3 currentRendered = old.getInterpolatedPosition(now, 0.0F);
            GLYPHS.put(
               msg.entityId,
               new HolyVassalGlyphRenderer.GlyphEffect(currentRendered.x, currentRendered.y, currentRendered.z, msg.x, msg.y, msg.z, msg.age, msg.duration, now)
            );
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         syncClientLevelIdentity();
         if (mc.level == null) {
            clearGlyphs();
         } else if (!GLYPHS.isEmpty()) {
            PoseStack poseStack = event.getPoseStack();
            Camera camera = event.getCamera();
            Vec3 camPos = camera.getPosition();
            float partialTick = event.getPartialTick();
            long gameTime = mc.level.getGameTime();
            BufferSource buffer = mc.renderBuffers().bufferSource();
            Iterator<Entry<Integer, HolyVassalGlyphRenderer.GlyphEffect>> iterator = GLYPHS.entrySet().iterator();

            while (iterator.hasNext()) {
               Entry<Integer, HolyVassalGlyphRenderer.GlyphEffect> entry = iterator.next();
               HolyVassalGlyphRenderer.GlyphEffect glyph = entry.getValue();
               float renderAge = glyph.getRenderAge(gameTime, partialTick);
               if (renderAge >= (float)glyph.duration) {
                  iterator.remove();
               } else {
                  renderGlyph(poseStack, buffer, camPos, glyph, gameTime, partialTick, renderAge);
               }
            }

            buffer.endBatch(SMALL_RENDER_TYPE);
            buffer.endBatch(LARGE_RENDER_TYPE);
         }
      }
   }

   private static void renderGlyph(
      PoseStack poseStack, MultiBufferSource buffer, Vec3 camPos, HolyVassalGlyphRenderer.GlyphEffect glyph, long gameTime, float partialTick, float renderAge
   ) {
      float alpha = computeAlpha(renderAge, glyph.duration);
      if (!(alpha <= 0.0F)) {
         float spin = (float)((Math.PI * 2) * (double)(renderAge / 40.0F));
         Vec3 pos = glyph.getInterpolatedPosition(gameTime, partialTick);
         double x = pos.x - camPos.x;
         double y = pos.y - camPos.y;
         double z = pos.z - camPos.z;
         poseStack.pushPose();
         poseStack.translate(x, y, z);
         drawHorizontalQuad(poseStack, buffer.getBuffer(SMALL_RENDER_TYPE), 2.0F, -0.25F, spin, alpha);
         drawHorizontalQuad(poseStack, buffer.getBuffer(LARGE_RENDER_TYPE), 3.0F, 0.0F, -spin, alpha);
         drawHorizontalQuad(poseStack, buffer.getBuffer(SMALL_RENDER_TYPE), 2.0F, 0.25F, spin, alpha);
         poseStack.popPose();
      }
   }

   private static float computeAlpha(float age, int duration) {
      if (duration <= 0) {
         return 0.0F;
      } else {
         float fadeIn = Math.min(1.0F, age / 5.0F);
         float fadeOut = Math.min(1.0F, ((float)duration - age) / 5.0F);
         return Math.max(0.0F, Math.min(fadeIn, fadeOut));
      }
   }

   private static void drawHorizontalQuad(PoseStack poseStack, VertexConsumer consumer, float size, float y, float rotation, float alpha) {
      Matrix4f matrix = poseStack.last().pose();
      float half = size * 0.5F;
      HolyVassalGlyphRenderer.Corner c0 = rotate(-half, -half, rotation);
      HolyVassalGlyphRenderer.Corner c1 = rotate(half, -half, rotation);
      HolyVassalGlyphRenderer.Corner c2 = rotate(half, half, rotation);
      HolyVassalGlyphRenderer.Corner c3 = rotate(-half, half, rotation);
      vertex(consumer, matrix, c0.x, y, c0.z, 0.0F, 0.0F, alpha);
      vertex(consumer, matrix, c1.x, y, c1.z, 1.0F, 0.0F, alpha);
      vertex(consumer, matrix, c2.x, y, c2.z, 1.0F, 1.0F, alpha);
      vertex(consumer, matrix, c3.x, y, c3.z, 0.0F, 1.0F, alpha);
      vertex(consumer, matrix, c3.x, y, c3.z, 0.0F, 1.0F, alpha);
      vertex(consumer, matrix, c2.x, y, c2.z, 1.0F, 1.0F, alpha);
      vertex(consumer, matrix, c1.x, y, c1.z, 1.0F, 0.0F, alpha);
      vertex(consumer, matrix, c0.x, y, c0.z, 0.0F, 0.0F, alpha);
   }

   private static void vertex(VertexConsumer consumer, Matrix4f matrix, float x, float y, float z, float u, float v, float alpha) {
      consumer.vertex(matrix, x, y, z)
         .color(255, 255, 255, Math.max(0, Math.min(255, (int)(alpha * 255.0F))))
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(15728880)
         .normal(0.0F, 1.0F, 0.0F)
         .endVertex();
   }

   private static HolyVassalGlyphRenderer.Corner rotate(float x, float z, float radians) {
      float cos = (float)Math.cos((double)radians);
      float sin = (float)Math.sin((double)radians);
      return new HolyVassalGlyphRenderer.Corner(x * cos - z * sin, x * sin + z * cos);
   }

   private static float clamp01(float value) {
      return Math.max(0.0F, Math.min(1.0F, value));
   }

   private static final class Corner {
      private final float x;
      private final float z;

      private Corner(float x, float z) {
         this.x = x;
         this.z = z;
      }
   }

   private static final class GlyphEffect {
      private final double prevX;
      private final double prevY;
      private final double prevZ;
      private final double targetX;
      private final double targetY;
      private final double targetZ;
      private final int ageAtPacket;
      private final int duration;
      private final long receivedGameTime;

      private GlyphEffect(
         double prevX, double prevY, double prevZ, double targetX, double targetY, double targetZ, int ageAtPacket, int duration, long receivedGameTime
      ) {
         this.prevX = prevX;
         this.prevY = prevY;
         this.prevZ = prevZ;
         this.targetX = targetX;
         this.targetY = targetY;
         this.targetZ = targetZ;
         this.ageAtPacket = ageAtPacket;
         this.duration = duration;
         this.receivedGameTime = receivedGameTime;
      }

      private float ticksSincePacket(long gameTime, float partialTick) {
         return Math.max(0.0F, (float)(gameTime - this.receivedGameTime) + partialTick);
      }

      private float getRenderAge(long gameTime, float partialTick) {
         return (float)this.ageAtPacket + this.ticksSincePacket(gameTime, partialTick);
      }

      private Vec3 getInterpolatedPosition(long gameTime, float partialTick) {
         float t = HolyVassalGlyphRenderer.clamp01(this.ticksSincePacket(gameTime, partialTick) / 4.0F);
         double x = this.prevX + (this.targetX - this.prevX) * (double)t;
         double y = this.prevY + (this.targetY - this.prevY) * (double)t;
         double z = this.prevZ + (this.targetZ - this.prevZ) * (double)t;
         return new Vec3(x, y, z);
      }
   }
}
