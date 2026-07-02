package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import net.mcreator.thedulling.entity.DarkEnergyProjectileEntity;
import net.mcreator.thedulling.world.DarkEnergyAttackManager;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.RenderStateShard.CullStateShard;
import net.minecraft.client.renderer.RenderStateShard.DepthTestStateShard;
import net.minecraft.client.renderer.RenderStateShard.ShaderStateShard;
import net.minecraft.client.renderer.RenderStateShard.TransparencyStateShard;
import net.minecraft.client.renderer.RenderStateShard.WriteMaskStateShard;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

public class DarkEnergyProjectileRenderer extends EntityRenderer<DarkEnergyProjectileEntity> {
   private static final int LENGTH_SEGMENTS = 20;
   private static final int RADIAL_SEGMENTS = 16;
   private static final float[] CIRCLE_COS = new float[17];
   private static final float[] CIRCLE_SIN = new float[17];
   private static final RenderType DARK_ENERGY_PROJECTILE_RENDER = RenderType.create(
      "thedulling:dark_energy_projectile",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      512,
      false,
      true,
      CompositeState.builder()
         .setShaderState(new ShaderStateShard(GameRenderer::getPositionColorShader))
         .setTransparencyState(new TransparencyStateShard("dark_energy_projectile_transparency", () -> {
            RenderSystem.enableBlend();
            RenderSystem.defaultBlendFunc();
         }, () -> RenderSystem.disableBlend()))
         .setCullState(new CullStateShard(false))
         .setDepthTestState(new DepthTestStateShard("lequal", 515))
         .setWriteMaskState(new WriteMaskStateShard(true, false))
         .createCompositeState(false)
   );

   public DarkEnergyProjectileRenderer(Context context) {
      super(context);
   }

   public void render(DarkEnergyProjectileEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
      Vec3 motion = entity.getDeltaMovement();
      Vec3 forward = DarkEnergyAttackManager.normalizeOr(motion, new Vec3(0.0, 0.0, 1.0));
      Vec3 right = DarkEnergyAttackManager.safePerpendicular(forward);
      Vec3 up = DarkEnergyAttackManager.normalizeOr(forward.cross(right), new Vec3(0.0, 1.0, 0.0));
      float pulse = 1.0F + 0.06F * Mth.sin(((float)entity.tickCount + partialTick) * 2.6F);
      poseStack.pushPose();
      Matrix4f mat = poseStack.last().pose();
      VertexConsumer vc = buffer.getBuffer(DARK_ENERGY_PROJECTILE_RENDER);
      renderFootballShell(mat, vc, forward, right, up, 0.58F * pulse, 0.24F * pulse, 170, 40, 255, 54);
      renderFootballShell(mat, vc, forward, right, up, 0.46F * pulse, 0.19F * pulse, 125, 0, 215, 106);
      renderFootballShell(mat, vc, forward, right, up, 0.34F * pulse, 0.14F * pulse, 0, 0, 0, 176);
      renderFootballShell(mat, vc, forward, right, up, 0.22F * pulse, 0.1F * pulse, 0, 0, 0, 238);
      poseStack.popPose();
      super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
   }

   private static void renderFootballShell(
      Matrix4f mat, VertexConsumer vc, Vec3 forward, Vec3 right, Vec3 up, float halfLength, float maxRadius, int r, int g, int b, int a
   ) {
      for (int i = 0; i < 20; i++) {
         float s0 = -1.0F + 2.0F * (float)i / 20.0F;
         float s1 = -1.0F + 2.0F * (float)(i + 1) / 20.0F;
         float z0 = halfLength * s0;
         float z1 = halfLength * s1;
         float rad0 = maxRadius * footballRadiusEnvelope(s0);
         float rad1 = maxRadius * footballRadiusEnvelope(s1);
         Vec3 c0 = forward.scale((double)z0);
         Vec3 c1 = forward.scale((double)z1);

         for (int j = 0; j < 16; j++) {
            float cos1 = CIRCLE_COS[j];
            float sin1 = CIRCLE_SIN[j];
            float cos2 = CIRCLE_COS[j + 1];
            float sin2 = CIRCLE_SIN[j + 1];
            Vec3 p1 = c0.add(right.scale((double)(rad0 * cos1))).add(up.scale((double)(rad0 * sin1)));
            Vec3 p2 = c0.add(right.scale((double)(rad0 * cos2))).add(up.scale((double)(rad0 * sin2)));
            Vec3 p3 = c1.add(right.scale((double)(rad1 * cos2))).add(up.scale((double)(rad1 * sin2)));
            Vec3 p4 = c1.add(right.scale((double)(rad1 * cos1))).add(up.scale((double)(rad1 * sin1)));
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

   private static float footballRadiusEnvelope(float s) {
      float t = 1.0F - Math.abs(s);
      return Mth.clamp((float)Math.pow((double)t, 0.72), 0.0F, 1.0F);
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

   public ResourceLocation getTextureLocation(DarkEnergyProjectileEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/particle/empty.png");
   }

   static {
      for (int i = 0; i <= 16; i++) {
         float angle = (float) (Math.PI * 2) * (float)i / 16.0F;
         CIRCLE_COS[i] = Mth.cos(angle);
         CIRCLE_SIN[i] = Mth.sin(angle);
      }
   }
}
