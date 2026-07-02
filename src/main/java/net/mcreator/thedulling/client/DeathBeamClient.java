package net.mcreator.thedulling.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import net.mcreator.thedulling.network.DeathBeamPackets;
import net.mcreator.thedulling.world.DeathBeamManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent.LoggingOut;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;
import net.minecraftforge.registries.ForgeRegistries;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class DeathBeamClient {
   private static final Map<UUID, DeathBeamClient.ClientBeam> ACTIVE = new LinkedHashMap<>();
   private static int clientTick = 0;
   private static final int SPHERE_LAT_SEGMENTS = 14;
   private static final int SPHERE_LON_SEGMENTS = 24;
   private static final float[][] SPHERE_X = new float[15][25];
   private static final float[][] SPHERE_Y = new float[15][25];
   private static final float[][] SPHERE_Z = new float[15][25];
   private static final int BEAM_LENGTH_SEGMENTS = 30;
   private static final int BEAM_RADIAL_SEGMENTS = 18;
   private static final float[] CIRCLE_COS = new float[19];
   private static final float[] CIRCLE_SIN = new float[19];
   private static final ResourceLocation BEAM_LOOP_SOUND_ID = ResourceLocation.fromNamespaceAndPath("thedulling", "beam_loop");
   private static final RenderType DEATHBEAM_RENDER = RenderType.create(
      "thedulling:deathbeam_procedural",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      512,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
         .setTransparencyState(new TransparencyStateShard("deathbeam_transparency", () -> {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
         }, () -> RenderSystem.disableBlend()))
         .setCullState(new CullStateShard(false))
         .setDepthTestState(new DepthTestStateShard("lequal", 515))
         .setWriteMaskState(new WriteMaskStateShard(true, false))
         .createCompositeState(false)
   );

   public static void handleSync(DeathBeamPackets.SyncMessage msg) {
      DeathBeamClient.ClientBeam beam = ACTIVE.get(msg.id);
      if (beam == null) {
         beam = new DeathBeamClient.ClientBeam(msg.id);
         ACTIVE.put(msg.id, beam);
      }

      beam.dimensionId = msg.dimensionId;
      beam.originX = msg.originX;
      beam.originY = msg.originY;
      beam.originZ = msg.originZ;
      beam.dirX = msg.dirX;
      beam.dirY = msg.dirY;
      beam.dirZ = msg.dirZ;
      beam.axisX = msg.axisX;
      beam.axisY = msg.axisY;
      beam.axisZ = msg.axisZ;
      beam.durationTicks = msg.durationTicks;
      beam.introTicks = msg.introTicks;
      beam.fadeTicks = msg.fadeTicks;
      beam.ageTicks = msg.ageTicks;
      beam.beamThickness = msg.beamThickness;
      beam.maxRange = msg.maxRange;
      beam.branches = msg.branches;
      beam.lastSeenTick = clientTick;
      beam.impactActive = msg.impactActive;
      beam.impactX = msg.impactX;
      beam.impactY = msg.impactY;
      beam.impactZ = msg.impactZ;
   }

   public static void handleRemove(DeathBeamPackets.RemoveMessage msg) {
      DeathBeamClient.ClientBeam beam = ACTIVE.remove(msg.id);
      if (beam != null) {
         stopLoopSound(beam);
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         clientTick++;
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            for (DeathBeamClient.ClientBeam beam : ACTIVE.values()) {
               stopLoopSound(beam);
            }

            ACTIVE.clear();
         } else {
            Iterator<DeathBeamClient.ClientBeam> it = ACTIVE.values().iterator();

            while (it.hasNext()) {
               DeathBeamClient.ClientBeam beam = it.next();
               if (clientTick - beam.lastSeenTick > 6 || beam.ageTicks >= beam.durationTicks) {
                  stopLoopSound(beam);
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
      for (DeathBeamClient.ClientBeam beam : ACTIVE.values()) {
         stopLoopSound(beam);
      }

      ACTIVE.clear();
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_PARTICLES) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level != null && !ACTIVE.isEmpty()) {
            ResourceLocation currentDim = mc.level.dimension().location();
            Vec3 cam = event.getCamera().getPosition();
            float partialTick = event.getPartialTick();
            PoseStack poseStack = event.getPoseStack();
            BufferSource bufferSource = MultiBufferSource.immediate(Tesselator.getInstance().getBuilder());
            VertexConsumer vc = bufferSource.getBuffer(DEATHBEAM_RENDER);
            VertexConsumer lightningVc = bufferSource.getBuffer(DullingChargeRenderTypes.whiteLightning());

            for (DeathBeamClient.ClientBeam beam : ACTIVE.values()) {
               if (currentDim.equals(beam.dimensionId)) {
                  renderBeamSystem(poseStack, vc, lightningVc, beam, cam, partialTick);
               }
            }

            bufferSource.endBatch();
         }
      }
   }

   private static void renderBeamSystem(
      PoseStack poseStack, VertexConsumer vc, VertexConsumer lightningVc, DeathBeamClient.ClientBeam beam, Vec3 cam, float partialTick
   ) {
      float visualAge = (float)beam.ageTicks + partialTick;
      float alphaMul = currentFadeAlpha(beam, visualAge);
      if (!(alphaMul <= 0.001F)) {
         Vec3 origin = new Vec3(beam.originX, beam.originY, beam.originZ);
         Vec3 mainDir = DeathBeamManager.normalizeOr(new Vec3(beam.dirX, beam.dirY, beam.dirZ), DeathBeamManager.DEFAULT_DOWN);
         Vec3 branchAxis = DeathBeamManager.normalizeOr(new Vec3(beam.axisX, beam.axisY, beam.axisZ), DeathBeamManager.WORLD_UP);
         poseStack.pushPose();
         poseStack.translate(origin.x - cam.x, origin.y - cam.y, origin.z - cam.z);
         Matrix4f mat = poseStack.last().pose();
         float introProgress = currentIntroProgress(beam, visualAge);
         float spherePulse = 1.0F + 0.05F * Mth.sin(visualAge * 0.65F);
         float sphereRadius = (float)(beam.beamThickness * 1.2) * introProgress * spherePulse;
         if (sphereRadius > 0.001F) {
            renderSphereLayers(mat, vc, sphereRadius, alphaMul);
            renderIntroSphereLightning(mat, lightningVc, sphereRadius, beam, visualAge, alphaMul);
         }

         if (visualAge >= (float)beam.introTicks) {
            for (int i = 0; i < beam.branches; i++) {
               Vec3 branchDir = getBranchDirection(mainDir, branchAxis, beam.branches, i);
               renderBranch(mat, vc, branchDir, (float)beam.maxRange, (float)beam.beamThickness, alphaMul, visualAge);
               renderBranchLightning(mat, lightningVc, branchDir, (float)beam.maxRange, (float)beam.beamThickness, beam, i, visualAge, alphaMul);
            }
         }

         if (beam.impactActive) {
            Vec3 impactLocal = new Vec3(beam.impactX - origin.x, beam.impactY - origin.y, beam.impactZ - origin.z);
            renderImpactTipLightning(mat, lightningVc, impactLocal, (float)beam.beamThickness, beam, visualAge, alphaMul);
         }

         poseStack.popPose();
      }
   }

   private static void renderSphereLayers(Matrix4f mat, VertexConsumer vc, float radius, float alphaMul) {
      renderSphereShell(mat, vc, radius, 255, 120, 18, scaledAlpha(52, alphaMul));
      renderSphereShell(mat, vc, radius * 0.8F, 255, 175, 50, scaledAlpha(98, alphaMul));
      renderSphereShell(mat, vc, radius * 0.56F, 255, 255, 255, scaledAlpha(156, alphaMul));
      renderSphereShell(mat, vc, radius * 0.32F, 255, 255, 255, scaledAlpha(236, alphaMul));
   }

   private static void renderSphereShell(Matrix4f mat, VertexConsumer vc, float radius, int r, int g, int b, int a) {
      for (int lat = 0; lat < 14; lat++) {
         for (int lon = 0; lon < 24; lon++) {
            float x1 = SPHERE_X[lat][lon] * radius;
            float y1 = SPHERE_Y[lat][lon] * radius;
            float z1 = SPHERE_Z[lat][lon] * radius;
            float x2 = SPHERE_X[lat + 1][lon] * radius;
            float y2 = SPHERE_Y[lat + 1][lon] * radius;
            float z2 = SPHERE_Z[lat + 1][lon] * radius;
            float x3 = SPHERE_X[lat + 1][lon + 1] * radius;
            float y3 = SPHERE_Y[lat + 1][lon + 1] * radius;
            float z3 = SPHERE_Z[lat + 1][lon + 1] * radius;
            float x4 = SPHERE_X[lat][lon + 1] * radius;
            float y4 = SPHERE_Y[lat][lon + 1] * radius;
            float z4 = SPHERE_Z[lat][lon + 1] * radius;
            addDoubleSidedQuad(vc, mat, x1, y1, z1, x2, y2, z2, x3, y3, z3, x4, y4, z4, r, g, b, a);
         }
      }
   }

   private static void renderBranch(Matrix4f mat, VertexConsumer vc, Vec3 dir, float length, float thickness, float alphaMul, float visualAge) {
      renderBeamShell(mat, vc, dir, length, thickness * 0.5F, 1.0F, 255, 120, 18, scaledAlpha(44, alphaMul), visualAge);
      renderBeamShell(mat, vc, dir, length, thickness * 0.5F, 0.76F, 255, 175, 50, scaledAlpha(86, alphaMul), visualAge);
      renderBeamShell(mat, vc, dir, length, thickness * 0.5F, 0.52F, 255, 255, 255, scaledAlpha(142, alphaMul), visualAge);
      renderBeamShell(mat, vc, dir, length, thickness * 0.5F, 0.3F, 255, 255, 255, scaledAlpha(224, alphaMul), visualAge);
   }

   private static void renderBeamShell(
      Matrix4f mat, VertexConsumer vc, Vec3 direction, float length, float baseRadius, float shellScale, int r, int g, int b, int a, float visualAge
   ) {
      Vec3 dir = DeathBeamManager.normalizeOr(direction, DeathBeamManager.DEFAULT_DOWN);
      Vec3 u = DeathBeamManager.safePerpendicular(dir);
      Vec3 v = DeathBeamManager.normalizeOr(dir.cross(u), DeathBeamManager.WORLD_X);

      for (int i = 0; i < 30; i++) {
         float t0 = (float)i / 30.0F;
         float t1 = (float)(i + 1) / 30.0F;
         float radius0 = baseRadius * shellScale * beamEnvelope(t0, visualAge);
         float radius1 = baseRadius * shellScale * beamEnvelope(t1, visualAge);
         Vec3 c0 = dir.scale((double)(length * t0));
         Vec3 c1 = dir.scale((double)(length * t1));

         for (int j = 0; j < 18; j++) {
            float cos1 = CIRCLE_COS[j];
            float sin1 = CIRCLE_SIN[j];
            float cos2 = CIRCLE_COS[j + 1];
            float sin2 = CIRCLE_SIN[j + 1];
            Vec3 p1 = c0.add(u.scale((double)(radius0 * cos1))).add(v.scale((double)(radius0 * sin1)));
            Vec3 p2 = c0.add(u.scale((double)(radius0 * cos2))).add(v.scale((double)(radius0 * sin2)));
            Vec3 p3 = c1.add(u.scale((double)(radius1 * cos2))).add(v.scale((double)(radius1 * sin2)));
            Vec3 p4 = c1.add(u.scale((double)(radius1 * cos1))).add(v.scale((double)(radius1 * sin1)));
            addDoubleSidedQuad(
               vc,
               mat,
               (float)p1.x,
               (float)p1.y,
               (float)p1.z,
               (float)p2.x,
               (float)p2.y,
               (float)p2.z,
               (float)p3.x,
               (float)p3.y,
               (float)p3.z,
               (float)p4.x,
               (float)p4.y,
               (float)p4.z,
               r,
               g,
               b,
               a
            );
         }
      }
   }

   private static float beamEnvelope(float t, float visualAge) {
      float pulse = 1.0F + 0.035F * Mth.sin(visualAge * 0.75F + t * 9.5F);
      float base;
      if (t < 0.09F) {
         base = Mth.lerp(t / 0.09F, 0.03F, 1.0F);
      } else if (t > 0.88F) {
         base = Mth.clamp((1.0F - t) / 0.12F, 0.0F, 1.0F);
      } else {
         base = 1.0F;
      }

      return Math.max(0.0F, base * pulse);
   }

   private static Vec3 getBranchDirection(Vec3 mainDirection, Vec3 branchAxis, int branches, int branchIndex) {
      if (branches > 1 && branchIndex > 0) {
         double stepDeg = 360.0 / (double)branches;
         double offsetDeg = stepDeg * (double)branchIndex;
         return DeathBeamManager.normalizeOr(DeathBeamManager.rotateAroundAxis(mainDirection, branchAxis, Math.toRadians(offsetDeg)), mainDirection);
      } else {
         return mainDirection;
      }
   }

   private static void renderIntroSphereLightning(
      Matrix4f mat, VertexConsumer vc, float radius, DeathBeamClient.ClientBeam beam, float visualAge, float alphaMul
   ) {
      int arcs = Mth.clamp((int)(radius * 4.0F), 3, 10);
      long timeGroup = (long)visualAge / 2L;

      for (int i = 0; i < arcs; i++) {
         long seed = beam.id.getMostSignificantBits() ^ (long)i * 91815541L ^ timeGroup * 31L;
         RandomSource random = RandomSource.create(seed);
         Vec3 a = randomPointInSphere(random, (double)(radius * 1.25F));
         Vec3 b = randomPointInSphere(random, (double)(radius * 1.25F));
         ProceduralLightningRenderer.drawLayeredBolt(
            vc,
            mat,
            Vec3.ZERO,
            a,
            b,
            4 + random.nextInt(4),
            (double)radius * 0.18,
            Math.max(0.018, (double)radius * 0.035),
            2,
            seed,
            255,
            255,
            255,
            scaledAlpha(210, alphaMul)
         );
      }
   }

   private static void renderBranchLightning(
      Matrix4f mat,
      VertexConsumer vc,
      Vec3 direction,
      float length,
      float thickness,
      DeathBeamClient.ClientBeam beam,
      int branchIndex,
      float visualAge,
      float alphaMul
   ) {
      Vec3 dir = DeathBeamManager.normalizeOr(direction, DeathBeamManager.DEFAULT_DOWN);
      Vec3 u = DeathBeamManager.safePerpendicular(dir);
      Vec3 v = DeathBeamManager.normalizeOr(dir.cross(u), DeathBeamManager.WORLD_X);
      int arcs = Mth.clamp((int)Math.ceil((double)(thickness * 3.0F)), 3, 10);
      long timeGroup = (long)visualAge / 2L;

      for (int i = 0; i < arcs; i++) {
         long seed = beam.id.getLeastSignificantBits() ^ (long)branchIndex * 73428767L ^ (long)i * 91815541L ^ timeGroup * 31L;
         RandomSource random = RandomSource.create(seed);
         double angle0 = random.nextDouble() * Math.PI * 2.0;
         double angle1 = angle0 + (random.nextDouble() - 0.5) * 1.4;
         double radius0 = (double)thickness * (0.62 + random.nextDouble() * 0.72);
         double radius1 = (double)thickness * (0.62 + random.nextDouble() * 0.72);
         Vec3 offset0 = u.scale(Math.cos(angle0) * radius0).add(v.scale(Math.sin(angle0) * radius0));
         Vec3 offset1 = u.scale(Math.cos(angle1) * radius1).add(v.scale(Math.sin(angle1) * radius1));
         double t0 = 0.04 + random.nextDouble() * 0.12;
         double t1 = 0.84 + random.nextDouble() * 0.12;
         Vec3 start = dir.scale((double)length * t0).add(offset0);
         Vec3 end = dir.scale((double)length * t1).add(offset1);
         ProceduralLightningRenderer.drawLayeredBolt(
            vc,
            mat,
            Vec3.ZERO,
            start,
            end,
            Mth.clamp((int)(length * 0.45F), 6, 22),
            (double)thickness * 0.65,
            Math.max(0.025, (double)thickness * 0.045),
            2,
            seed,
            255,
            255,
            255,
            scaledAlpha(225, alphaMul)
         );
      }
   }

   private static void renderImpactTipLightning(
      Matrix4f mat, VertexConsumer vc, Vec3 impactLocal, float thickness, DeathBeamClient.ClientBeam beam, float visualAge, float alphaMul
   ) {
      float radius = Math.max(0.75F, thickness * 1.85F);
      int arcs = Mth.clamp((int)Math.ceil((double)(radius * 5.0F)), 6, 18);
      long timeGroup = (long)visualAge;

      for (int i = 0; i < arcs; i++) {
         long seed = beam.id.getMostSignificantBits() ^ beam.id.getLeastSignificantBits() ^ (long)i * 73428767L ^ timeGroup * 91815541L;
         RandomSource random = RandomSource.create(seed);
         Vec3 a = impactLocal.add(randomPointInSphere(random, (double)radius));
         Vec3 b = impactLocal.add(randomPointInSphere(random, (double)(radius * 1.15F)));
         ProceduralLightningRenderer.drawLayeredBolt(
            vc,
            mat,
            Vec3.ZERO,
            a,
            b,
            4 + random.nextInt(5),
            (double)radius * 0.3,
            Math.max(0.04, (double)thickness * 0.075),
            3,
            seed,
            255,
            255,
            255,
            scaledAlpha(255, alphaMul)
         );
      }
   }

   private static Vec3 randomPointInSphere(RandomSource random, double radius) {
      double x;
      double y;
      double z;
      do {
         x = random.nextDouble() * 2.0 - 1.0;
         y = random.nextDouble() * 2.0 - 1.0;
         z = random.nextDouble() * 2.0 - 1.0;
      } while (x * x + y * y + z * z > 1.0);

      return new Vec3(x * radius, y * radius, z * radius);
   }

   private static float currentIntroProgress(DeathBeamClient.ClientBeam beam, float visualAge) {
      return beam.introTicks <= 0 ? 1.0F : Mth.clamp((visualAge + 1.0F) / (float)beam.introTicks, 0.0F, 1.0F);
   }

   private static float currentFadeAlpha(DeathBeamClient.ClientBeam beam, float visualAge) {
      if (beam.fadeTicks <= 0) {
         return 1.0F;
      } else {
         int fadeStart = Math.max(0, beam.durationTicks - beam.fadeTicks);
         if (visualAge < (float)fadeStart) {
            return 1.0F;
         } else {
            float t = (visualAge - (float)fadeStart + 1.0F) / (float)beam.fadeTicks;
            return Mth.clamp(1.0F - t, 0.0F, 1.0F);
         }
      }
   }

   private static int scaledAlpha(int alpha, float alphaMul) {
      return Mth.clamp(Math.round((float)alpha * alphaMul), 0, 255);
   }

   private static void addDoubleSidedQuad(
      VertexConsumer vc,
      Matrix4f mat,
      float x1,
      float y1,
      float z1,
      float x2,
      float y2,
      float z2,
      float x3,
      float y3,
      float z3,
      float x4,
      float y4,
      float z4,
      int r,
      int g,
      int b,
      int a
   ) {
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x4, y4, z4).color(r, g, b, a).endVertex();
      vc.vertex(mat, x3, y3, z3).color(r, g, b, a).endVertex();
      vc.vertex(mat, x2, y2, z2).color(r, g, b, a).endVertex();
      vc.vertex(mat, x1, y1, z1).color(r, g, b, a).endVertex();
   }

   private static void updateLoopSounds(Minecraft mc) {
      if (mc.level != null) {
         ResourceLocation currentDim = mc.level.dimension().location();

         for (DeathBeamClient.ClientBeam beam : ACTIVE.values()) {
            boolean shouldPlay = beam.impactActive && beam.dimensionId != null && beam.dimensionId.equals(currentDim) && beam.ageTicks < beam.durationTicks;
            if (shouldPlay) {
               startLoopSoundIfNeeded(mc, beam);
            } else {
               stopLoopSound(beam);
            }
         }
      }
   }

   private static void startLoopSoundIfNeeded(Minecraft mc, DeathBeamClient.ClientBeam beam) {
      if (beam.loopSound == null || beam.loopSound.isStopped()) {
         SoundEvent sound = (SoundEvent)ForgeRegistries.SOUND_EVENTS.getValue(BEAM_LOOP_SOUND_ID);
         if (sound != null) {
            beam.loopSound = new DeathBeamClient.BeamLoopSound(sound, beam);
            mc.getSoundManager().play(beam.loopSound);
         }
      }
   }

   private static void stopLoopSound(DeathBeamClient.ClientBeam beam) {
      if (beam.loopSound != null && !beam.loopSound.isStopped()) {
         beam.loopSound.requestStop();
      }

      beam.loopSound = null;
   }

   static {
      for (int lat = 0; lat <= 14; lat++) {
         float v = (float)lat / 14.0F;
         float phi = (float) Math.PI * v - (float) (Math.PI / 2);
         float cosPhi = Mth.cos(phi);
         float sinPhi = Mth.sin(phi);

         for (int lon = 0; lon <= 24; lon++) {
            float u = (float)lon / 24.0F;
            float theta = (float) (Math.PI * 2) * u;
            SPHERE_X[lat][lon] = cosPhi * Mth.cos(theta);
            SPHERE_Y[lat][lon] = sinPhi;
            SPHERE_Z[lat][lon] = cosPhi * Mth.sin(theta);
         }
      }

      for (int i = 0; i <= 18; i++) {
         float angle = (float) (Math.PI * 2) * (float)i / 18.0F;
         CIRCLE_COS[i] = Mth.cos(angle);
         CIRCLE_SIN[i] = Mth.sin(angle);
      }
   }

   private static final class BeamLoopSound extends AbstractTickableSoundInstance {
      private final DeathBeamClient.ClientBeam beam;

      private BeamLoopSound(SoundEvent sound, DeathBeamClient.ClientBeam beam) {
         super(sound, SoundSource.HOSTILE, RandomSource.create());
         this.beam = beam;
         this.looping = true;
         this.delay = 0;
         this.volume = 9.0F;
         this.pitch = 1.0F;
         this.relative = false;
         this.x = beam.impactX;
         this.y = beam.impactY;
         this.z = beam.impactZ;
      }

      public void requestStop() {
         this.stop();
      }

      public void tick() {
         if (this.beam != null && this.beam.impactActive && this.beam.ageTicks < this.beam.durationTicks) {
            this.x = this.beam.impactX;
            this.y = this.beam.impactY;
            this.z = this.beam.impactZ;
            this.volume = 3.0F;
            this.pitch = 1.0F;
         } else {
            this.stop();
         }
      }
   }

   private static class ClientBeam {
      final UUID id;
      ResourceLocation dimensionId = null;
      double originX;
      double originY;
      double originZ;
      double dirX;
      double dirY;
      double dirZ;
      double axisX;
      double axisY;
      double axisZ;
      int durationTicks;
      int introTicks;
      int fadeTicks;
      int ageTicks;
      double beamThickness;
      double maxRange;
      int branches;
      int lastSeenTick;
      boolean impactActive;
      double impactX;
      double impactY;
      double impactZ;
      DeathBeamClient.BeamLoopSound loopSound;

      ClientBeam(UUID id) {
         this.id = id;
      }
   }
}
