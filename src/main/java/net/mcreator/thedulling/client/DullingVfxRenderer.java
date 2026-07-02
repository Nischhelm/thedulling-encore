package net.mcreator.thedulling.client;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Objects;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.MultiBufferSource.BufferSource;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.RenderLevelStageEvent.Stage;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber;
import net.minecraftforge.fml.common.Mod.EventBusSubscriber.Bus;

@EventBusSubscriber(
   modid = "thedulling",
   value = {Dist.CLIENT},
   bus = Bus.FORGE
)
public final class DullingVfxRenderer {
   private static final TagKey<EntityType<?>> GLOWING_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "glowing"));
   private static final TagKey<EntityType<?>> SHADOWY_TAG = TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath("thedulling", "shadowy"));
   private static final double AURA_RENDER_RANGE = 96.0;
   private static final List<DullingVfxRenderer.WaveInstance> ACTIVE_WAVES = new ArrayList<>();
   private static final List<DullingVfxRenderer.ColossusLaserInstance> ACTIVE_COLOSSUS_LASERS = new ArrayList<>();
   private static ResourceKey<Level> lastDimension = null;

   private DullingVfxRenderer() {
   }

   public static void spawnClientWave(int kind, double x, double y, double z, float maxRadius, int durationTicks) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && durationTicks > 0 && !(maxRadius <= 0.0F)) {
         ACTIVE_WAVES.add(new DullingVfxRenderer.WaveInstance(kind, x, y, z, maxRadius, durationTicks, mc.level.getGameTime()));
      }
   }

   @SubscribeEvent
   public static void onRenderLevelStage(RenderLevelStageEvent event) {
      if (event.getStage() == Stage.AFTER_TRANSLUCENT_BLOCKS) {
         Minecraft mc = Minecraft.getInstance();
         ClientLevel level = mc.level;
         if (level != null) {
            if (!Objects.equals(lastDimension, level.dimension())) {
               ACTIVE_WAVES.clear();
               ACTIVE_COLOSSUS_LASERS.clear();
               lastDimension = level.dimension();
            }

            Camera camera = event.getCamera();
            Vec3 camPos = camera.getPosition();
            PoseStack poseStack = event.getPoseStack();
            BufferSource buffer = mc.renderBuffers().bufferSource();
            poseStack.pushPose();
            poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
            renderActiveWaves(level, poseStack, buffer, event.getPartialTick());
            renderActiveColossusLasers(level, poseStack, buffer, event.getPartialTick());
            renderTaggedAuras(mc, level, poseStack, buffer, camPos, event.getPartialTick());
            poseStack.popPose();
            buffer.endBatch(VfxSphereRenderer.sphereRenderType());
         }
      }
   }

   private static void renderActiveWaves(ClientLevel level, PoseStack poseStack, MultiBufferSource buffer, float partialTick) {
      long gameTime = level.getGameTime();
      Iterator<DullingVfxRenderer.WaveInstance> it = ACTIVE_WAVES.iterator();

      while (it.hasNext()) {
         DullingVfxRenderer.WaveInstance wave = it.next();
         float age = (float)(gameTime - wave.startTick) + partialTick;
         if (age >= (float)wave.durationTicks) {
            it.remove();
         } else {
            float t = Mth.clamp(age / (float)wave.durationTicks, 0.0F, 1.0F);
            float eased = easeOutCubic(t);
            float radius = wave.maxRadius * eased;
            float alpha = wave.kind.baseAlpha * (1.0F - eased);
            if (!(alpha <= 0.001F) && !(radius <= 0.01F)) {
               float brightness = wave.kind.fullbright
                  ? 1.0F
                  : approximateWorldBrightness(LevelRenderer.getLightColor(level, BlockPos.containing(wave.x, wave.y, wave.z)));
               VfxSphereRenderer.renderSingleSphere(
                  poseStack, buffer, wave.x, wave.y, wave.z, radius, wave.kind.red, wave.kind.green, wave.kind.blue, alpha, brightness
               );
            }
         }
      }
   }

   public static void spawnClientColossusLaser(
      int ownerId, double offsetX, double offsetY, double offsetZ, double targetX, double targetY, double targetZ, int durationTicks, float maxRange
   ) {
      Minecraft mc = Minecraft.getInstance();
      if (mc.level != null && durationTicks > 0 && !(maxRange <= 0.0F)) {
         ACTIVE_COLOSSUS_LASERS.add(
            new DullingVfxRenderer.ColossusLaserInstance(
               ownerId, offsetX, offsetY, offsetZ, targetX, targetY, targetZ, durationTicks, maxRange, mc.level.getGameTime()
            )
         );
      }
   }

   private static void renderTaggedAuras(Minecraft mc, ClientLevel level, PoseStack poseStack, MultiBufferSource buffer, Vec3 camPos, float partialTick) {
      AABB box = new AABB(camPos, camPos).inflate(96.0);

      for (Entity entity : level.getEntities((Entity)null, box, entityx -> entityx != null && entityx.isAlive() && !entityx.isRemoved())) {
         if (entity != mc.player || !mc.options.getCameraType().isFirstPerson()) {
            boolean glow = entity.getType().is(GLOWING_TAG);
            boolean shadow = !glow && entity.getType().is(SHADOWY_TAG);
            if (glow || shadow) {
               double ix = Mth.lerp((double)partialTick, entity.xOld, entity.getX());
               double iy = Mth.lerp((double)partialTick, entity.yOld, entity.getY());
               double iz = Mth.lerp((double)partialTick, entity.zOld, entity.getZ());
               float bbWidth = entity.getBbWidth();
               float bbHeight = entity.getBbHeight();
               double cy = iy + (double)bbHeight * 0.5;
               float baseRadius = Math.max(0.45F, Math.max(bbWidth, bbWidth) * 0.75F);
               float time = (float)level.getGameTime() + partialTick + (float)entity.getId() * 11.31F;
               VfxSphereRenderer.renderAura(poseStack, buffer, ix, cy, iz, baseRadius, time, entity.getId(), shadow);
            }
         }
      }
   }

   private static void renderActiveColossusLasers(ClientLevel level, PoseStack poseStack, MultiBufferSource buffer, float partialTick) {
      long gameTime = level.getGameTime();
      Iterator<DullingVfxRenderer.ColossusLaserInstance> it = ACTIVE_COLOSSUS_LASERS.iterator();

      while (it.hasNext()) {
         DullingVfxRenderer.ColossusLaserInstance laser = it.next();
         float age = (float)(gameTime - laser.startTick) + partialTick;
         if (age >= (float)laser.durationTicks) {
            it.remove();
         } else {
            Entity entity = level.getEntity(laser.ownerId);
            if (entity instanceof LivingEntity) {
               LivingEntity living = (LivingEntity)entity;
               if (entity.isAlive() && !entity.isRemoved()) {
                  double ox = Mth.lerp((double)partialTick, entity.xOld, entity.getX()) + laser.offsetX;
                  double oy = Mth.lerp((double)partialTick, entity.yOld, entity.getY()) + laser.offsetY;
                  double oz = Mth.lerp((double)partialTick, entity.zOld, entity.getZ()) + laser.offsetZ;
                  Vec3 origin = new Vec3(ox, oy, oz);
                  Vec3 target = new Vec3(laser.targetX, laser.targetY, laser.targetZ);
                  ColossusLaserRenderer.render(
                     poseStack, buffer, origin, target, living.getLookAngle(), age, laser.durationTicks, (double)laser.maxRange, entity.getId()
                  );
                  continue;
               }
            }

            it.remove();
         }
      }
   }

   private static float approximateWorldBrightness(int packedLight) {
      int block = packedLight >> 4 & 15;
      int sky = packedLight >> 20 & 15;
      float raw = (float)Math.max(block, sky) / 15.0F;
      return 0.2F + raw * 0.8F;
   }

   private static float easeOutCubic(float t) {
      float inv = 1.0F - t;
      return 1.0F - inv * inv * inv;
   }

   private static final class ColossusLaserInstance {
      final int ownerId;
      final double offsetX;
      final double offsetY;
      final double offsetZ;
      final double targetX;
      final double targetY;
      final double targetZ;
      final int durationTicks;
      final float maxRange;
      final long startTick;

      ColossusLaserInstance(
         int ownerId,
         double offsetX,
         double offsetY,
         double offsetZ,
         double targetX,
         double targetY,
         double targetZ,
         int durationTicks,
         float maxRange,
         long startTick
      ) {
         this.ownerId = ownerId;
         this.offsetX = offsetX;
         this.offsetY = offsetY;
         this.offsetZ = offsetZ;
         this.targetX = targetX;
         this.targetY = targetY;
         this.targetZ = targetZ;
         this.durationTicks = durationTicks;
         this.maxRange = maxRange;
         this.startTick = startTick;
      }
   }

   private static final class WaveInstance {
      final double x;
      final double y;
      final double z;
      final float maxRadius;
      final int durationTicks;
      final long startTick;
      final DullingVfxRenderer.WaveKind kind;

      WaveInstance(int kindId, double x, double y, double z, float maxRadius, int durationTicks, long startTick) {
         this.kind = DullingVfxRenderer.WaveKind.fromId(kindId);
         this.x = x;
         this.y = y;
         this.z = z;
         this.maxRadius = maxRadius;
         this.durationTicks = durationTicks;
         this.startTick = startTick;
      }
   }

   private static enum WaveKind {
      AIR(0, 0.78F, 0.78F, 0.78F, false, 0.18F),
      PING(1, 1.0F, 0.14F, 0.14F, true, 0.22F);

      final int id;
      final float red;
      final float green;
      final float blue;
      final boolean fullbright;
      final float baseAlpha;

      private WaveKind(int id, float red, float green, float blue, boolean fullbright, float baseAlpha) {
         this.id = id;
         this.red = red;
         this.green = green;
         this.blue = blue;
         this.fullbright = fullbright;
         this.baseAlpha = baseAlpha;
      }

      static DullingVfxRenderer.WaveKind fromId(int id) {
         return id == 1 ? PING : AIR;
      }
   }
}
