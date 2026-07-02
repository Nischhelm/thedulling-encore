package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.level.biome.Biome;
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
public final class WindRibbonRenderer {
   private static final double TWO_PI = Math.PI * 2;
   private static final int MIN_DIRECTION_CHANGE_TICKS = 1800;
   private static final int MAX_DIRECTION_CHANGE_TICKS = 3600;
   private static final int MAX_RIBBONS = 52;
   private static final int SPAWN_ATTEMPTS = 16;
   private static final double MIN_SPAWN_DISTANCE = 8.0;
   private static final double MAX_SPAWN_DISTANCE = 16.0;
   private static final double MIN_RIBBON_LENGTH_AFTER_PLAYER = 4.0;
   private static final double MAX_RIBBON_LENGTH_AFTER_PLAYER = 8.0;
   private static final int MIN_LIFETIME = 24;
   private static final int MAX_LIFETIME = 32;
   private static final int MIN_SPAWN_DELAY = 4;
   private static final int MAX_SPAWN_DELAY = 8;
   private static final double SURFACE_REJECT_DISTANCE = 1.0;
   private static final double DEFLECT_LENGTH_MIN = 1.2;
   private static final double DEFLECT_LENGTH_MAX = 2.8;
   private static final int RED = 190;
   private static final int GREEN = 195;
   private static final int BLUE = 198;
   private static final TagKey<Biome> WINDY_BIOMES = TagKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("thedulling", "windy_biome"));
   private static final RandomSource RANDOM = RandomSource.create();
   private static final List<WindRibbonRenderer.WindRibbon> RIBBONS = new ArrayList<>();
   private static Vec3 windDirection = new Vec3(1.0, 0.0, 0.0);
   private static long nextDirectionChangeTick = 0L;
   private static int spawnDelay = 0;
   private static boolean forcedWindy = false;
   private static long forcedWindUntilTick = 0L;
   private static final RenderType WIND_RENDER_TYPE = RenderType.create(
      "thedulling_wind_ribbons",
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

   private WindRibbonRenderer() {
   }

   public static void setLocalWindy(boolean windy) {
      forcedWindy = windy;
   }

   public static void forceLocalWindForTicks(int ticks) {
      Minecraft minecraft = Minecraft.getInstance();
      if (minecraft.level != null) {
         forcedWindUntilTick = Math.max(forcedWindUntilTick, minecraft.level.getGameTime() + (long)Math.max(1, ticks));
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         LocalPlayer player = minecraft.player;
         if (level != null && player != null) {
            long gameTime = level.getGameTime();
            updateWindDirectionIfNeeded(gameTime);
            Iterator<WindRibbonRenderer.WindRibbon> iterator = RIBBONS.iterator();

            while (iterator.hasNext()) {
               WindRibbonRenderer.WindRibbon ribbon = iterator.next();
               ribbon.age++;
               if (ribbon.age >= ribbon.lifetime) {
                  iterator.remove();
               }
            }

            if (shouldRenderWind(level, player, gameTime)) {
               if (!player.isInWaterOrBubble() && !player.isInLava()) {
                  if (spawnDelay > 0) {
                     spawnDelay--;
                  } else {
                     spawnDelay = randomInt(4, 8);
                     if (RIBBONS.size() < 52) {
                        WindRibbonRenderer.WindRibbon ribbon = createRibbon(level, player);
                        if (ribbon != null) {
                           RIBBONS.add(ribbon);
                        }
                     }
                  }
               }
            }
         } else {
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
            VertexConsumer consumer = bufferSource.getBuffer(WIND_RENDER_TYPE);
            float partialTick = event.getPartialTick();

            for (WindRibbonRenderer.WindRibbon ribbon : RIBBONS) {
               drawWindRibbon(level, player, consumer, matrix, cameraPos, ribbon, partialTick);
            }

            bufferSource.endBatch(WIND_RENDER_TYPE);
         }
      }
   }

   private static boolean shouldRenderWind(ClientLevel level, LocalPlayer player, long gameTime) {
      if (forcedWindy) {
         return true;
      } else {
         return gameTime <= forcedWindUntilTick ? true : level.getBiome(player.blockPosition()).is(WINDY_BIOMES);
      }
   }

   private static void updateWindDirectionIfNeeded(long gameTime) {
      if (gameTime >= nextDirectionChangeTick) {
         double angle = RANDOM.nextDouble() * (Math.PI * 2);
         windDirection = new Vec3(Math.cos(angle), 0.0, Math.sin(angle)).normalize();
         nextDirectionChangeTick = gameTime + (long)randomInt(1800, 3600);
      }
   }

   private static WindRibbonRenderer.WindRibbon createRibbon(ClientLevel level, LocalPlayer player) {
      Vec3 playerPos = player.position().add(0.0, (double)player.getBbHeight() * 0.55, 0.0);
      double windAngle = Math.atan2(windDirection.z, windDirection.x);
      int attempt = 0;

      Vec3 start;
      double firstLength;
      boolean deflected;
      Vec3 hitPos;
      Vec3 deflectDirection;
      double deflectLength;
      while (true) {
         if (attempt >= 16) {
            return null;
         }

         double behindAngle = windAngle + Math.PI + randomRange(-Math.PI / 2, Math.PI / 2);
         double distance = randomRange(8.0, 16.0);
         double xOffset = Math.cos(behindAngle) * distance;
         double zOffset = Math.sin(behindAngle) * distance;
         double yOffset = randomRange(-1.25, 2.15);
         start = playerPos.add(xOffset, yOffset, zOffset);
         if (isOpenAirForWind(level, start)) {
            Vec3 fromPlayer = start.subtract(playerPos);
            double upwindDistance = Math.max(0.0, -fromPlayer.dot(windDirection));
            double desiredLength = upwindDistance + randomRange(4.0, 8.0);
            Vec3 intendedEnd = start.add(windDirection.scale(desiredLength));
            BlockHitResult hit = level.clip(new ClipContext(start, intendedEnd, Block.COLLIDER, Fluid.NONE, player));
            firstLength = desiredLength;
            deflected = false;
            hitPos = null;
            deflectDirection = Vec3.ZERO;
            deflectLength = 0.0;
            if (hit.getType() == Type.MISS) {
               break;
            }

            hitPos = hit.getLocation();
            firstLength = start.distanceTo(hitPos);
            if (!(firstLength < 1.0)) {
               deflected = true;
               deflectDirection = makeDeflectDirection(hit.getDirection(), windDirection);
               deflectLength = randomRange(1.2, 2.8);
               break;
            }
         }

         attempt++;
      }

      int lifetime = randomInt(24, 32);
      if (deflected) {
         lifetime = Math.max(12, (int)((double)lifetime * 0.72));
      }

      double width = randomRange(0.08, 0.18);
      int alpha = randomInt(38, 74);
      double wobble = randomRange(0.04, 0.14);
      double wobblePhase = RANDOM.nextDouble() * (Math.PI * 2);
      double roll = randomRange(-0.45, 0.45);
      return new WindRibbonRenderer.WindRibbon(
         start, windDirection, firstLength, deflected, hitPos, deflectDirection, deflectLength, lifetime, width, alpha, wobble, wobblePhase, roll
      );
   }

   private static boolean isOpenAirForWind(ClientLevel level, Vec3 pos) {
      BlockPos blockPos = BlockPos.containing(pos.x, pos.y, pos.z);
      if (!level.getFluidState(blockPos).isEmpty()) {
         return false;
      } else {
         BlockState state = level.getBlockState(blockPos);
         return !state.getCollisionShape(level, blockPos).isEmpty() ? false : !state.blocksMotion();
      }
   }

   private static Vec3 makeDeflectDirection(Direction hitDirection, Vec3 incomingDirection) {
      Vec3 normal = new Vec3((double)hitDirection.getStepX(), (double)hitDirection.getStepY(), (double)hitDirection.getStepZ());
      Vec3 slide = incomingDirection.subtract(normal.scale(incomingDirection.dot(normal)));
      if (slide.lengthSqr() > 1.0E-5) {
         return new Vec3(slide.x, 0.0, slide.z).normalize();
      } else {
         if (Math.abs(normal.y) < 0.5) {
            Vec3 left = new Vec3(-incomingDirection.z, 0.0, incomingDirection.x);
            if (RANDOM.nextBoolean()) {
               left = left.scale(-1.0);
            }

            if (left.lengthSqr() > 1.0E-5) {
               return left.normalize();
            }
         }

         return incomingDirection.normalize();
      }
   }

   private static void drawWindRibbon(
      ClientLevel level, LocalPlayer player, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, WindRibbonRenderer.WindRibbon ribbon, float partialTick
   ) {
      double life = Mth.clamp((double)((float)ribbon.age + partialTick) / (double)ribbon.lifetime, 0.0, 1.0);
      double growPortion = 0.42;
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
         int segments = ribbon.deflected ? 14 : 12;
         Vec3[] left = new Vec3[segments + 1];
         Vec3[] right = new Vec3[segments + 1];
         Vec3[] centers = new Vec3[segments + 1];
         int[] alpha = new int[segments + 1];

         for (int i = 0; i <= segments; i++) {
            double localT = (double)i / (double)segments;
            double pathT = Mth.lerp(localT, visibleStart, visibleEnd);
            Vec3 center = samplePath(ribbon, pathT);
            Vec3 tangent = sampleTangent(ribbon, pathT);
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
            double subtlePulse = 0.86 + 0.14 * Math.sin((double)((float)ribbon.age + partialTick) * 0.25 + ribbon.wobblePhase);
            double width = ribbon.width * roundedTip * subtlePulse;
            Vec3 offset = side.scale(width * 0.5);
            left[i] = center.add(offset);
            right[i] = center.subtract(offset);
            centers[i] = center;
            double baseAlphaCurve = roundedTip;
            if (ribbon.deflected && pathT > ribbon.hitT()) {
               double afterHit = (pathT - ribbon.hitT()) / Math.max(0.001, 1.0 - ribbon.hitT());
               baseAlphaCurve = roundedTip * Mth.clamp(1.0 - afterHit * 0.72, 0.0, 1.0);
            }

            double distanceToPlayer = center.distanceTo(player.position().add(0.0, (double)player.getBbHeight() * 0.5, 0.0));
            double distanceFade = Mth.clamp((10.0 - distanceToPlayer) / 8.5, 0.18, 1.0);
            alpha[i] = Mth.clamp((int)Math.round((double)ribbon.alpha * baseAlphaCurve * distanceFade), 0, 255);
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

   private static Vec3 samplePath(WindRibbonRenderer.WindRibbon ribbon, double t) {
      t = Mth.clamp(t, 0.0, 1.0);
      if (!ribbon.deflected) {
         Vec3 base = ribbon.start.add(ribbon.direction.scale(ribbon.firstLength * t));
         return applyWobble(ribbon, base, ribbon.direction, t);
      } else {
         double hitT = ribbon.hitT();
         if (t <= hitT) {
            double local = t / Math.max(0.001, hitT);
            Vec3 base = ribbon.start.add(ribbon.direction.scale(ribbon.firstLength * local));
            return applyWobble(ribbon, base, ribbon.direction, t);
         } else {
            double u = (t - hitT) / Math.max(0.001, 1.0 - hitT);
            u = Mth.clamp(u, 0.0, 1.0);
            Vec3 p0 = ribbon.hitPos;
            Vec3 p1 = ribbon.hitPos.add(ribbon.direction.scale(0.65));
            Vec3 p2 = ribbon.hitPos.add(ribbon.deflectDirection.scale(ribbon.deflectLength));
            Vec3 curved = quadraticBezier(p0, p1, p2, easeOutCubic(u));
            return applyWobble(ribbon, curved, ribbon.deflectDirection, t);
         }
      }
   }

   private static Vec3 sampleTangent(WindRibbonRenderer.WindRibbon ribbon, double t) {
      double delta = 0.015;
      Vec3 a = samplePath(ribbon, Math.max(0.0, t - delta));
      Vec3 b = samplePath(ribbon, Math.min(1.0, t + delta));
      Vec3 tangent = b.subtract(a);
      return tangent.lengthSqr() < 1.0E-5 ? ribbon.direction : tangent.normalize();
   }

   private static Vec3 applyWobble(WindRibbonRenderer.WindRibbon ribbon, Vec3 base, Vec3 direction, double t) {
      Vec3 side = direction.cross(new Vec3(0.0, 1.0, 0.0));
      if (side.lengthSqr() < 1.0E-5) {
         return base;
      } else {
         side = side.normalize();
         double wave = Math.sin(t * Math.PI * 2.0 + ribbon.wobblePhase) * ribbon.wobble;
         double verticalWave = Math.sin(t * Math.PI * 3.0 + ribbon.wobblePhase * 0.7) * ribbon.wobble * 0.35;
         return base.add(side.scale(wave)).add(0.0, verticalWave, 0.0);
      }
   }

   private static Vec3 quadraticBezier(Vec3 a, Vec3 b, Vec3 c, double t) {
      double inv = 1.0 - t;
      return a.scale(inv * inv).add(b.scale(2.0 * inv * t)).add(c.scale(t * t));
   }

   private static void addVertex(ClientLevel level, VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, Vec3 worldPos, int alpha) {
      BlockPos lightPos = BlockPos.containing(worldPos.x, worldPos.y, worldPos.z);
      int rawBrightness = Mth.clamp(level.getRawBrightness(lightPos, 0), 0, 15);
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

   private static final class WindRibbon {
      private final Vec3 start;
      private final Vec3 direction;
      private final double firstLength;
      private final boolean deflected;
      private final Vec3 hitPos;
      private final Vec3 deflectDirection;
      private final double deflectLength;
      private final int lifetime;
      private final double width;
      private final int alpha;
      private final double wobble;
      private final double wobblePhase;
      private final double roll;
      private int age = 0;

      private WindRibbon(
         Vec3 start,
         Vec3 direction,
         double firstLength,
         boolean deflected,
         Vec3 hitPos,
         Vec3 deflectDirection,
         double deflectLength,
         int lifetime,
         double width,
         int alpha,
         double wobble,
         double wobblePhase,
         double roll
      ) {
         this.start = start;
         this.direction = direction;
         this.firstLength = firstLength;
         this.deflected = deflected;
         this.hitPos = hitPos;
         this.deflectDirection = deflectDirection;
         this.deflectLength = deflectLength;
         this.lifetime = lifetime;
         this.width = width;
         this.alpha = alpha;
         this.wobble = wobble;
         this.wobblePhase = wobblePhase;
         this.roll = roll;
      }

      private double totalLength() {
         return this.firstLength + (this.deflected ? this.deflectLength : 0.0);
      }

      private double hitT() {
         return !this.deflected ? 1.0 : Mth.clamp(this.firstLength / Math.max(0.001, this.totalLength()), 0.05, 0.95);
      }
   }
}
