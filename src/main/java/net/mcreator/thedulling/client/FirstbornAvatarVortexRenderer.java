package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.mcreator.thedulling.entity.FirstbornAvatarEntity;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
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
public final class FirstbornAvatarVortexRenderer {
   private static final double TWO_PI = Math.PI * 2;
   private static final double MAX_RENDER_DISTANCE = 192.0;
   private static final double MAX_RENDER_DISTANCE_SQ = 36864.0;
   private static final int SPHERE_LAT_STEPS = 24;
   private static final int SPHERE_LON_STEPS = 48;
   private static final int MAX_WIND_RIBBONS_PER_ENTITY = 76;
   private static final int MIN_WIND_LIFETIME = 14;
   private static final int MAX_WIND_LIFETIME = 24;
   private static final int WIND_SEGMENTS = 18;
   private static final int BLOOD_STREAKS = 52;
   private static final int BLOOD_CURVE_SEGMENTS = 9;
   private static final int BLOOD_TUBE_SIDES = 8;
   private static final Vec3 GLOBAL_SPIN_AXIS = new Vec3(0.0, 1.0, 0.0);
   private static final Vec3 FAKE_LIGHT_DIRECTION = new Vec3(-0.35, 0.75, -0.25).normalize();
   private static final RandomSource RANDOM = RandomSource.create();
   private static final Map<Integer, List<FirstbornAvatarVortexRenderer.VortexWindRibbon>> WIND_RIBBONS = new HashMap<>();
   private static final Map<Integer, Integer> WIND_SPAWN_DELAYS = new HashMap<>();
   private static ClientLevel lastLevel = null;
   private static final RenderType VORTEX_RENDER_TYPE = RenderType.create(
      "thedulling_firstborn_avatar_vortex",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      262144,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$positionColorShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$translucentTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setDepthTestState(RenderStateShardAccessor.thedulling$lequalDepthTest())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorWrite())
         .createCompositeState(false)
   );

   private FirstbornAvatarVortexRenderer() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         LocalPlayer player = minecraft.player;
         if (level != null && player != null) {
            if (level != lastLevel) {
               clearRuntime();
               lastLevel = level;
            }

            Set<Integer> seenFirstborns = new HashSet<>();

            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof FirstbornAvatarEntity) {
                  FirstbornAvatarEntity firstborn = (FirstbornAvatarEntity)entity;
                  if (!entity.isRemoved()) {
                     int id = firstborn.getId();
                     seenFirstborns.add(id);
                     List<FirstbornAvatarVortexRenderer.VortexWindRibbon> ribbons = WIND_RIBBONS.computeIfAbsent(id, key -> new ArrayList<>());
                     Iterator<FirstbornAvatarVortexRenderer.VortexWindRibbon> iterator = ribbons.iterator();

                     while (iterator.hasNext()) {
                        FirstbornAvatarVortexRenderer.VortexWindRibbon ribbon = iterator.next();
                        ribbon.age++;
                        if (ribbon.age >= ribbon.lifetime) {
                           iterator.remove();
                        }
                     }

                     if (!(firstborn.distanceToSqr(player) > 36864.0)) {
                        int delay = WIND_SPAWN_DELAYS.getOrDefault(id, 0);
                        if (delay > 0) {
                           WIND_SPAWN_DELAYS.put(id, delay - 1);
                        } else {
                           WIND_SPAWN_DELAYS.put(id, 1 + RANDOM.nextInt(2));
                           if (ribbons.size() < 76) {
                              ribbons.add(createWindRibbon(firstborn.getVortexRadius()));
                           }
                        }
                     }
                  }
               }
            }

            WIND_RIBBONS.keySet().removeIf(idx -> !seenFirstborns.contains(idx));
            WIND_SPAWN_DELAYS.keySet().removeIf(idx -> !seenFirstborns.contains(idx));
         } else {
            clearRuntime();
         }
      }
   }

   private static void clearRuntime() {
      WIND_RIBBONS.clear();
      WIND_SPAWN_DELAYS.clear();
      lastLevel = null;
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null) {
            Vec3 cameraPos = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            Matrix4f matrix = poseStack.last().pose();
            BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(VORTEX_RENDER_TYPE);
            float partialTick = event.getPartialTick();
            float time = (float)level.getGameTime() + partialTick;
            boolean renderedAny = false;

            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof FirstbornAvatarEntity) {
                  FirstbornAvatarEntity firstborn = (FirstbornAvatarEntity)entity;
                  if (!entity.isRemoved()) {
                     Vec3 center = interpolatedCenter(firstborn, partialTick);
                     if (!(center.distanceToSqr(cameraPos) > 36864.0)) {
                        float radius = firstborn.getVortexVisualRadius(partialTick);
                        if (!(radius <= 0.05F)) {
                           renderedAny = true;
                           drawCompressedStormSphere(consumer, matrix, cameraPos, center, radius, time, firstborn.getId());
                           drawWindRibbons(consumer, matrix, cameraPos, center, radius, time, firstborn.getId(), partialTick);
                           drawBloodStreaks(consumer, matrix, cameraPos, center, radius, time, firstborn.getId());
                        }
                     }
                  }
               }
            }

            if (renderedAny) {
               bufferSource.endBatch(VORTEX_RENDER_TYPE);
            }
         }
      }
   }

   private static Vec3 interpolatedCenter(FirstbornAvatarEntity entity, float partialTick) {
      double x = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
      double y = Mth.lerp((double)partialTick, entity.yOld, entity.getY()) + (double)entity.getBbHeight() * 0.5;
      double z = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
      return new Vec3(x, y, z);
   }

   private static void drawCompressedStormSphere(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, float radius, float time, int entityId) {
      float seed = (float)entityId * 0.37F;
      drawRippleSphere(consumer, matrix, cameraPos, center, radius * 0.84F, 2, 2, 3, 205, time * 1.55F, 0.03F, 1.65F, seed);
      drawRippleSphere(consumer, matrix, cameraPos, center, radius * 0.93F, 22, 3, 6, 72, time * 1.85F, 0.072F, 2.8F, seed + 43.0F);

      for (int i = 0; i < 6; i++) {
         float layer = (float)i / 5.0F;
         float layerRadius = radius * (0.94F + layer * 0.13F);
         float layerTime = time * (2.0F + (float)i * 0.25F) + (float)i * 19.0F + seed;
         int gray = 5 + i * 4;
         int alpha = 104 - i * 10;
         drawRippleSphere(
            consumer,
            matrix,
            cameraPos,
            center,
            layerRadius,
            gray,
            gray,
            gray + 2,
            alpha,
            layerTime,
            0.095F + layer * 0.08F,
            2.65F + layer * 1.25F,
            seed + (float)i * 8.3F
         );
      }

      for (int i = 0; i < 4; i++) {
         float pulse = 1.0F + 0.03F * Mth.sin(time * (0.52F + (float)i * 0.13F) + seed + (float)i * 7.0F);
         float layerRadius = radius * (1.08F + (float)i * 0.045F) * pulse;
         float layerTime = time * (3.15F + (float)i * 0.45F) + seed;
         drawRippleSphere(
            consumer,
            matrix,
            cameraPos,
            center,
            layerRadius,
            28,
            28,
            32,
            46 - i * 7,
            layerTime,
            0.19F + (float)i * 0.055F,
            4.8F + (float)i * 0.72F,
            seed + 70.0F + (float)i * 11.0F
         );
      }
   }

   private static void drawRippleSphere(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 center,
      float baseRadius,
      int red,
      int green,
      int blue,
      int alpha,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      for (int lat = 0; lat < 24; lat++) {
         float v0 = (float)lat / 24.0F;
         float v1 = (float)(lat + 1) / 24.0F;

         for (int lon = 0; lon < 48; lon++) {
            float u0 = (float)lon / 48.0F;
            float u1 = (float)(lon + 1) / 48.0F;
            addRippleVertex(consumer, matrix, cameraPos, center, baseRadius, u0, v0, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
            addRippleVertex(consumer, matrix, cameraPos, center, baseRadius, u0, v1, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
            addRippleVertex(consumer, matrix, cameraPos, center, baseRadius, u1, v1, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
            addRippleVertex(consumer, matrix, cameraPos, center, baseRadius, u1, v0, red, green, blue, alpha, time, rippleStrength, rippleSpeed, seed);
         }
      }
   }

   private static void addRippleVertex(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 center,
      float baseRadius,
      float u,
      float v,
      int red,
      int green,
      int blue,
      int alpha,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      float phi = (v - 0.5F) * (float) Math.PI;
      float theta = u * (float) (Math.PI * 2);
      float normalX = Mth.cos(theta) * Mth.cos(phi);
      float normalY = Mth.sin(phi);
      float normalZ = Mth.sin(theta) * Mth.cos(phi);
      float rippleA = Mth.sin(theta * 8.0F + phi * 6.0F - time * rippleSpeed + seed);
      float rippleB = Mth.sin(theta * 15.0F - phi * 10.0F + time * rippleSpeed * 1.75F + seed * 0.41F);
      float rippleC = Mth.sin((normalX - normalY + normalZ) * 17.0F - time * rippleSpeed * 2.6F + seed);
      float rippleUnit = rippleA * 0.46F + rippleB * 0.34F + rippleC * 0.2F;
      float ripple = rippleUnit * rippleStrength;
      float radius = baseRadius * (1.0F + ripple);
      float crest = Mth.clamp(rippleUnit, 0.0F, 1.0F);
      float trough = Mth.clamp(-rippleUnit, 0.0F, 1.0F);
      float bloodVein = Mth.sin(theta * 5.0F + phi * 3.5F + time * 0.85F + seed * 1.7F);
      bloodVein = (float)Math.pow((double)Math.max(0.0F, bloodVein), 3.0);
      float directionalShade = 0.72F + 0.28F * Math.max(0.0F, (float)new Vec3((double)normalX, (double)normalY, (double)normalZ).dot(FAKE_LIGHT_DIRECTION));
      float swirlShade = 0.86F + 0.14F * Mth.sin(theta * 2.0F - phi * 5.0F + time * 1.3F + seed);
      float shade = directionalShade * swirlShade;
      int finalRed = Mth.clamp((int)(((float)red + crest * 24.0F + trough * 16.0F + bloodVein * 28.0F) * shade), 0, 255);
      int finalGreen = Mth.clamp((int)(((float)green + crest * 22.0F - trough * 5.0F + bloodVein * 1.0F) * shade), 0, 255);
      int finalBlue = Mth.clamp((int)(((float)blue + crest * 26.0F - trough * 4.0F + bloodVein * 3.0F) * shade), 0, 255);
      int finalAlpha = Mth.clamp((int)((float)alpha + crest * 8.0F + trough * 13.0F + bloodVein * 10.0F), 0, 255);
      Vec3 pos = center.add((double)(normalX * radius), (double)(normalY * radius), (double)(normalZ * radius)).subtract(cameraPos);
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(finalRed, finalGreen, finalBlue, finalAlpha).endVertex();
   }

   private static FirstbornAvatarVortexRenderer.VortexWindRibbon createWindRibbon(float entityRadius) {
      Vec3 startNormal = randomUnitVector();
      if (Math.abs(startNormal.y) > 0.92) {
         startNormal = new Vec3(startNormal.x + randomRange(-0.35, 0.35), startNormal.y * 0.55, startNormal.z + randomRange(-0.35, 0.35)).normalize();
      }

      int lifetime = randomInt(14, 24);
      double startRadius = (double)entityRadius * randomRange(1.28, 1.62);
      double endRadius = (double)entityRadius * randomRange(0.9, 1.01);
      double arcRadians = randomRange(0.82, 1.65);
      double width = (double)entityRadius * randomRange(0.012, 0.03);
      int alpha = randomInt(34, 72);
      return new FirstbornAvatarVortexRenderer.VortexWindRibbon(
         startNormal, startRadius, endRadius, arcRadians, width, alpha, lifetime, RANDOM.nextDouble() * (Math.PI * 2), randomRange(-0.1, 0.1)
      );
   }

   private static void drawOneWindRibbon(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 center,
      float radius,
      float time,
      FirstbornAvatarVortexRenderer.VortexWindRibbon ribbon,
      float partialTick
   ) {
      double life = Mth.clamp((double)((float)ribbon.age + partialTick) / (double)ribbon.lifetime, 0.0, 1.0);
      double growPortion = 0.34;
      double visibleStart;
      double visibleEnd;
      if (life < growPortion) {
         double grow = easeOutCubic(life / growPortion);
         visibleStart = 0.0;
         visibleEnd = grow;
      } else {
         double erase = easeInCubic((life - growPortion) / (1.0 - growPortion));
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
            Vec3 world = sampleWindRibbonPath(center, ribbon, pathT, time);
            Vec3 before = sampleWindRibbonPath(center, ribbon, Math.max(0.0, pathT - 0.02), time);
            Vec3 after = sampleWindRibbonPath(center, ribbon, Math.min(1.0, pathT + 0.02), time);
            Vec3 tangent = after.subtract(before);
            if (tangent.lengthSqr() < 1.0E-7) {
               tangent = center.subtract(world);
            }

            tangent = tangent.normalize();
            Vec3 radial = world.subtract(center);
            if (radial.lengthSqr() < 1.0E-7) {
               radial = ribbon.startNormal;
            }

            radial = radial.normalize();
            Vec3 side = tangent.cross(radial);
            if (side.lengthSqr() < 1.0E-7) {
               side = tangent.cross(GLOBAL_SPIN_AXIS);
            }

            if (side.lengthSqr() < 1.0E-7) {
               side = new Vec3(1.0, 0.0, 0.0);
            }

            side = side.normalize();
            double tip = Math.sin(localT * Math.PI);
            double innerFade = 1.0 - pathT * 0.32;
            double widthPulse = 0.8 + 0.2 * Math.sin((double)((float)ribbon.age + partialTick) * 0.7 + ribbon.phase);
            double width = ribbon.width * tip * widthPulse * innerFade;
            Vec3 offset = side.scale(width * 0.5);
            left[i] = world.add(offset).subtract(cameraPos);
            right[i] = world.subtract(offset).subtract(cameraPos);
            double suctionBrighten = 0.55 + 0.45 * pathT;
            double fade = tip * suctionBrighten;
            alpha[i] = Mth.clamp((int)Math.round((double)ribbon.alpha * fade), 0, 255);
         }

         for (int i = 0; i < 18; i++) {
            if (alpha[i] > 0 || alpha[i + 1] > 0) {
               addColorVertex(consumer, matrix, left[i], 96, 96, 102, alpha[i]);
               addColorVertex(consumer, matrix, left[i + 1], 150, 150, 158, alpha[i + 1]);
               addColorVertex(consumer, matrix, right[i + 1], 150, 150, 158, alpha[i + 1]);
               addColorVertex(consumer, matrix, right[i], 96, 96, 102, alpha[i]);
            }
         }
      }
   }

   private static Vec3 sampleWindRibbonPath(Vec3 center, FirstbornAvatarVortexRenderer.VortexWindRibbon ribbon, double t, float time) {
      t = Mth.clamp(t, 0.0, 1.0);
      double globalSpin = (double)time * 0.055 + ribbon.phase * 0.18;
      Vec3 start = rotateAroundAxis(ribbon.startNormal, GLOBAL_SPIN_AXIS, globalSpin);
      double inward = easeInCubic(t);
      double currentRadius = Mth.lerp(inward, ribbon.startRadius, ribbon.endRadius);
      double bend = ribbon.arcRadians * easeOutCubic(t);
      Vec3 curvedNormal = rotateAroundAxis(start, GLOBAL_SPIN_AXIS, bend);
      Vec3 shearAxis = GLOBAL_SPIN_AXIS.cross(curvedNormal);
      if (shearAxis.lengthSqr() > 1.0E-7) {
         shearAxis = shearAxis.normalize();
         curvedNormal = curvedNormal.add(0.0, ribbon.verticalShear * Math.sin(t * Math.PI), 0.0).normalize();
      }

      double wobble = Math.sin(t * Math.PI * 3.0 + (double)time * 0.3 + ribbon.phase) * 0.022;
      currentRadius *= 1.0 + wobble;
      return center.add(curvedNormal.scale(currentRadius));
   }

   private static void drawWindRibbons(
      VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, float radius, float time, int entityId, float partialTick
   ) {
      List<FirstbornAvatarVortexRenderer.VortexWindRibbon> ribbons = WIND_RIBBONS.get(entityId);
      if (ribbons != null && !ribbons.isEmpty()) {
         for (FirstbornAvatarVortexRenderer.VortexWindRibbon ribbon : ribbons) {
            drawOneWindRibbon(consumer, matrix, cameraPos, center, radius, time, ribbon, partialTick);
         }
      }
   }

   private static void drawBloodStreaks(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 center, float radius, float time, int entityId) {
      for (int i = 0; i < 52; i++) {
         double seed = (double)i * 19.917 + (double)entityId * 0.41;
         double theta = positiveUnit((double)i * 0.61803398875 + (double)time * (0.02 + (double)(i % 5) * 0.0016)) * (Math.PI * 2);
         double yUnit = -0.86 + 1.72 * positiveUnit((double)i * 0.347 + Math.sin((double)time * 0.006 + seed) * 0.045);
         double flat = Math.sqrt(Math.max(0.0, 1.0 - yUnit * yUnit));
         Vec3 headNormal = new Vec3(Math.cos(theta) * flat, yUnit, Math.sin(theta) * flat);
         if (!(headNormal.lengthSqr() < 1.0E-7)) {
            headNormal = headNormal.normalize();
            Vec3 orbitDirection = GLOBAL_SPIN_AXIS.cross(headNormal);
            if (orbitDirection.lengthSqr() < 1.0E-7) {
               orbitDirection = new Vec3(1.0, 0.0, 0.0);
            } else {
               orbitDirection = orbitDirection.normalize();
            }

            double orbitRadius = (double)radius * (1.055 + 0.095 * positiveUnit(seed * 0.13));
            double thickness = (double)radius * (0.02 + 0.01 * positiveUnit(seed));
            double arcLength = randomStable(seed, 0.42, 0.86);
            drawCurvedBloodStreak(consumer, matrix, cameraPos, center, headNormal, orbitDirection, orbitRadius, thickness, arcLength, time, seed);
         }
      }
   }

   private static void drawCurvedBloodStreak(
      VertexConsumer consumer,
      Matrix4f matrix,
      Vec3 cameraPos,
      Vec3 sphereCenter,
      Vec3 headNormal,
      Vec3 headDirection,
      double orbitRadius,
      double baseThickness,
      double arcRadians,
      float time,
      double seed
   ) {
      Vec3[][] rings = new Vec3[10][8];
      Vec3[][] normals = new Vec3[10][8];
      int[] alpha = new int[10];

      for (int s = 0; s <= 9; s++) {
         double t = (double)s / 9.0;
         double trailAngle = -arcRadians * t;
         Vec3 radial = rotateAroundAxis(headNormal, GLOBAL_SPIN_AXIS, trailAngle).normalize();
         Vec3 tangent = GLOBAL_SPIN_AXIS.cross(radial);
         if (tangent.lengthSqr() < 1.0E-7) {
            tangent = headDirection;
         } else {
            tangent = tangent.normalize();
         }

         double localOrbitRadius = orbitRadius * (1.0 + t * 0.035);
         Vec3 ringCenter = sphereCenter.add(radial.scale(localOrbitRadius));
         Vec3 sideA = radial;
         Vec3 sideB = tangent.cross(radial);
         if (sideB.lengthSqr() < 1.0E-7) {
            sideB = new Vec3(0.0, 1.0, 0.0);
         } else {
            sideB = sideB.normalize();
         }

         double shape = (0.16 + 0.84 * Math.sin(t * Math.PI)) * (1.0 - t * 0.8);
         shape = Math.max(0.035, shape);
         double pulse = 0.88 + 0.12 * Math.sin((double)time * 0.35 + seed);
         double thicknessA = baseThickness * shape * pulse * 0.62;
         double thicknessB = baseThickness * shape * pulse;
         alpha[s] = Mth.clamp((int)Math.round(210.0 * (1.0 - t * 0.72)), 22, 210);

         for (int side = 0; side < 8; side++) {
            double a = (Math.PI * 2) * (double)side / 8.0;
            Vec3 normal = sideA.scale(Math.cos(a) * 0.62).add(sideB.scale(Math.sin(a)));
            if (normal.lengthSqr() < 1.0E-7) {
               normal = sideA;
            } else {
               normal = normal.normalize();
            }

            Vec3 pos = ringCenter.add(sideA.scale(Math.cos(a) * thicknessA)).add(sideB.scale(Math.sin(a) * thicknessB));
            rings[s][side] = pos;
            normals[s][side] = normal;
         }
      }

      for (int s = 0; s < 9; s++) {
         for (int side = 0; side < 8; side++) {
            int nextSide = (side + 1) % 8;
            addBloodTubeVertex(consumer, matrix, cameraPos, rings[s][side], normals[s][side], alpha[s]);
            addBloodTubeVertex(consumer, matrix, cameraPos, rings[s + 1][side], normals[s + 1][side], alpha[s + 1]);
            addBloodTubeVertex(consumer, matrix, cameraPos, rings[s + 1][nextSide], normals[s + 1][nextSide], alpha[s + 1]);
            addBloodTubeVertex(consumer, matrix, cameraPos, rings[s][nextSide], normals[s][nextSide], alpha[s]);
         }
      }
   }

   private static void addBloodTubeVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 worldPos, Vec3 normal, int alpha) {
      double light = Math.max(0.0, normal.dot(FAKE_LIGHT_DIRECTION));
      double shade = 0.42 + light * 0.34;
      int r = Mth.clamp((int)Math.round(88.0 * shade), 28, 102);
      int g = Mth.clamp((int)Math.round(3.0 * shade), 0, 9);
      int b = Mth.clamp((int)Math.round(7.0 * shade), 1, 15);
      Vec3 pos = worldPos.subtract(cameraPos);
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(r, g, b, alpha).endVertex();
   }

   private static void addColorVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int red, int green, int blue, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(red, green, blue, alpha).endVertex();
   }

   private static Vec3 randomUnitVector() {
      double y = randomRange(-1.0, 1.0);
      double theta = RANDOM.nextDouble() * (Math.PI * 2);
      double flat = Math.sqrt(Math.max(0.0, 1.0 - y * y));
      return new Vec3(Math.cos(theta) * flat, y, Math.sin(theta) * flat).normalize();
   }

   private static Vec3 rotateAroundAxis(Vec3 vec, Vec3 axis, double angle) {
      axis = axis.normalize();
      double cos = Math.cos(angle);
      double sin = Math.sin(angle);
      Vec3 termA = vec.scale(cos);
      Vec3 termB = axis.cross(vec).scale(sin);
      Vec3 termC = axis.scale(axis.dot(vec) * (1.0 - cos));
      Vec3 result = termA.add(termB).add(termC);
      return result.lengthSqr() < 1.0E-7 ? vec : result.normalize();
   }

   private static double randomStable(double seed, double min, double max) {
      double value = Math.sin(seed * 12.9898 + 78.233) * 43758.5453;
      value -= Math.floor(value);
      return min + value * (max - min);
   }

   private static double positiveUnit(double value) {
      double result = value - Math.floor(value);
      return result < 0.0 ? result + 1.0 : result;
   }

   private static int randomInt(int minInclusive, int maxInclusive) {
      return maxInclusive <= minInclusive ? minInclusive : minInclusive + RANDOM.nextInt(maxInclusive - minInclusive + 1);
   }

   private static double randomRange(double min, double max) {
      return min + RANDOM.nextDouble() * (max - min);
   }

   private static double easeOutCubic(double value) {
      value = Mth.clamp(value, 0.0, 1.0);
      double inv = 1.0 - value;
      return 1.0 - inv * inv * inv;
   }

   private static double easeInCubic(double value) {
      value = Mth.clamp(value, 0.0, 1.0);
      return value * value * value;
   }

   private static final class VortexWindRibbon {
      final Vec3 startNormal;
      final double startRadius;
      final double endRadius;
      final double arcRadians;
      final double width;
      final int alpha;
      final int lifetime;
      final double phase;
      final double verticalShear;
      int age = 0;

      VortexWindRibbon(
         Vec3 startNormal, double startRadius, double endRadius, double arcRadians, double width, int alpha, int lifetime, double phase, double verticalShear
      ) {
         this.startNormal = startNormal;
         this.startRadius = startRadius;
         this.endRadius = endRadius;
         this.arcRadians = arcRadians;
         this.width = width;
         this.alpha = alpha;
         this.lifetime = lifetime;
         this.phase = phase;
         this.verticalShear = verticalShear;
      }
   }
}
