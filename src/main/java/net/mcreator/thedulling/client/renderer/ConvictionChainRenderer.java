package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.PoseStack.Pose;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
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
import org.joml.Matrix3f;
import org.joml.Matrix4f;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class ConvictionChainRenderer {
   private static final ResourceLocation TEX_CHAIN = ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/stainchain3.png");
   private static final float HALF_WIDTH = 0.25F;
   private static final Map<Integer, ConvictionChainRenderer.ClientBindState> ACTIVE_BINDS = new HashMap<>();

   private ConvictionChainRenderer() {
   }

   public static void startBind(int targetEntityId, String dimensionId, int durationTicks, boolean wasAirborne, List<Vec3> anchors) {
      ACTIVE_BINDS.put(targetEntityId, new ConvictionChainRenderer.ClientBindState(targetEntityId, dimensionId, durationTicks, wasAirborne, anchors));
   }

   public static void stopBind(int targetEntityId) {
      ACTIVE_BINDS.remove(targetEntityId);
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END && !ACTIVE_BINDS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         if (mc.level == null) {
            ACTIVE_BINDS.clear();
         } else {
            Iterator<Entry<Integer, ConvictionChainRenderer.ClientBindState>> it = ACTIVE_BINDS.entrySet().iterator();

            while (it.hasNext()) {
               ConvictionChainRenderer.ClientBindState state = it.next().getValue();
               state.ageTicks++;
               if (state.ageTicks >= state.durationTicks + 10) {
                  it.remove();
               } else {
                  Entity e = mc.level.getEntity(state.targetEntityId);
                  if (e instanceof LivingEntity) {
                     LivingEntity living = (LivingEntity)e;
                     if (living.isAlive() && !living.isRemoved()) {
                        continue;
                     }
                  }

                  it.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS && !ACTIVE_BINDS.isEmpty()) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            String currentDim = level.dimension().location().toString();
            Vec3 cameraPos = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            BufferSource bufferSource = mc.renderBuffers().bufferSource();
            VertexConsumer vcChain = bufferSource.getBuffer(RenderType.entityCutoutNoCull(TEX_CHAIN));

            for (ConvictionChainRenderer.ClientBindState state : ACTIVE_BINDS.values()) {
               if (state.dimensionId.equals(currentDim)) {
                  Entity e = level.getEntity(state.targetEntityId);
                  if (e instanceof LivingEntity) {
                     LivingEntity target = (LivingEntity)e;
                     Vec3 chest = lerpChest(target, event.getPartialTick()).subtract(cameraPos);
                     int packedLight = LevelRenderer.getLightColor(
                        level, BlockPos.containing(target.getX(), target.getY() + (double)target.getBbHeight() * 0.75, target.getZ())
                     );

                     for (Vec3 anchorWorld : state.anchors) {
                        Vec3 anchor = anchorWorld.subtract(cameraPos);
                        renderChainBetween(poseStack, vcChain, anchor, chest, packedLight);
                     }
                  }
               }
            }

            bufferSource.endBatch(RenderType.entityCutoutNoCull(TEX_CHAIN));
         }
      }
   }

   private static void renderChainBetween(PoseStack poseStack, VertexConsumer vcChain, Vec3 start, Vec3 end, int packedLight) {
      Vec3 axis = end.subtract(start);
      double length = axis.length();
      if (!(length < 0.01)) {
         Vec3 dir = axis.normalize();
         Vec3 upGuess = new Vec3(0.0, 1.0, 0.0);
         if (Math.abs(dir.dot(upGuess)) > 0.98) {
            upGuess = new Vec3(1.0, 0.0, 0.0);
         }

         Vec3 p1 = dir.cross(upGuess).normalize();
         Vec3 p2 = dir.cross(p1).normalize();
         double roll = Math.toRadians(45.0);
         double c = Math.cos(roll);
         double s = Math.sin(roll);
         Vec3 rp1 = p1.scale(c).add(p2.scale(-s));
         Vec3 rp2 = p1.scale(s).add(p2.scale(c));
         p1 = rp1;
         p2 = rp2;
         Pose pose = poseStack.last();
         Matrix4f mat = pose.pose();
         Matrix3f nmat = pose.normal();
         double segLen = 1.0;
         int segCount = Mth.ceil((float)(length / segLen));

         for (int i = 0; i < segCount; i++) {
            double a = (double)i * segLen;
            double b = Math.min(length, (double)(i + 1) * segLen);
            Vec3 s0 = start.add(dir.scale(a));
            Vec3 s1 = start.add(dir.scale(b));
            renderSegment(vcChain, mat, nmat, s0, s1, p1, 0.25F, packedLight);
            renderSegment(vcChain, mat, nmat, s0, s1, p2, 0.25F, packedLight);
         }
      }
   }

   private static Vec3 lerpChest(LivingEntity e, float pt) {
      double x = Mth.lerp((double)pt, e.xOld, e.getX());
      double y = Mth.lerp((double)pt, e.yOld, e.getY()) + (double)e.getBbHeight() * 0.75;
      double z = Mth.lerp((double)pt, e.zOld, e.getZ());
      return new Vec3(x, y, z);
   }

   private static void renderSegment(VertexConsumer vc, Matrix4f mat, Matrix3f nmat, Vec3 a, Vec3 b, Vec3 offsetVec, float halfWidth, int light) {
      Vec3 off = offsetVec.scale((double)halfWidth);
      Vec3 v0 = a.add(off);
      Vec3 v1 = a.subtract(off);
      Vec3 v2 = b.subtract(off);
      Vec3 v3 = b.add(off);
      Vec3 edge1 = v3.subtract(v0);
      Vec3 edge2 = v1.subtract(v0);
      Vec3 n = edge1.cross(edge2).normalize();
      putVertex(vc, mat, nmat, v0, 0.0F, 0.0F, n, light);
      putVertex(vc, mat, nmat, v1, 0.0F, 1.0F, n, light);
      putVertex(vc, mat, nmat, v2, 1.0F, 1.0F, n, light);
      putVertex(vc, mat, nmat, v3, 1.0F, 0.0F, n, light);
   }

   private static void putVertex(VertexConsumer vc, Matrix4f mat, Matrix3f nmat, Vec3 pos, float u, float v, Vec3 normal, int light) {
      vc.vertex(mat, (float)pos.x, (float)pos.y, (float)pos.z)
         .color(255, 255, 255, 255)
         .uv(u, v)
         .overlayCoords(OverlayTexture.NO_OVERLAY)
         .uv2(light)
         .normal(nmat, (float)normal.x, (float)normal.y, (float)normal.z)
         .endVertex();
   }

   private static final class ClientBindState {
      private final int targetEntityId;
      private final String dimensionId;
      private final int durationTicks;
      private final boolean wasAirborne;
      private final List<Vec3> anchors;
      private int ageTicks;

      private ClientBindState(int targetEntityId, String dimensionId, int durationTicks, boolean wasAirborne, List<Vec3> anchors) {
         this.targetEntityId = targetEntityId;
         this.dimensionId = dimensionId;
         this.durationTicks = durationTicks;
         this.wasAirborne = wasAirborne;
         this.anchors = anchors;
         this.ageTicks = 0;
      }
   }
}
