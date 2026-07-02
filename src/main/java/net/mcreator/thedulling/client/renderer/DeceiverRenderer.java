package net.mcreator.thedulling.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Map.Entry;
import net.mcreator.thedulling.entity.DeceiverEntity;
import net.mcreator.thedulling.entity.model.DeceiverModel;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRendererProvider.Context;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Cat;
import net.minecraft.world.entity.animal.Chicken;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.monster.EnderMan;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.ZombifiedPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.cache.object.BakedGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public class DeceiverRenderer extends GeoEntityRenderer<DeceiverEntity> {
   private final Map<Integer, DeceiverRenderer.CachedDisguise> disguiseCache = new HashMap<>();

   public DeceiverRenderer(Context renderManager) {
      super(renderManager, new DeceiverModel());
      this.shadowRadius = 0.5F;
   }

   public void render(DeceiverEntity entity, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
      if (entity.isDisguised()) {
         this.renderVanillaDisguise(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      } else {
         super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
      }
   }

   private void renderVanillaDisguise(
      DeceiverEntity deceiver, float entityYaw, float partialTick, PoseStack poseStack, MultiBufferSource bufferSource, int packedLight
   ) {
      Minecraft minecraft = Minecraft.getInstance();
      ClientLevel level = minecraft.level;
      if (level != null) {
         LivingEntity fake = this.getOrCreateFakeDisguise(deceiver, level);
         if (fake == null) {
            super.render(deceiver, entityYaw, partialTick, poseStack, bufferSource, packedLight);
         } else {
            this.copyRenderState(deceiver, fake);
            EntityRenderDispatcher dispatcher = minecraft.getEntityRenderDispatcher();
            poseStack.pushPose();
            dispatcher.render(fake, 0.0, 0.0, 0.0, entityYaw, partialTick, poseStack, bufferSource, packedLight);
            poseStack.popPose();
            this.cleanupCache(minecraft);
         }
      }
   }

   private LivingEntity getOrCreateFakeDisguise(DeceiverEntity deceiver, ClientLevel level) {
      int id = deceiver.getId();
      String disguiseId = deceiver.getDisguiseId();
      DeceiverRenderer.CachedDisguise cached = this.disguiseCache.get(id);
      if (cached != null && cached.disguiseId.equals(disguiseId) && cached.entity != null) {
         return cached.entity;
      } else {
         LivingEntity created = this.createFakeEntity(disguiseId, level);
         if (created == null) {
            return null;
         } else {
            created.setNoGravity(true);
            created.setSilent(true);
            created.setInvulnerable(true);
            created.setInvisible(false);
            if (created instanceof Mob mob) {
               mob.setNoAi(true);
            }

            this.disguiseCache.put(id, new DeceiverRenderer.CachedDisguise(disguiseId, created));
            return created;
         }
      }
   }

   private LivingEntity createFakeEntity(String disguiseId, ClientLevel level) {
      return (LivingEntity)(switch (disguiseId) {
         case "pig" -> (Pig)EntityType.PIG.create(level);
         case "sheep" -> (Sheep)EntityType.SHEEP.create(level);
         case "chicken" -> (Chicken)EntityType.CHICKEN.create(level);
         case "villager" -> (Villager)EntityType.VILLAGER.create(level);
         case "cat" -> (Cat)EntityType.CAT.create(level);
         case "wolf" -> (Wolf)EntityType.WOLF.create(level);
         case "horse" -> (Horse)EntityType.HORSE.create(level);
         case "strider" -> (Strider)EntityType.STRIDER.create(level);
         case "piglin" -> (Piglin)EntityType.PIGLIN.create(level);
         case "zombified_piglin" -> (ZombifiedPiglin)EntityType.ZOMBIFIED_PIGLIN.create(level);
         case "enderman" -> (EnderMan)EntityType.ENDERMAN.create(level);
         case "cow" -> (Cow)EntityType.COW.create(level);
         default -> (Cow)EntityType.COW.create(level);
      });
   }

   private void copyRenderState(DeceiverEntity real, LivingEntity fake) {
      fake.tickCount = real.tickCount;
      fake.setPos(real.getX(), real.getY(), real.getZ());
      fake.xo = real.xo;
      fake.yo = real.yo;
      fake.zo = real.zo;
      fake.setYRot(real.getYRot());
      fake.yRotO = real.yRotO;
      fake.setXRot(real.getXRot());
      fake.xRotO = real.xRotO;
      fake.yBodyRot = real.yBodyRot;
      fake.yBodyRotO = real.yBodyRotO;
      fake.yHeadRot = real.yHeadRot;
      fake.yHeadRotO = real.yHeadRotO;
      fake.setOnGround(real.onGround());
      fake.setDeltaMovement(real.getDeltaMovement());
      fake.hurtTime = real.hurtTime;
      fake.deathTime = 0;
      DeceiverRenderer.CachedDisguise cached = this.disguiseCache.get(real.getId());
      if (cached != null && cached.lastWalkTick != real.tickCount) {
         Vec3 motion = real.getDeltaMovement();
         float walkSpeed = (float)Math.min(1.0, Math.sqrt(motion.x * motion.x + motion.z * motion.z) * 4.0);
         if (!real.onGround()) {
            walkSpeed = 0.0F;
         }

         fake.walkAnimation.update(walkSpeed, 0.4F);
         cached.lastWalkTick = real.tickCount;
      }
   }

   private void cleanupCache(Minecraft minecraft) {
      if (minecraft.level == null) {
         this.disguiseCache.clear();
      } else {
         Iterator<Entry<Integer, DeceiverRenderer.CachedDisguise>> iterator = this.disguiseCache.entrySet().iterator();

         while (iterator.hasNext()) {
            Entry<Integer, DeceiverRenderer.CachedDisguise> entry = iterator.next();
            if (minecraft.level.getEntity(entry.getKey()) == null) {
               iterator.remove();
            }
         }
      }
   }

   public RenderType getRenderType(DeceiverEntity animatable, ResourceLocation texture, MultiBufferSource bufferSource, float partialTick) {
      return RenderType.entityTranslucent(this.getTextureLocation(animatable));
   }

   public void preRender(
      PoseStack poseStack,
      DeceiverEntity entity,
      BakedGeoModel model,
      MultiBufferSource bufferSource,
      VertexConsumer buffer,
      boolean isReRender,
      float partialTick,
      int packedLight,
      int packedOverlay,
      float red,
      float green,
      float blue,
      float alpha
   ) {
      float scale = 1.0F;
      this.scaleHeight = scale;
      this.scaleWidth = scale;
      super.preRender(poseStack, entity, model, bufferSource, buffer, isReRender, partialTick, packedLight, packedOverlay, red, green, blue, alpha);
   }

   private static class CachedDisguise {
      private final String disguiseId;
      private final LivingEntity entity;
      private int lastWalkTick = -1;

      private CachedDisguise(String disguiseId, LivingEntity entity) {
         this.disguiseId = disguiseId;
         this.entity = entity;
      }
   }
}
