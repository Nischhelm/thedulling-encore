package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedulling.block.AbstractFanBlock;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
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
public final class FanWindRenderer {
   private static final double TWO_PI = Math.PI * 2;
   private static final int SCAN_RADIUS = 16;
   private static final int SCAN_INTERVAL = 10;
   private static final int MAX_ACTIVE_FANS = 48;
   private static final int MAX_RIBBONS = 140;
   private static final int RED = 190;
   private static final int GREEN = 195;
   private static final int BLUE = 198;
   private static final RandomSource RANDOM = RandomSource.create();
   private static final List<BlockPos> ACTIVE_FANS = new ArrayList<>();
   private static final List<FanWindRenderer.FanRibbon> RIBBONS = new ArrayList<>();
   private static int scanDelay = 0;
   private static final RenderType FAN_WIND_RENDER_TYPE = RenderType.create(
      "thedulling_fan_wind",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      512,
      false,
      true,
      CompositeState.builder()
         .setShaderState(RenderStateShardAccessor.thedulling$positionColorShader())
         .setTransparencyState(RenderStateShardAccessor.thedulling$translucentTransparency())
         .setCullState(RenderStateShardAccessor.thedulling$noCull())
         .setWriteMaskState(RenderStateShardAccessor.thedulling$colorDepthWrite())
         .createCompositeState(false)
   );

   private FanWindRenderer() {
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         LocalPlayer player = minecraft.player;
         if (level != null && player != null) {
            Iterator<FanWindRenderer.FanRibbon> iterator = RIBBONS.iterator();

            while (iterator.hasNext()) {
               FanWindRenderer.FanRibbon ribbon = iterator.next();
               ribbon.age++;
               if (ribbon.age >= ribbon.lifetime) {
                  iterator.remove();
               }
            }

            if (scanDelay > 0) {
               scanDelay--;
            } else {
               scanDelay = 10;
               scanActiveFans(level, player);
            }

            if (!ACTIVE_FANS.isEmpty() && RIBBONS.size() < 140) {
               int spawnBudget = Math.min(10, 140 - RIBBONS.size());

               for (int i = 0; i < spawnBudget && !ACTIVE_FANS.isEmpty(); i++) {
                  BlockPos pos = ACTIVE_FANS.get(RANDOM.nextInt(ACTIVE_FANS.size()));
                  BlockState state = level.getBlockState(pos);
                  Block power = state.getBlock();
                  if (power instanceof AbstractFanBlock) {
                     AbstractFanBlock fanBlock = (AbstractFanBlock)power;
                     int powerx = level.getBestNeighborSignal(pos);
                     if (powerx > 0 && RANDOM.nextInt(16) <= powerx + 2) {
                        FanWindRenderer.FanRibbon ribbon = createRibbon(level, player, pos, state, fanBlock, powerx);
                        if (ribbon != null) {
                           RIBBONS.add(ribbon);
                        }
                     }
                  }
               }
            }
         } else {
            ACTIVE_FANS.clear();
            RIBBONS.clear();
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         LocalPlayer player = minecraft.player;
         if (level != null && player != null && !RIBBONS.isEmpty()) {
            Vec3 cameraPos = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            Matrix4f matrix = poseStack.last().pose();
            BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(FAN_WIND_RENDER_TYPE);
            float partialTick = event.getPartialTick();

            for (FanWindRenderer.FanRibbon ribbon : RIBBONS) {
               drawRibbon(level, player, consumer, matrix, cameraPos, ribbon, partialTick);
            }

            bufferSource.endBatch(FAN_WIND_RENDER_TYPE);
         }
      }
   }

   private static void scanActiveFans(ClientLevel level, LocalPlayer player) {
      ACTIVE_FANS.clear();
      BlockPos center = player.blockPosition();
      BlockPos min = center.offset(-16, -16, -16);
      BlockPos max = center.offset(16, 16, 16);

      for (BlockPos scanPos : BlockPos.betweenClosed(min, max)) {
         if (ACTIVE_FANS.size() >= 48) {
            return;
         }

         BlockState state = level.getBlockState(scanPos);
         if (state.getBlock() instanceof AbstractFanBlock && level.getBestNeighborSignal(scanPos) > 0) {
            ACTIVE_FANS.add(scanPos.immutable());
         }
      }
   }

   private static FanWindRenderer.FanRibbon createRibbon(
      ClientLevel level, LocalPlayer player, BlockPos pos, BlockState state, AbstractFanBlock fanBlock, int power
   ) {
      Direction facing = (Direction)state.getValue(AbstractFanBlock.FACING);
      Vec3 facingVector = Vec3.atLowerCornerOf(facing.getNormal()).normalize();
      Vec3 fanCenter = Vec3.atCenterOf(pos);
      Vec3 faceCenter = fanCenter.add(facingVector.scale(0.58));
      double visibleRange = getVisibleRange(level, player, faceCenter, facingVector, power);
      if (visibleRange < 0.55) {
         return null;
      } else {
         Vec3[] basis = makeBasis(facingVector);
         Vec3 sideA = basis[0];
         Vec3 sideB = basis[1];
         boolean vacuum = fanBlock.isVacuumFan();
         double powerFactor = (double)power / 15.0;
         double spread = vacuum ? 0.42 : 0.34;
         double sideOffsetA = randomRange(-spread, spread);
         double sideOffsetB = randomRange(-spread, spread);
         Vec3 offset = sideA.scale(sideOffsetA).add(sideB.scale(sideOffsetB));
         double startDistance = randomRange(0.1, 0.38);
         double maxLength = Math.max(0.35, visibleRange - startDistance);
         Vec3 start;
         Vec3 direction;
         double length;
         if (vacuum) {
            double minLength = Mth.clamp(visibleRange * 0.45, 0.55, maxLength);
            double preferredMax = Mth.clamp(visibleRange * 0.92, minLength, maxLength);
            length = randomRange(minLength, preferredMax);
            start = faceCenter.add(facingVector.scale(startDistance + length)).add(offset);
            direction = facingVector.scale(-1.0);
         } else {
            double minLength = Mth.clamp(visibleRange * 0.58, 0.65, maxLength);
            double preferredMax = Mth.clamp(visibleRange * 0.98, minLength, maxLength);
            length = randomRange(minLength, preferredMax);
            start = faceCenter.add(facingVector.scale(startDistance)).add(offset);
            direction = facingVector;
         }

         if (length < 0.35) {
            return null;
         } else {
            int lifetime = randomInt((int)Mth.lerp(powerFactor, 22.0, 13.0), (int)Mth.lerp(powerFactor, 32.0, 21.0));
            double width;
            if (vacuum) {
               width = randomRange(0.065, 0.13 + powerFactor * 0.075);
            } else {
               width = randomRange(0.035, 0.065 + powerFactor * 0.035);
            }

            int alpha = randomInt((int)Mth.lerp(powerFactor, 30.0, 54.0), (int)Mth.lerp(powerFactor, 54.0, 88.0));
            double wobble = randomRange(0.02, 0.055 + powerFactor * 0.04);
            double wobblePhase = RANDOM.nextDouble() * (Math.PI * 2);
            double roll = randomRange(-0.55, 0.55);
            return new FanWindRenderer.FanRibbon(start, direction, length, lifetime, width, alpha, wobble, wobblePhase, roll);
         }
      }
   }

   private static double getVisibleRange(ClientLevel level, LocalPlayer player, Vec3 faceCenter, Vec3 facingVector, int power) {
      double range = (double)Mth.clamp(power, 1, 15);
      Vec3 end = faceCenter.add(facingVector.scale(range));
      BlockHitResult hit = level.clip(new ClipContext(faceCenter, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, Fluid.NONE, player));
      return hit.getType() == Type.MISS ? range : Math.max(0.0, faceCenter.distanceTo(hit.getLocation()) - 0.08);
   }

   private static void drawRibbon(
      ClientLevel level, LocalPlayer player, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, FanWindRenderer.FanRibbon ribbon, float partialTick
   ) {
      double life = Mth.clamp((double)((float)ribbon.age + partialTick) / (double)ribbon.lifetime, 0.0, 1.0);
      double growPortion = 0.38;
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
         int segments = 10;
         Vec3[] left = new Vec3[segments + 1];
         Vec3[] right = new Vec3[segments + 1];
         int[] alpha = new int[segments + 1];

         for (int i = 0; i <= segments; i++) {
            double localT = (double)i / (double)segments;
            double pathT = Mth.lerp(localT, visibleStart, visibleEnd);
            Vec3 center = samplePath(ribbon, pathT);
            Vec3 tangent = ribbon.direction;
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
            double subtlePulse = 0.86 + 0.14 * Math.sin((double)((float)ribbon.age + partialTick) * 0.3 + ribbon.wobblePhase);
            double width = ribbon.width * roundedTip * subtlePulse;
            Vec3 offset = side.scale(width * 0.5);
            left[i] = center.add(offset);
            right[i] = center.subtract(offset);
            double distanceToPlayer = center.distanceTo(player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0));
            double distanceFade = Mth.clamp((18.0 - distanceToPlayer) / 14.0, 0.12, 1.0);
            alpha[i] = Mth.clamp((int)Math.round((double)ribbon.alpha * roundedTip * distanceFade), 0, 255);
         }

         for (int i = 0; i < segments; i++) {
            if (alpha[i] > 0 || alpha[i + 1] > 0) {
               addVertex(level, consumer, matrix, cameraPos, left[i], alpha[i]);
               addVertex(level, consumer, matrix, cameraPos, left[i + 1], alpha[i + 1]);
               addVertex(level, consumer, matrix, cameraPos, right[i + 1], alpha[i + 1]);
               addVertex(level, consumer, matrix, cameraPos, right[i], alpha[i]);
            }
         }
      }
   }

   private static Vec3 samplePath(FanWindRenderer.FanRibbon ribbon, double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      Vec3 base = ribbon.start.add(ribbon.direction.scale(ribbon.length * t));
      return applyWobble(ribbon, base, t);
   }

   private static Vec3 applyWobble(FanWindRenderer.FanRibbon ribbon, Vec3 base, double t) {
      Vec3 side = ribbon.direction.cross(new Vec3(0.0, 1.0, 0.0));
      if (side.lengthSqr() < 1.0E-5) {
         side = new Vec3(1.0, 0.0, 0.0);
      } else {
         side = side.normalize();
      }

      Vec3 upish = side.cross(ribbon.direction);
      if (upish.lengthSqr() < 1.0E-5) {
         upish = new Vec3(0.0, 1.0, 0.0);
      } else {
         upish = upish.normalize();
      }

      double wave = Math.sin(t * Math.PI * 2.0 + ribbon.wobblePhase) * ribbon.wobble;
      double secondWave = Math.sin(t * Math.PI * 3.0 + ribbon.wobblePhase * 0.7) * ribbon.wobble * 0.45;
      return base.add(side.scale(wave)).add(upish.scale(secondWave));
   }

   private static Vec3[] makeBasis(Vec3 direction) {
      Vec3 sideA = direction.cross(new Vec3(0.0, 1.0, 0.0));
      if (sideA.lengthSqr() < 1.0E-5) {
         sideA = direction.cross(new Vec3(1.0, 0.0, 0.0));
      }

      sideA = sideA.normalize();
      Vec3 sideB = sideA.cross(direction);
      if (sideB.lengthSqr() < 1.0E-5) {
         sideB = new Vec3(0.0, 1.0, 0.0);
      } else {
         sideB = sideB.normalize();
      }

      return new Vec3[]{sideA, sideB};
   }

   private static void addVertex(ClientLevel level, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 worldPos, int alpha) {
      int rawBrightness = Mth.clamp(level.getRawBrightness(BlockPos.containing(worldPos), 0), 0, 15);
      float lightScale = 0.38F + 0.62F * ((float)rawBrightness / 15.0F);
      int red = Mth.clamp((int)(190.0F * lightScale), 0, 255);
      int green = Mth.clamp((int)(195.0F * lightScale), 0, 255);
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

   private static final class FanRibbon {
      private final Vec3 start;
      private final Vec3 direction;
      private final double length;
      private final int lifetime;
      private final double width;
      private final int alpha;
      private final double wobble;
      private final double wobblePhase;
      private final double roll;
      private int age = 0;

      private FanRibbon(Vec3 start, Vec3 direction, double length, int lifetime, double width, int alpha, double wobble, double wobblePhase, double roll) {
         this.start = start;
         this.direction = direction.normalize();
         this.length = length;
         this.lifetime = lifetime;
         this.width = width;
         this.alpha = alpha;
         this.wobble = wobble;
         this.wobblePhase = wobblePhase;
         this.roll = roll;
      }
   }
}
