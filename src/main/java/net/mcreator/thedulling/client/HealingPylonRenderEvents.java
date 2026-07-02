package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.DullchestEntity;
import net.mcreator.thedulling.entity.HealingPylonEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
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
import org.joml.Quaternionf;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class HealingPylonRenderEvents {
   private static final Map<Integer, HealingPylonRenderEvents.ClientState> STATES = new HashMap<>();
   private static final int SPHERE_LAT = 12;
   private static final int SPHERE_LON = 24;
   private static final int RADIAL_SEGMENTS = 18;
   private static final int BEAM_LENGTH_SEGMENTS = 18;
   private static final int PYLON_HEALING = 0;
   private static final int PYLON_SPEED = 1;
   private static final int PYLON_TRANSPORT = 2;
   private static final int PYLON_ALERT = 3;
   private static final int PYLON_TRANSFORMATION = 4;
   private static final int PYLON_VACUUM = 5;
   private static final int PYLON_DEPOSIT = 6;
   private static final int PYLON_ARMOR = 7;
   private static final int PYLON_STRENGTH = 8;
   private static final int PYLON_STORM = 9;
   private static final int PYLON_ENCHANTED = 10;

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END && !STATES.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            STATES.clear();
         } else {
            Iterator<Entry<Integer, HealingPylonRenderEvents.ClientState>> it = STATES.entrySet().iterator();

            while (it.hasNext()) {
               HealingPylonRenderEvents.ClientState state = it.next().getValue();
               Entity entity = mc.level.getEntity(state.entityId);
               if (entity instanceof HealingPylonEntity && !entity.isRemoved()) {
                  state.missingTicks = 0;
               } else {
                  state.missingTicks++;
                  if (state.missingTicks > 10) {
                     it.remove();
                  }
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            PoseStack poseStack = event.getPoseStack();
            Vec3 cameraPos = event.getCamera().getPosition();
            float partialTick = event.getPartialTick();
            float time = (float)level.getGameTime() + partialTick;
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer buffer = bufferSource.getBuffer(BurgeoningSolarRenderType.solar());

            for (Entity entity : level.entitiesForRendering()) {
               if (entity instanceof HealingPylonEntity) {
                  HealingPylonEntity pylon = (HealingPylonEntity)entity;
                  if (!pylon.isInvisible()) {
                     HealingPylonRenderEvents.ClientState state = STATES.computeIfAbsent(pylon.getId(), HealingPylonRenderEvents.ClientState::new);
                     updateState(level, state, pylon, partialTick);
                     HealingPylonRenderEvents.ColorData pylonColor = colorForPylon(pylon);
                     Vec3 orbRender = state.orbWorld.subtract(cameraPos);
                     poseStack.pushPose();
                     poseStack.translate(orbRender.x, orbRender.y, orbRender.z);
                     renderOrb(poseStack, buffer, time, computeOrbAlpha(pylon, partialTick), pylonColor);
                     poseStack.popPose();

                     for (int i = 0; i < 3; i++) {
                        if (!(state.beamAlpha[i] <= 0.01F) && state.beamEnds[i] != null) {
                           Vec3 start = state.orbWorld.subtract(cameraPos);
                           Vec3 end = state.beamEnds[i].subtract(cameraPos);
                           Entity beamTarget = null;
                           Optional<UUID> beamUuid = pylon.getHealTargetUUID(i);
                           if (beamUuid.isPresent()) {
                              beamTarget = findEntityByUUID(level, beamUuid.get());
                           }

                           if (pylon.getPylonTypeId() == 6 && beamTarget instanceof DullchestEntity) {
                              HealingPylonRenderEvents.ColorData chestColor = new HealingPylonRenderEvents.ColorData(0.05F, 0.9F, 0.72F).mixToWhite(0.35F);
                              renderGradientBeam(poseStack, buffer, start, end, time, state.beamAlpha[i], pylonColor, chestColor);
                           } else {
                              renderBeam(poseStack, buffer, start, end, time, state.beamAlpha[i], pylonColor);
                           }
                        }
                     }

                     if (state.networkAlpha > 0.01F && state.networkEnd != null) {
                        Optional<UUID> uuid = pylon.getNetworkTargetUUID();
                        if ((uuid.isPresent() ? findEntityByUUID(level, uuid.get()) : null) instanceof HealingPylonEntity targetPylon
                           && shouldRenderNetworkBeam(pylon, targetPylon)) {
                           HealingPylonRenderEvents.ColorData targetColor = colorForPylon(targetPylon);
                           Vec3 startx = state.orbWorld.subtract(cameraPos);
                           Vec3 endx = state.networkEnd.subtract(cameraPos);
                           renderGradientBeam(poseStack, buffer, startx, endx, time, state.networkAlpha, pylonColor, targetColor);
                        }
                     }
                  }
               }
            }

            renderLinkedDullchestBeams(level, poseStack, buffer, cameraPos, partialTick, time);
            bufferSource.endBatch(BurgeoningSolarRenderType.solar());
         }
      }
   }

   private static void renderLinkedDullchestBeams(ClientLevel level, PoseStack poseStack, VertexConsumer buffer, Vec3 cameraPos, float partialTick, float time) {
      HealingPylonRenderEvents.ColorData chestColor = new HealingPylonRenderEvents.ColorData(0.05F, 0.9F, 0.72F).mixToWhite(0.35F);

      for (Entity entity : level.entitiesForRendering()) {
         if (entity instanceof DullchestEntity) {
            DullchestEntity chest = (DullchestEntity)entity;
            if (chest.isAlive() && !chest.isRemoved() && !chest.isInvisible()) {
               Optional<UUID> depositUuid = chest.getLinkedDepositPylonUUID();
               if (!depositUuid.isEmpty()) {
                  Entity target = findEntityByUUID(level, depositUuid.get());
                  if (target instanceof HealingPylonEntity) {
                     HealingPylonEntity deposit = (HealingPylonEntity)target;
                     if (deposit.isAlive() && !deposit.isRemoved() && !deposit.isInvisible() && deposit.getPylonTypeId() == 6) {
                        Vec3 start = getDullchestBeamOrigin(chest, partialTick).subtract(cameraPos);
                        Vec3 end = deposit.getHealingOrbWorldPos(partialTick).subtract(cameraPos);
                        renderGradientBeam(poseStack, buffer, start, end, time, 1.0F, chestColor, colorForPylon(deposit));
                     }
                  }
               }
            }
         }
      }
   }

   private static Vec3 getDullchestBeamOrigin(DullchestEntity chest, float partialTick) {
      return chest.getPosition(partialTick).add(0.0, (double)chest.getBbHeight() * 0.65, 0.0);
   }

   private static void updateState(ClientLevel level, HealingPylonRenderEvents.ClientState state, HealingPylonEntity pylon, float partialTick) {
      Vec3 desiredOrb = pylon.getHealingOrbWorldPos(partialTick);
      if (!state.initialized) {
         state.orbWorld = desiredOrb;

         for (int i = 0; i < 3; i++) {
            state.beamEnds[i] = desiredOrb;
            state.beamAlpha[i] = 0.0F;
         }

         state.networkEnd = desiredOrb;
         state.networkAlpha = 0.0F;
         state.initialized = true;
      } else {
         state.orbWorld = state.orbWorld.lerp(desiredOrb, 0.35);
      }

      for (int i = 0; i < 3; i++) {
         Optional<UUID> uuid = pylon.getHealTargetUUID(i);
         Entity target = uuid.isPresent() ? findEntityByUUID(level, uuid.get()) : null;
         if (target != null && target.isAlive()) {
            double yOffset = target instanceof LivingEntity living ? (double)living.getBbHeight() * 0.55 : (double)target.getBbHeight() * 0.5;
            Vec3 desiredEnd = target.getPosition(partialTick).add(0.0, yOffset, 0.0);
            state.beamEnds[i] = state.beamEnds[i] == null ? desiredEnd : state.beamEnds[i].lerp(desiredEnd, 0.35);
            state.beamAlpha[i] = Mth.lerp(0.25F, state.beamAlpha[i], 1.0F);
         } else {
            state.beamAlpha[i] = Mth.lerp(0.25F, state.beamAlpha[i], 0.0F);
         }
      }

      Optional<UUID> networkUuid = pylon.getNetworkTargetUUID();
      if ((networkUuid.isPresent() ? findEntityByUUID(level, networkUuid.get()) : null) instanceof HealingPylonEntity targetPylon
         && targetPylon.isAlive()
         && !targetPylon.isInvisible()
         && shouldRenderNetworkBeam(pylon, targetPylon)) {
         Vec3 desiredNetworkEnd = targetPylon.getHealingOrbWorldPos(partialTick);
         state.networkEnd = state.networkEnd == null ? desiredNetworkEnd : state.networkEnd.lerp(desiredNetworkEnd, 0.35);
         state.networkAlpha = Mth.lerp(0.18F, state.networkAlpha, 1.0F);
         return;
      }

      state.networkAlpha = Mth.lerp(0.18F, state.networkAlpha, 0.0F);
   }

   private static boolean shouldRenderNetworkBeam(HealingPylonEntity pylon, HealingPylonEntity targetPylon) {
      if (pylon != null && targetPylon != null && pylon != targetPylon) {
         Optional<UUID> reverse = targetPylon.getNetworkTargetUUID();
         return reverse.isPresent() && reverse.get().equals(pylon.getUUID()) ? pylon.getId() < targetPylon.getId() : true;
      } else {
         return false;
      }
   }

   private static Entity findEntityByUUID(ClientLevel level, UUID uuid) {
      for (Entity entity : level.entitiesForRendering()) {
         if (uuid.equals(entity.getUUID())) {
            return entity;
         }
      }

      return null;
   }

   private static HealingPylonRenderEvents.ColorData colorForPylon(HealingPylonEntity pylon) {
      if (pylon == null) {
         return new HealingPylonRenderEvents.ColorData(1.0F, 0.12F, 0.82F);
      } else {
         return switch (pylon.getPylonTypeId()) {
            case 0 -> new HealingPylonRenderEvents.ColorData(1.0F, 0.12F, 0.82F);
            case 1 -> new HealingPylonRenderEvents.ColorData(0.35F, 0.85F, 1.0F);
            case 2 -> new HealingPylonRenderEvents.ColorData(0.72F, 0.18F, 1.0F);
            case 3 -> new HealingPylonRenderEvents.ColorData(1.0F, 0.05F, 0.05F);
            case 4 -> new HealingPylonRenderEvents.ColorData(1.0F, 0.58F, 0.08F);
            case 5 -> new HealingPylonRenderEvents.ColorData(0.72F, 1.0F, 0.1F);
            case 6 -> new HealingPylonRenderEvents.ColorData(0.05F, 0.9F, 0.72F);
            case 7 -> new HealingPylonRenderEvents.ColorData(0.42F, 0.52F, 0.66F);
            case 8 -> new HealingPylonRenderEvents.ColorData(0.7F, 0.02F, 0.02F);
            case 9 -> new HealingPylonRenderEvents.ColorData(1.0F, 1.0F, 1.0F);
            case 10 -> new HealingPylonRenderEvents.ColorData(0.4F, 1.0F, 0.05F);
            default -> new HealingPylonRenderEvents.ColorData(1.0F, 0.12F, 0.82F);
         };
      }
   }

   private static float computeOrbAlpha(HealingPylonEntity pylon, float partialTick) {
      float spawnFade = smooth(Mth.clamp(((float)pylon.tickCount + partialTick) / 10.0F, 0.0F, 1.0F));
      if (pylon.deathTime > 0) {
         float deathFade = 1.0F - smooth(Mth.clamp(((float)pylon.deathTime + partialTick) / 20.0F, 0.0F, 1.0F));
         return spawnFade * deathFade;
      } else {
         return spawnFade;
      }
   }

   private static float smooth(float t) {
      return t * t * (3.0F - 2.0F * t);
   }

   private static void renderOrb(PoseStack poseStack, VertexConsumer buffer, float time, float alpha, HealingPylonRenderEvents.ColorData baseColor) {
      float pulse = 1.0F + Mth.sin(time * 0.18F) * 0.035F;
      HealingPylonRenderEvents.ColorData midA = baseColor.mixToWhite(0.25F);
      HealingPylonRenderEvents.ColorData midB = baseColor.mixToWhite(0.5F);
      HealingPylonRenderEvents.ColorData innerA = baseColor.mixToWhite(0.78F);
      HealingPylonRenderEvents.ColorData innerB = baseColor.mixToWhite(1.0F);
      poseStack.pushPose();
      poseStack.mulPose(Axis.YP.rotationDegrees(time * 1.6F));
      poseStack.mulPose(Axis.XP.rotationDegrees(12.0F + time * 0.9F));
      poseStack.mulPose(Axis.ZP.rotationDegrees(time * 0.7F));
      renderRippleSphere(poseStack, buffer, 0.48F * pulse, baseColor.r, baseColor.g, baseColor.b, 0.2F * alpha, time, 0.035F, 0.55F, 0.0F);
      renderRippleSphere(poseStack, buffer, 0.39F * pulse, midA.r, midA.g, midA.b, 0.3F * alpha, time, 0.028F, 0.45F, 4.0F);
      renderRippleSphere(poseStack, buffer, 0.3F * pulse, midB.r, midB.g, midB.b, 0.45F * alpha, time, 0.02F, 0.38F, 8.0F);
      renderRippleSphere(poseStack, buffer, 0.22F * pulse, innerA.r, innerA.g, innerA.b, 0.78F * alpha, time, 0.012F, 0.3F, 12.0F);
      renderRippleSphere(poseStack, buffer, 0.14F * pulse, innerB.r, innerB.g, innerB.b, 1.0F * alpha, time, 0.006F, 0.22F, 16.0F);
      poseStack.popPose();
   }

   private static void renderBeam(
      PoseStack poseStack, VertexConsumer buffer, Vec3 start, Vec3 end, float time, float alpha, HealingPylonRenderEvents.ColorData baseColor
   ) {
      Vec3 delta = end.subtract(start);
      float length = (float)delta.length();
      if (!(length <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(start.x, start.y, start.z);
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
         poseStack.mulPose(rotation);
         HealingPylonRenderEvents.ColorData midA = baseColor.mixToWhite(0.28F);
         HealingPylonRenderEvents.ColorData midB = baseColor.mixToWhite(0.55F);
         HealingPylonRenderEvents.ColorData innerA = baseColor.mixToWhite(0.82F);
         HealingPylonRenderEvents.ColorData innerB = baseColor.mixToWhite(1.0F);
         renderBeamLayer(poseStack, buffer, length, 0.09F, baseColor.r, baseColor.g, baseColor.b, 0.2F * alpha, time, 0.12F);
         renderBeamLayer(poseStack, buffer, length, 0.065F, midA.r, midA.g, midA.b, 0.3F * alpha, time, 0.09F);
         renderBeamLayer(poseStack, buffer, length, 0.045F, midB.r, midB.g, midB.b, 0.48F * alpha, time, 0.06F);
         renderBeamLayer(poseStack, buffer, length, 0.028F, innerA.r, innerA.g, innerA.b, 0.8F * alpha, time, 0.035F);
         renderBeamLayer(poseStack, buffer, length, 0.016F, innerB.r, innerB.g, innerB.b, 1.0F * alpha, time, 0.018F);
         poseStack.popPose();
      }
   }

   private static void renderGradientBeam(
      PoseStack poseStack,
      VertexConsumer buffer,
      Vec3 start,
      Vec3 end,
      float time,
      float alpha,
      HealingPylonRenderEvents.ColorData startColor,
      HealingPylonRenderEvents.ColorData endColor
   ) {
      Vec3 delta = end.subtract(start);
      float length = (float)delta.length();
      if (!(length <= 0.01F)) {
         poseStack.pushPose();
         poseStack.translate(start.x, start.y, start.z);
         Quaternionf rotation = new Quaternionf().rotationTo(0.0F, 0.0F, 1.0F, (float)delta.x / length, (float)delta.y / length, (float)delta.z / length);
         poseStack.mulPose(rotation);
         renderGradientBeamLayer(poseStack, buffer, length, 0.105F, startColor, endColor, 0.24F * alpha, time, 0.1F);
         renderGradientBeamLayer(poseStack, buffer, length, 0.075F, startColor.mixToWhite(0.25F), endColor.mixToWhite(0.25F), 0.36F * alpha, time, 0.08F);
         renderGradientBeamLayer(poseStack, buffer, length, 0.05F, startColor.mixToWhite(0.5F), endColor.mixToWhite(0.5F), 0.55F * alpha, time, 0.055F);
         renderGradientBeamLayer(poseStack, buffer, length, 0.03F, startColor.mixToWhite(0.8F), endColor.mixToWhite(0.8F), 0.82F * alpha, time, 0.032F);
         renderGradientBeamLayer(poseStack, buffer, length, 0.017F, startColor.mixToWhite(1.0F), endColor.mixToWhite(1.0F), 1.0F * alpha, time, 0.018F);
         poseStack.popPose();
      }
   }

   private static void renderRippleSphere(
      PoseStack poseStack,
      VertexConsumer buffer,
      float radius,
      float r,
      float g,
      float b,
      float a,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      Matrix4f matrix = poseStack.last().pose();

      for (int lat = 0; lat < 12; lat++) {
         float v0 = (float)lat / 12.0F;
         float v1 = (float)(lat + 1) / 12.0F;

         for (int lon = 0; lon < 24; lon++) {
            float u0 = (float)lon / 24.0F;
            float u1 = (float)(lon + 1) / 24.0F;
            addSphereVertex(buffer, matrix, radius, u0, v0, r, g, b, a, time, rippleStrength, rippleSpeed, seed);
            addSphereVertex(buffer, matrix, radius, u0, v1, r, g, b, a, time, rippleStrength, rippleSpeed, seed);
            addSphereVertex(buffer, matrix, radius, u1, v1, r, g, b, a, time, rippleStrength, rippleSpeed, seed);
            addSphereVertex(buffer, matrix, radius, u1, v0, r, g, b, a, time, rippleStrength, rippleSpeed, seed);
         }
      }
   }

   private static void addSphereVertex(
      VertexConsumer buffer,
      Matrix4f matrix,
      float baseRadius,
      float u,
      float v,
      float r,
      float g,
      float b,
      float a,
      float time,
      float rippleStrength,
      float rippleSpeed,
      float seed
   ) {
      float phi = (v - 0.5F) * (float) Math.PI;
      float theta = u * (float) (Math.PI * 2);
      float nx = Mth.cos(theta) * Mth.cos(phi);
      float ny = Mth.sin(phi);
      float nz = Mth.sin(theta) * Mth.cos(phi);
      float ripple = (
            Mth.sin(theta * 4.0F + phi * 3.0F - time * rippleSpeed + seed) * 0.55F
               + Mth.sin(theta * 7.0F - phi * 5.0F + time * rippleSpeed * 0.75F + seed) * 0.45F
         )
         * rippleStrength;
      float radius = baseRadius * (1.0F + ripple);
      buffer.vertex(matrix, nx * radius, ny * radius, nz * radius).color(r, g, b, a).endVertex();
   }

   private static void renderBeamLayer(
      PoseStack poseStack, VertexConsumer buffer, float length, float radius, float r, float g, float b, float a, float time, float rippleStrength
   ) {
      if (!(a <= 0.001F) && !(radius <= 0.001F) && !(length <= 0.01F)) {
         Matrix4f matrix = poseStack.last().pose();

         for (int seg = 0; seg < 18; seg++) {
            float t0 = (float)seg / 18.0F;
            float t1 = (float)(seg + 1) / 18.0F;
            float z0 = t0 * length;
            float z1 = t1 * length;
            float pulse0 = 1.0F + rippleStrength * Mth.sin(z0 * 9.0F - time * 0.55F);
            float pulse1 = 1.0F + rippleStrength * Mth.sin(z1 * 9.0F - time * 0.55F);
            float r0 = radius * pulse0;
            float r1 = radius * pulse1;

            for (int i = 0; i < 18; i++) {
               float a0 = (float)((Math.PI * 2) * (double)i / 18.0);
               float a1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
               float x00 = Mth.cos(a0) * r0;
               float y00 = Mth.sin(a0) * r0;
               float x10 = Mth.cos(a1) * r0;
               float y10 = Mth.sin(a1) * r0;
               float x01 = Mth.cos(a0) * r1;
               float y01 = Mth.sin(a0) * r1;
               float x11 = Mth.cos(a1) * r1;
               float y11 = Mth.sin(a1) * r1;
               addQuad(buffer, matrix, x00, y00, z0, x10, y10, z0, x11, y11, z1, x01, y01, z1, r, g, b, a);
            }
         }
      }
   }

   private static void renderGradientBeamLayer(
      PoseStack poseStack,
      VertexConsumer buffer,
      float length,
      float radius,
      HealingPylonRenderEvents.ColorData startColor,
      HealingPylonRenderEvents.ColorData endColor,
      float a,
      float time,
      float rippleStrength
   ) {
      if (!(a <= 0.001F) && !(radius <= 0.001F) && !(length <= 0.01F)) {
         Matrix4f matrix = poseStack.last().pose();

         for (int seg = 0; seg < 18; seg++) {
            float t0 = (float)seg / 18.0F;
            float t1 = (float)(seg + 1) / 18.0F;
            float z0 = t0 * length;
            float z1 = t1 * length;
            float pulse0 = 1.0F + rippleStrength * Mth.sin(z0 * 7.0F - time * 0.45F);
            float pulse1 = 1.0F + rippleStrength * Mth.sin(z1 * 7.0F - time * 0.45F);
            float r0 = radius * pulse0;
            float r1 = radius * pulse1;
            HealingPylonRenderEvents.ColorData c0 = HealingPylonRenderEvents.ColorData.lerp(startColor, endColor, t0);
            HealingPylonRenderEvents.ColorData c1 = HealingPylonRenderEvents.ColorData.lerp(startColor, endColor, t1);

            for (int i = 0; i < 18; i++) {
               float a0 = (float)((Math.PI * 2) * (double)i / 18.0);
               float a1 = (float)((Math.PI * 2) * (double)(i + 1) / 18.0);
               float x00 = Mth.cos(a0) * r0;
               float y00 = Mth.sin(a0) * r0;
               float x10 = Mth.cos(a1) * r0;
               float y10 = Mth.sin(a1) * r0;
               float x01 = Mth.cos(a0) * r1;
               float y01 = Mth.sin(a0) * r1;
               float x11 = Mth.cos(a1) * r1;
               float y11 = Mth.sin(a1) * r1;
               addGradientQuad(buffer, matrix, x00, y00, z0, x10, y10, z0, x11, y11, z1, x01, y01, z1, c0, c1, a);
            }
         }
      }
   }

   private static void addQuad(
      VertexConsumer buffer,
      Matrix4f matrix,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float r,
      float g,
      float b,
      float a
   ) {
      buffer.vertex(matrix, x0, y0, z0).color(r, g, b, a).endVertex();
      buffer.vertex(matrix, x1, y1, z1).color(r, g, b, a).endVertex();
      buffer.vertex(matrix, x2, y2, z2).color(r, g, b, a).endVertex();
      buffer.vertex(matrix, x3, y3, z3).color(r, g, b, a).endVertex();
   }

   private static void addGradientQuad(
      VertexConsumer buffer,
      Matrix4f matrix,
      float x0,
      float y0,
      float z0,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      HealingPylonRenderEvents.ColorData c0,
      HealingPylonRenderEvents.ColorData c1,
      float a
   ) {
      buffer.vertex(matrix, x0, y0, z0).color(c0.r, c0.g, c0.b, a).endVertex();
      buffer.vertex(matrix, x1, y1, z1).color(c0.r, c0.g, c0.b, a).endVertex();
      buffer.vertex(matrix, x2, y2, z2).color(c1.r, c1.g, c1.b, a).endVertex();
      buffer.vertex(matrix, x3, y3, z3).color(c1.r, c1.g, c1.b, a).endVertex();
   }

   private static final class ClientState {
      private final int entityId;
      private Vec3 orbWorld = Vec3.ZERO;
      private final Vec3[] beamEnds = new Vec3[3];
      private final float[] beamAlpha = new float[3];
      private Vec3 networkEnd = null;
      private float networkAlpha = 0.0F;
      private boolean initialized = false;
      private int missingTicks = 0;

      private ClientState(int entityId) {
         this.entityId = entityId;
      }
   }

   private static final class ColorData {
      final float r;
      final float g;
      final float b;

      private ColorData(float r, float g, float b) {
         this.r = r;
         this.g = g;
         this.b = b;
      }

      HealingPylonRenderEvents.ColorData mixToWhite(float amount) {
         float t = Mth.clamp(amount, 0.0F, 1.0F);
         return new HealingPylonRenderEvents.ColorData(Mth.lerp(t, this.r, 1.0F), Mth.lerp(t, this.g, 1.0F), Mth.lerp(t, this.b, 1.0F));
      }

      static HealingPylonRenderEvents.ColorData lerp(HealingPylonRenderEvents.ColorData a, HealingPylonRenderEvents.ColorData b, float t) {
         t = HealingPylonRenderEvents.smooth(Mth.clamp(t, 0.0F, 1.0F));
         return new HealingPylonRenderEvents.ColorData(Mth.lerp(t, a.r, b.r), Mth.lerp(t, a.g, b.g), Mth.lerp(t, a.b, b.b));
      }
   }
}
