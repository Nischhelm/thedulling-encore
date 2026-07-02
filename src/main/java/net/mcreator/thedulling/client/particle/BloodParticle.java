package net.mcreator.thedulling.client.particle;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.blaze3d.vertex.VertexFormat.Mode;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.mcreator.thedullingmixin.RenderStateShardAccessor;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.Particle;
import net.minecraft.client.particle.ParticleProvider;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.client.renderer.RenderType.CompositeState;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.ClipContext.Block;
import net.minecraft.world.level.ClipContext.Fluid;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.HitResult.Type;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.api.distmarker.OnlyIn;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.event.TickEvent.ClientTickEvent;
import net.minecraftforge.event.TickEvent.Phase;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import org.joml.Matrix4f;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT}
)
public class BloodParticle extends Particle {
   private static final double TWO_PI = Math.PI * 2;
   private static final int DROPLET_RINGS = 7;
   private static final int DROPLET_SIDES = 12;
   private static final int MAX_PUDDLES = 240;
   private static final int PUDDLE_POINTS = 16;
   private static final double SURFACE_OFFSET = 0.006;
   private static final int BLOOD_R = 112;
   private static final int BLOOD_G = 3;
   private static final int BLOOD_B = 8;
   private static final Vec3 FAKE_LIGHT_DIRECTION = new Vec3(-0.35, 0.75, -0.25).normalize();
   private static final List<BloodParticle.BloodPuddle> PUDDLES = new ArrayList<>();
   private static ClientLevel lastLevel = null;
   private final float baseRadius;
   private final float phase;
   private static final ParticleRenderType BLOOD_DROPLET_RENDER_TYPE = new ParticleRenderType() {
      public void begin(BufferBuilder builder, TextureManager textureManager) {
         RenderSystem.setShader(GameRenderer::getPositionColorShader);
         RenderSystem.enableDepthTest();
         RenderSystem.disableBlend();
         RenderSystem.disableCull();
         RenderSystem.depthMask(true);
         builder.begin(Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
      }

      public void end(Tesselator tesselator) {
         tesselator.end();
         RenderSystem.enableCull();
         RenderSystem.depthMask(true);
      }

      @Override
      public String toString() {
         return "thedulling_blood_droplets";
      }
   };
   private static final RenderType BLOOD_PUDDLE_RENDER_TYPE = RenderType.create(
      "thedulling_blood_puddles",
      DefaultVertexFormat.POSITION_COLOR,
      Mode.QUADS,
      8192,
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

   public static BloodParticle.BloodParticleProvider provider(SpriteSet spriteSet) {
      return new BloodParticle.BloodParticleProvider(spriteSet);
   }

   protected BloodParticle(ClientLevel world, double x, double y, double z, double vx, double vy, double vz, SpriteSet spriteSet) {
      super(world, x, y, z);
      this.setSize(0.2F, 0.2F);
      this.lifetime = 10 + this.random.nextInt(3);
      this.gravity = 0.45F;
      this.hasPhysics = true;
      this.xd = vx * 1.25;
      this.yd = vy * 1.25;
      this.zd = vz * 1.25;
      this.friction = 0.84F;
      this.baseRadius = 0.045F + this.random.nextFloat() * 0.025F;
      this.phase = this.random.nextFloat() * (float) (Math.PI * 2);
   }

   public ParticleRenderType getRenderType() {
      return BLOOD_DROPLET_RENDER_TYPE;
   }

   public void tick() {
      this.xo = this.x;
      this.yo = this.y;
      this.zo = this.z;
      if (this.age++ >= this.lifetime) {
         this.remove();
      } else {
         this.yd = this.yd - 0.055 * (double)this.gravity;
         Vec3 start = new Vec3(this.x, this.y, this.z);
         Vec3 motion = new Vec3(this.xd, this.yd, this.zd);
         if (this.hasPhysics && motion.lengthSqr() > 1.0E-7) {
            Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
            if (cameraEntity != null) {
               BlockHitResult hit = this.level.clip(new ClipContext(start, start.add(motion), Block.COLLIDER, Fluid.NONE, cameraEntity));
               if (hit.getType() == Type.BLOCK) {
                  this.createSplash(hit.getLocation(), hit.getDirection(), motion.length());
                  this.remove();
                  return;
               }
            }
         }

         double oldX = this.x;
         double oldY = this.y;
         double oldZ = this.z;
         this.move(this.xd, this.yd, this.zd);
         double movedX = this.x - oldX;
         double movedY = this.y - oldY;
         double movedZ = this.z - oldZ;
         double expectedMoveSqr = motion.lengthSqr();
         double actualMoveSqr = movedX * movedX + movedY * movedY + movedZ * movedZ;
         if (expectedMoveSqr > 1.0E-7 && actualMoveSqr < expectedMoveSqr * 0.35) {
            this.createSplash(new Vec3(this.x, this.y, this.z), guessImpactNormal(motion), motion.length());
            this.remove();
         } else if (this.onGround) {
            this.createSplash(new Vec3(this.x, this.y + 0.006, this.z), Direction.UP, motion.length());
            this.remove();
         } else {
            this.xd = this.xd * (double)this.friction;
            this.yd = this.yd * (double)this.friction;
            this.zd = this.zd * (double)this.friction;
         }
      }
   }

   public void render(VertexConsumer consumer, Camera camera, float partialTicks) {
      Vec3 cameraPos = camera.getPosition();
      double renderX = Mth.lerp((double)partialTicks, this.xo, this.x) - cameraPos.x;
      double renderY = Mth.lerp((double)partialTicks, this.yo, this.y) - cameraPos.y;
      double renderZ = Mth.lerp((double)partialTicks, this.zo, this.z) - cameraPos.z;
      Vec3 center = new Vec3(renderX, renderY, renderZ);
      Vec3 velocity = new Vec3(this.xd, this.yd, this.zd);
      if (velocity.lengthSqr() < 1.0E-7) {
         velocity = new Vec3(this.x - this.xo, this.y - this.yo, this.z - this.zo);
      }

      if (velocity.lengthSqr() < 1.0E-7) {
         velocity = new Vec3(0.0, -1.0, 0.0);
      }

      double speed = velocity.length();
      Vec3 axis = velocity.normalize();
      Vec3 reference = Math.abs(axis.y) > 0.82 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
      Vec3 right = axis.cross(reference);
      if (right.lengthSqr() < 1.0E-7) {
         right = new Vec3(1.0, 0.0, 0.0);
      } else {
         right = right.normalize();
      }

      Vec3 up = right.cross(axis);
      if (up.lengthSqr() < 1.0E-7) {
         up = new Vec3(0.0, 1.0, 0.0);
      } else {
         up = up.normalize();
      }

      double stretch01 = Mth.clamp(speed * 8.0, 0.0, 1.0);
      double tailLength = (double)this.baseRadius * Mth.clamp(speed * 18.0, 0.0, 3.0);
      double pulse = 0.92 + 0.08 * Math.sin((double)((float)this.age + partialTicks) * 0.55 + (double)this.phase);
      double radius = (double)this.baseRadius * pulse;

      for (int ring = 0; ring < 7; ring++) {
         for (int side = 0; side < 12; side++) {
            addDropletVertex(consumer, center, axis, right, up, radius, tailLength, stretch01, ring, side);
            addDropletVertex(consumer, center, axis, right, up, radius, tailLength, stretch01, ring + 1, side);
            addDropletVertex(consumer, center, axis, right, up, radius, tailLength, stretch01, ring + 1, side + 1);
            addDropletVertex(consumer, center, axis, right, up, radius, tailLength, stretch01, ring, side + 1);
         }
      }
   }

   private static void addDropletVertex(
      VertexConsumer consumer, Vec3 center, Vec3 axis, Vec3 right, Vec3 up, double radius, double tailLength, double stretch01, int ring, int side
   ) {
      double ringT = (double)ring / 7.0;
      double theta = ringT * Math.PI;
      double axisUnit = Math.cos(theta);
      double radialUnit = Math.sin(theta);
      double backAmount = Math.max(0.0, -axisUnit);
      double axisOffset = radius * axisUnit - tailLength * backAmount * backAmount * backAmount;
      double radialScale = radius * radialUnit * (1.0 - 0.52 * backAmount * stretch01);
      int wrappedSide = side % 12;
      double angle = (Math.PI * 2) * (double)wrappedSide / 12.0;
      double circleX = Math.cos(angle);
      double circleY = Math.sin(angle);
      Vec3 normal = axis.scale(axisUnit).add(right.scale(circleX * radialUnit)).add(up.scale(circleY * radialUnit));
      if (normal.lengthSqr() < 1.0E-7) {
         normal = axis;
      } else {
         normal = normal.normalize();
      }

      Vec3 local = axis.scale(axisOffset).add(right.scale(circleX * radialScale)).add(up.scale(circleY * radialScale));
      Vec3 pos = center.add(local);
      double light = Math.max(0.0, normal.dot(FAKE_LIGHT_DIRECTION));
      double forwardLight = Math.max(0.0, normal.dot(axis));
      double shade = 0.48 + light * 0.42 + forwardLight * 0.1;
      int r = Mth.clamp((int)Math.round(112.0 * shade), 38, 135);
      int g = Mth.clamp((int)Math.round(3.0 * shade), 0, 12);
      int b = Mth.clamp((int)Math.round(8.0 * shade), 2, 18);
      consumer.vertex((double)((float)pos.x), (double)((float)pos.y), (double)((float)pos.z)).color(r, g, b, 255).endVertex();
   }

   private void createSplash(Vec3 hitPos, Direction direction, double impactSpeed) {
      double speed = Mth.clamp(impactSpeed, 0.02, 0.5);
      float mainRadius = (float)(0.085 + this.random.nextDouble() * 0.06 + speed * 0.34);
      int mainLifetime = 55 + this.random.nextInt(35);
      addPuddle(hitPos, direction, mainRadius, mainLifetime, 210, this.random.nextInt());
      if (impactSpeed > 0.075) {
         Vec3 tangentA = tangentAFor(direction);
         Vec3 tangentB = tangentBFor(direction);
         int flecks = 1 + this.random.nextInt(3);

         for (int i = 0; i < flecks; i++) {
            double distance = (double)mainRadius * randomRange(this.random, 0.35, 1.15);
            double angle = this.random.nextDouble() * (Math.PI * 2);
            Vec3 offset = tangentA.scale(Math.cos(angle) * distance).add(tangentB.scale(Math.sin(angle) * distance));
            float smallRadius = mainRadius * (0.28F + this.random.nextFloat() * 0.22F);
            int lifetime = 35 + this.random.nextInt(35);
            int alpha = 145 + this.random.nextInt(55);
            addPuddle(hitPos.add(offset), direction, smallRadius, lifetime, alpha, this.random.nextInt());
         }
      }
   }

   private static void addPuddle(Vec3 pos, Direction direction, float radius, int lifetime, int alpha, int seed) {
      while (PUDDLES.size() >= 240) {
         PUDDLES.remove(0);
      }

      PUDDLES.add(new BloodParticle.BloodPuddle(pos, direction, radius, lifetime, alpha, seed));
   }

   private static Direction guessImpactNormal(Vec3 motion) {
      double ax = Math.abs(motion.x);
      double ay = Math.abs(motion.y);
      double az = Math.abs(motion.z);
      if (ay >= ax && ay >= az) {
         return motion.y > 0.0 ? Direction.DOWN : Direction.UP;
      } else if (ax >= az) {
         return motion.x > 0.0 ? Direction.WEST : Direction.EAST;
      } else {
         return motion.z > 0.0 ? Direction.NORTH : Direction.SOUTH;
      }
   }

   @SubscribeEvent
   public static void onClientTick(ClientTickEvent event) {
      if (event.phase == Phase.END) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level == null) {
            PUDDLES.clear();
            lastLevel = null;
         } else if (level != lastLevel) {
            PUDDLES.clear();
            lastLevel = level;
         } else {
            Iterator<BloodParticle.BloodPuddle> iterator = PUDDLES.iterator();

            while (iterator.hasNext()) {
               BloodParticle.BloodPuddle puddle = iterator.next();
               puddle.age++;
               if (puddle.age >= puddle.lifetime) {
                  iterator.remove();
               }
            }
         }
      }
   }

   @SubscribeEvent
   public static void onRenderLevel(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_ENTITIES) {
         Minecraft minecraft = Minecraft.getInstance();
         ClientLevel level = minecraft.level;
         if (level != null && !PUDDLES.isEmpty()) {
            Vec3 cameraPos = event.getCamera().getPosition();
            PoseStack poseStack = event.getPoseStack();
            Matrix4f matrix = poseStack.last().pose();
            BufferSource bufferSource = minecraft.renderBuffers().bufferSource();
            VertexConsumer consumer = bufferSource.getBuffer(BLOOD_PUDDLE_RENDER_TYPE);
            float partialTick = event.getPartialTick();

            for (BloodParticle.BloodPuddle puddle : PUDDLES) {
               drawPuddle(consumer, matrix, cameraPos, puddle, partialTick);
            }

            bufferSource.endBatch(BLOOD_PUDDLE_RENDER_TYPE);
         }
      }
   }

   private static void drawPuddle(VertexConsumer consumer, Matrix4f matrix, Vec3 cameraPos, BloodParticle.BloodPuddle puddle, float partialTick) {
      float life = Mth.clamp(((float)puddle.age + partialTick) / (float)puddle.lifetime, 0.0F, 1.0F);
      float fadeIn;
      if (life < 0.1F) {
         fadeIn = easeOutCubic(life / 0.1F);
      } else {
         fadeIn = 1.0F;
      }

      float fadeOut = 1.0F - easeInCubic(Mth.clamp((life - 0.3F) / 0.7F, 0.0F, 1.0F));
      float alphaScale = fadeIn * fadeOut;
      int centerAlpha = Mth.clamp((int)((float)puddle.alpha * alphaScale), 0, 255);
      if (centerAlpha > 2) {
         int edgeAlpha = Mth.clamp((int)((float)centerAlpha * 0.48F), 0, 255);
         Vec3 normal = normalFor(puddle.direction);
         Vec3 tangentA = tangentAFor(puddle.direction);
         Vec3 tangentB = tangentBFor(puddle.direction);
         Vec3 center = puddle.pos.add(normal.scale(0.006)).subtract(cameraPos);

         for (int i = 0; i < 16; i++) {
            double a0 = (Math.PI * 2) * (double)i / 16.0;
            double a1 = (Math.PI * 2) * (double)(i + 1) / 16.0;
            double r0 = (double)puddle.radius * (0.76 + seededUnit(puddle.seed, i) * 0.34);
            double r1 = (double)puddle.radius * (0.76 + seededUnit(puddle.seed, i + 1) * 0.34);
            Vec3 p0 = center.add(tangentA.scale(Math.cos(a0) * r0)).add(tangentB.scale(Math.sin(a0) * r0));
            Vec3 p1 = center.add(tangentA.scale(Math.cos(a1) * r1)).add(tangentB.scale(Math.sin(a1) * r1));
            addPuddleVertex(consumer, matrix, center, centerAlpha);
            addPuddleVertex(consumer, matrix, p0, edgeAlpha);
            addPuddleVertex(consumer, matrix, p1, edgeAlpha);
            addPuddleVertex(consumer, matrix, center, centerAlpha);
         }
      }
   }

   private static void addPuddleVertex(VertexConsumer consumer, Matrix4f matrix, Vec3 pos, int alpha) {
      consumer.vertex(matrix, (float)pos.x, (float)pos.y, (float)pos.z).color(82, 0, 5, alpha).endVertex();
   }

   private static Vec3 normalFor(Direction direction) {
      return new Vec3((double)direction.getStepX(), (double)direction.getStepY(), (double)direction.getStepZ());
   }

   private static Vec3 tangentAFor(Direction direction) {
      Vec3 normal = normalFor(direction);
      return Math.abs(normal.y) > 0.5 ? new Vec3(1.0, 0.0, 0.0) : new Vec3(0.0, 1.0, 0.0);
   }

   private static Vec3 tangentBFor(Direction direction) {
      Vec3 normal = normalFor(direction);
      Vec3 tangentA = tangentAFor(direction);
      Vec3 tangentB = normal.cross(tangentA);
      return tangentB.lengthSqr() < 1.0E-7 ? new Vec3(0.0, 0.0, 1.0) : tangentB.normalize();
   }

   private static double randomRange(RandomSource random, double min, double max) {
      return min + random.nextDouble() * (max - min);
   }

   private static double seededUnit(int seed, int index) {
      double value = Math.sin((double)seed * 12.9898 + (double)index * 78.233) * 43758.5453;
      return value - Math.floor(value);
   }

   private static float easeOutCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static float easeInCubic(float t) {
      t = Mth.clamp(t, 0.0F, 1.0F);
      return t * t * t;
   }

   public static class BloodParticleProvider implements ParticleProvider<SimpleParticleType> {
      private final SpriteSet spriteSet;

      public BloodParticleProvider(SpriteSet spriteSet) {
         this.spriteSet = spriteSet;
      }

      public Particle createParticle(SimpleParticleType typeIn, ClientLevel worldIn, double x, double y, double z, double xSpeed, double ySpeed, double zSpeed) {
         return new BloodParticle(worldIn, x, y, z, xSpeed, ySpeed, zSpeed, this.spriteSet);
      }
   }

   private static final class BloodPuddle {
      private final Vec3 pos;
      private final Direction direction;
      private final float radius;
      private final int lifetime;
      private final int alpha;
      private final int seed;
      private int age = 0;

      private BloodPuddle(Vec3 pos, Direction direction, float radius, int lifetime, int alpha, int seed) {
         this.pos = pos;
         this.direction = direction;
         this.radius = radius;
         this.lifetime = lifetime;
         this.alpha = alpha;
         this.seed = seed;
      }
   }
}
