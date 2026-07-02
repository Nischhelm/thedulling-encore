package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.FirstbornSpawnWindS2CPacket;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public final class FirstbornSpawnWindClient {
   private static final double TWO_PI = Math.PI * 2;
   private static final int MAX_RIBBONS = 35;
   private static final int RIBBON_SEGMENTS = 18;
   private static final int RED = 186;
   private static final int GREEN = 190;
   private static final int BLUE = 198;
   private static final RandomSource RANDOM = RandomSource.create();
   private static final List<FirstbornSpawnWindClient.SpawnWindRibbon> RIBBONS = new ArrayList<>();
   private static boolean active = false;
   private static int targetEntityId = -1;
   private static int durationTicks = 0;
   private static int elapsedTicks = 0;
   private static double spawnAccumulator = 0.0;
   private static final RenderType SPAWN_WIND_RENDER_TYPE = RenderType.create(
      "thedulling_firstborn_spawn_wind",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      32768,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$positionColorShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$translucentTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorDepthWrite())
         .createCompositeState(false)
   );

   private FirstbornSpawnWindClient() {
   }

   public static void handlePacket(FirstbornSpawnWindS2CPacket msg) {
      if (!msg.active) {
         active = false;
         targetEntityId = -1;
         durationTicks = 0;
         elapsedTicks = 0;
         spawnAccumulator = 0.0;
         RIBBONS.clear();
      } else {
         active = true;
         targetEntityId = msg.targetEntityId;
         durationTicks = Math.max(1, msg.durationTicks);
         elapsedTicks = Mth.clamp(msg.elapsedTicks, 0, durationTicks);
         spawnAccumulator = 0.0;
         RIBBONS.clear();
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level == null) {
            clear();
         } else if (!level.dimension().equals(Level.OVERWORLD)) {
            clear();
         } else {
            double progress = getProgress();
            double speedCurve = Math.pow(progress, 1.85);
            Iterator<FirstbornSpawnWindClient.SpawnWindRibbon> iterator = RIBBONS.iterator();

            while (iterator.hasNext()) {
               FirstbornSpawnWindClient.SpawnWindRibbon ribbon = iterator.next();
               ribbon.age += 0.16 + speedCurve * 1.05;
               if (ribbon.age >= (double)ribbon.lifetime) {
                  iterator.remove();
               }
            }

            if (active) {
               elapsedTicks++;
               if (elapsedTicks >= durationTicks) {
                  active = false;
               } else {
                  Entity target = level.getEntity(targetEntityId);
                  if (target != null && !target.isRemoved()) {
                     progress = getProgress();
                     double quantityCurve = Math.pow(progress, 2.35);
                     spawnAccumulator += 0.01 + quantityCurve * 0.54;
                     int maxAllowed = (int)Mth.lerp((float)Math.pow(progress, 1.55), 3.0F, 35.0F);

                     while (spawnAccumulator >= 1.0 && RIBBONS.size() < maxAllowed) {
                        spawnAccumulator--;
                        RIBBONS.add(createRibbon(target, progress));
                     }
                  }
               }
            }
         }
      }
   }

   private static void clear() {
      active = false;
      targetEntityId = -1;
      durationTicks = 0;
      elapsedTicks = 0;
      spawnAccumulator = 0.0;
      RIBBONS.clear();
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null && !RIBBONS.isEmpty()) {
            if (level.dimension().equals(Level.OVERWORLD)) {
               float partialTick = event.getPartialTick();
               Vec3 cameraPos = event.getCamera().getPosition();
               PoseStack poseStack = event.getPoseStack();
               Matrix4f matrix = poseStack.last().pose();
               BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
               VertexConsumer consumer = bufferSource.getBuffer(SPAWN_WIND_RENDER_TYPE);
               float time = (float)level.getGameTime() + partialTick;
               double cutsceneProgress = getProgress();

               for (FirstbornSpawnWindClient.SpawnWindRibbon ribbon : RIBBONS) {
                  drawRibbon(level, consumer, matrix, cameraPos, ribbon, partialTick, time, cutsceneProgress);
               }

               bufferSource.endBatch(SPAWN_WIND_RENDER_TYPE);
            }
         }
      }
   }

   private static Vec3 currentTargetCenter(Entity entity) {
      return entity.position().add(0.0, (double)entity.getBbHeight() * 0.55, 0.0);
   }

   private static double getProgress() {
      return durationTicks <= 0 ? 0.0 : Mth.clamp((double)elapsedTicks / (double)durationTicks, 0.0, 1.0);
   }

   private static FirstbornSpawnWindClient.SpawnWindRibbon createRibbon(Entity target, double progress) {
      Vec3 origin = currentTargetCenter(target);
      double startAngle = RANDOM.nextDouble() * (Math.PI * 2);
      double startRadius = randomRange(5.2, 10.2) * (double)Mth.lerp((float)progress, 1.0F, 0.78F);
      double endRadius = randomRange(0.65, 1.85);
      double startY = randomRange(-1.0, 2.4);
      double endY = randomRange(7.7, 10.4);
      double turns = randomRange(0.55, 1.45);
      double width = randomRange(0.07, 0.16) * (double)Mth.lerp((float)progress, 0.75F, 1.3F);
      int alpha = randomInt((int)Mth.lerp((float)progress, 24.0F, 48.0F), (int)Mth.lerp((float)progress, 48.0F, 96.0F));
      int lifetime = randomInt((int)Mth.lerp((float)progress, 88.0F, 22.0F), (int)Mth.lerp((float)progress, 126.0F, 34.0F));
      return new FirstbornSpawnWindClient.SpawnWindRibbon(
         origin,
         startAngle,
         startRadius,
         endRadius,
         startY,
         endY,
         turns,
         width,
         alpha,
         lifetime,
         randomRange(0.025, 0.105),
         RANDOM.nextDouble() * (Math.PI * 2),
         randomRange(-0.45, 0.45)
      );
   }

   private static void drawRibbon(
      ClientLevel level,
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      FirstbornSpawnWindClient.SpawnWindRibbon ribbon,
      float partialTick,
      float time,
      double cutsceneProgress
   ) {
      double life = Mth.clamp((ribbon.age + (double)partialTick) / (double)ribbon.lifetime, 0.0, 1.0);
      double growPortion = Mth.lerp(Math.pow(cutsceneProgress, 1.4), 0.52, 0.25);
      double visibleStart;
      double visibleEnd;
      if (life < growPortion) {
         double grow = easeOutCubic(life / growPortion);
         visibleStart = 0.0;
         visibleEnd = grow;
      } else {
         double erase = easeInCubic((life - growPortion) / Math.max(0.001, 1.0 - growPortion));
         visibleStart = erase;
         visibleEnd = 1.0;
      }

      if (!(visibleEnd - visibleStart < 0.025)) {
         Vec3[] left = new Vec3[19];
         Vec3[] right = new Vec3[19];
         int[] alpha = new int[19];

         for (int i = 0; i <= 18; i++) {
            double localT = (double)i / 18.0;
            double pathT = Mth.lerp(localT, visibleStart, visibleEnd);
            Vec3 world = samplePath(ribbon, pathT, time, cutsceneProgress);
            Vec3 tangent = sampleTangent(ribbon, pathT, time, cutsceneProgress);
            Vec3 side = tangent.cross(new Vec3(0.0, 1.0, 0.0));
            if (side.lengthSqr() < 1.0E-5) {
               side = new Vec3(1.0, 0.0, 0.0);
            } else {
               side = side.normalize();
            }

            side = side.scale(Math.cos(ribbon.roll)).add(new Vec3(0.0, Math.sin(ribbon.roll), 0.0));
            if (side.lengthSqr() < 1.0E-5) {
               side = new Vec3(1.0, 0.0, 0.0);
            } else {
               side = side.normalize();
            }

            double roundedTip = Math.sin(localT * Math.PI);
            double pulse = 0.86 + 0.14 * Math.sin((ribbon.age + (double)partialTick) * 0.18 + ribbon.wobblePhase);
            double width = ribbon.width * roundedTip * pulse;
            Vec3 offset = side.scale(width * 0.5);
            left[i] = world.add(offset);
            right[i] = world.subtract(offset);
            double inwardBrightness = 0.55 + 0.45 * pathT;
            double progressBrightness = 0.68 + 0.42 * cutsceneProgress;
            alpha[i] = Mth.clamp((int)Math.round((double)ribbon.alpha * roundedTip * inwardBrightness * progressBrightness), 0, 255);
         }

         for (int i = 0; i < 18; i++) {
            if (alpha[i] > 0 || alpha[i + 1] > 0) {
               addVertex(level, consumer, matrix, cameraPos, left[i], alpha[i]);
               addVertex(level, consumer, matrix, cameraPos, left[i + 1], alpha[i + 1]);
               addVertex(level, consumer, matrix, cameraPos, right[i + 1], alpha[i + 1]);
               addVertex(level, consumer, matrix, cameraPos, right[i], alpha[i]);
            }
         }
      }
   }

   private static Vec3 samplePath(FirstbornSpawnWindClient.SpawnWindRibbon ribbon, double t, float time, double cutsceneProgress) {
      t = Mth.clamp(t, 0.0, 1.0);
      double inward = easeInCubic(t);
      double radius = Mth.lerp(inward, ribbon.startRadius, ribbon.endRadius);
      double spinSpeed = Mth.lerp(Math.pow(cutsceneProgress, 1.65), 0.0035, 0.052);
      double spin = (double)time * spinSpeed;
      double angle = ribbon.startAngle + spin + ribbon.turns * (Math.PI * 2) * easeOutCubic(t);
      double y = Mth.lerp(easeOutCubic(t), ribbon.startY, ribbon.endY);
      double wobble = Math.sin(t * Math.PI * 2.6 + (double)time * 0.075 + ribbon.wobblePhase) * ribbon.wobble;
      double verticalWobble = Math.sin(t * Math.PI * 3.4 + ribbon.wobblePhase) * ribbon.wobble * 0.5;
      double x = Math.cos(angle) * (radius + wobble);
      double z = Math.sin(angle) * (radius + wobble);
      return ribbon.origin.add(x, y + verticalWobble, z);
   }

   private static Vec3 sampleTangent(FirstbornSpawnWindClient.SpawnWindRibbon ribbon, double t, float time, double cutsceneProgress) {
      double delta = 0.018;
      Vec3 a = samplePath(ribbon, Math.max(0.0, t - delta), time, cutsceneProgress);
      Vec3 b = samplePath(ribbon, Math.min(1.0, t + delta), time, cutsceneProgress);
      Vec3 tangent = b.subtract(a);
      return tangent.lengthSqr() < 1.0E-5 ? new Vec3(0.0, 1.0, 0.0) : tangent.normalize();
   }

   private static void addVertex(ClientLevel level, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 worldPos, int alpha) {
      int rawBrightness = Mth.clamp(level.getRawBrightness(BlockPos.containing(worldPos), 0), 0, 15);
      float lightScale = 0.56F + 0.44F * ((float)rawBrightness / 15.0F);
      int red = Mth.clamp((int)(186.0F * lightScale), 0, 255);
      int green = Mth.clamp((int)(190.0F * lightScale), 0, 255);
      int blue = Mth.clamp((int)(198.0F * lightScale), 0, 255);
      Vec3 renderPos = worldPos.subtract(cameraPos);
      consumer.vertex(matrix, (float)renderPos.x, (float)renderPos.y, (float)renderPos.z).color(red, green, blue, alpha).endVertex();
   }

   private static int randomInt(int minInclusive, int maxInclusive) {
      return maxInclusive <= minInclusive ? minInclusive : minInclusive + RANDOM.nextInt(maxInclusive - minInclusive + 1);
   }

   private static double randomRange(double min, double max) {
      return min + RANDOM.nextDouble() * (max - min);
   }

   private static double easeOutCubic(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      double inv = 1.0 - t;
      return 1.0 - inv * inv * inv;
   }

   private static double easeInCubic(double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      return t * t * t;
   }

   private static final class SpawnWindRibbon {
      final Vec3 origin;
      final double startAngle;
      final double startRadius;
      final double endRadius;
      final double startY;
      final double endY;
      final double turns;
      final double width;
      final int alpha;
      final int lifetime;
      final double wobble;
      final double wobblePhase;
      final double roll;
      double age = 0.0;

      SpawnWindRibbon(
         Vec3 origin,
         double startAngle,
         double startRadius,
         double endRadius,
         double startY,
         double endY,
         double turns,
         double width,
         int alpha,
         int lifetime,
         double wobble,
         double wobblePhase,
         double roll
      ) {
         this.origin = origin;
         this.startAngle = startAngle;
         this.startRadius = startRadius;
         this.endRadius = endRadius;
         this.startY = startY;
         this.endY = endY;
         this.turns = turns;
         this.width = width;
         this.alpha = alpha;
         this.lifetime = lifetime;
         this.wobble = wobble;
         this.wobblePhase = wobblePhase;
         this.roll = roll;
      }
   }
}
