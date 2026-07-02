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
import net.mcreator.thedulling.network.DarkEnergyAttackPackets;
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
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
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
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   bus = Bus.FORGE,
   value = {Dist.CLIENT}
)
public class DarkEnergyAttackClient {
   private static final Map<UUID, DarkEnergyAttackClient.ClientOrb> ACTIVE = new LinkedHashMap<>();
   private static int clientTick = 0;
   private static final int SPHERE_LAT_SEGMENTS = 14;
   private static final int SPHERE_LON_SEGMENTS = 24;
   private static final float[][] SPHERE_X = new float[15][25];
   private static final float[][] SPHERE_Y = new float[15][25];
   private static final float[][] SPHERE_Z = new float[15][25];
   private static final RenderType DARK_ENERGY_RENDER = RenderType.create(
      "thedulling:dark_energy_sphere",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      512,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
         .setTransparencyState(new TransparencyStateShard("dark_energy_transparency", () -> {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
         }, () -> RenderSystem.disableBlend()))
         .setCullState(new CullStateShard(false))
         .setDepthTestState(new DepthTestStateShard("lequal", 515))
         .setWriteMaskState(new WriteMaskStateShard(true, false))
         .createCompositeState(false)
   );

   public static void handleSync(DarkEnergyAttackPackets.SyncMessage msg) {
      DarkEnergyAttackClient.ClientOrb orb = ACTIVE.get(msg.id);
      if (orb == null) {
         orb = new DarkEnergyAttackClient.ClientOrb(msg.id);
         ACTIVE.put(msg.id, orb);
      }

      orb.dimensionId = msg.dimensionId;
      orb.originX = msg.originX;
      orb.originY = msg.originY;
      orb.originZ = msg.originZ;
      orb.ageTicks = msg.ageTicks;
      orb.introTicks = msg.introTicks;
      orb.firingTicks = msg.firingTicks;
      orb.outroTicks = msg.outroTicks;
      orb.sphereRadius = msg.sphereRadius;
      orb.lastSeenTick = clientTick;
   }

   public static void handleRemove(DarkEnergyAttackPackets.RemoveMessage msg) {
      ACTIVE.remove(msg.id);
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         clientTick++;
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE.clear();
         } else {
            Iterator<DarkEnergyAttackClient.ClientOrb> it = ACTIVE.values().iterator();

            while (it.hasNext()) {
               DarkEnergyAttackClient.ClientOrb orb = it.next();
               if (clientTick - orb.lastSeenTick > 6 || orb.ageTicks >= orb.introTicks + orb.firingTicks + orb.outroTicks) {
                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onLogout(LoggingOut event) {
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
            VertexConsumer vc = bufferSource.getBuffer(DARK_ENERGY_RENDER);

            for (DarkEnergyAttackClient.ClientOrb orb : ACTIVE.values()) {
               if (currentDim.equals(orb.dimensionId)) {
                  renderOrb(poseStack, vc, orb, cam, partialTick);
               }
            }

            bufferSource.endBatch();
         }
      }
   }

   private static void renderOrb(PoseStack poseStack, VertexConsumer vc, DarkEnergyAttackClient.ClientOrb orb, Vec3 cam, float partialTick) {
      float visualAge = (float)orb.ageTicks + partialTick;
      float alphaMul = currentAlpha(orb, visualAge);
      if (!(alphaMul <= 0.001F)) {
         float pulse = 1.0F + 0.1F * Mth.sin(visualAge * 2.2F);
         float radius = (float)orb.sphereRadius * pulse;
         poseStack.pushPose();
         poseStack.translate(orb.originX - cam.x, orb.originY - cam.y, orb.originZ - cam.z);
         Matrix4f mat = poseStack.last().pose();
         renderSphereShell(mat, vc, radius, 175, 40, 255, scaledAlpha(52, alphaMul));
         renderSphereShell(mat, vc, radius * 0.8F, 130, 0, 215, scaledAlpha(96, alphaMul));
         renderSphereShell(mat, vc, radius * 0.56F, 0, 0, 0, scaledAlpha(170, alphaMul));
         renderSphereShell(mat, vc, radius * 0.34F, 0, 0, 0, scaledAlpha(238, alphaMul));
         poseStack.popPose();
      }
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

   private static float currentAlpha(DarkEnergyAttackClient.ClientOrb orb, float visualAge) {
      if (visualAge < (float)orb.introTicks) {
         return orb.introTicks <= 0 ? 1.0F : Mth.clamp((visualAge + 1.0F) / (float)orb.introTicks, 0.0F, 1.0F);
      } else {
         int outroStart = orb.introTicks + orb.firingTicks;
         if (visualAge >= (float)outroStart) {
            if (orb.outroTicks <= 0) {
               return 0.0F;
            } else {
               float t = (visualAge - (float)outroStart + 1.0F) / (float)orb.outroTicks;
               return Mth.clamp(1.0F - t, 0.0F, 1.0F);
            }
         } else {
            return 1.0F;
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
   }

   private static class ClientOrb {
      final UUID id;
      ResourceLocation dimensionId;
      double originX;
      double originY;
      double originZ;
      int ageTicks;
      int introTicks;
      int firingTicks;
      int outroTicks;
      double sphereRadius;
      int lastSeenTick;

      ClientOrb(UUID id) {
         this.id = id;
      }
   }
}
