package net.mcreator.thedulling.entity.model;

import net.mcreator.thedulling.entity.ThraggagerEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.constant.DataTickets;
import software.bernie.geckolib.core.animatable.model.CoreGeoBone;
import software.bernie.geckolib.core.animation.AnimationState;
import software.bernie.geckolib.model.GeoModel;
import software.bernie.geckolib.model.data.EntityModelData;

public class ThraggagerModel extends GeoModel<ThraggagerEntity> {
   public ResourceLocation getAnimationResource(ThraggagerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "animations/thragg.animation.json");
   }

   public ResourceLocation getModelResource(ThraggagerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "geo/thragg.geo.json");
   }

   public ResourceLocation getTextureResource(ThraggagerEntity entity) {
      return ResourceLocation.fromNamespaceAndPath("thedulling", "textures/entities/" + entity.getTexture() + ".png");
   }

   public void setCustomAnimations(ThraggagerEntity animatable, long instanceId, AnimationState animationState) {
      super.setCustomAnimations(animatable, instanceId, animationState);
      float partialTick = animationState.getPartialTick();
      float age = (float)animatable.tickCount + partialTick;
      CoreGeoBone all = this.getAnimationProcessor().getBone("all");
      CoreGeoBone chest = this.getAnimationProcessor().getBone("Chest");
      CoreGeoBone head = this.getAnimationProcessor().getBone("Head");
      CoreGeoBone leftArm = this.getAnimationProcessor().getBone("Arm");
      CoreGeoBone rightArm = this.getAnimationProcessor().getBone("Arm2");
      CoreGeoBone leftLeg = this.getAnimationProcessor().getBone("Leg");
      CoreGeoBone rightLeg = this.getAnimationProcessor().getBone("Leg2");
      boolean flying = animatable.isFlightMode();
      if (all != null) {
         all.setRotX(0.0F);
         all.setRotY(0.0F);
         all.setRotZ(0.0F);
      }

      if (chest != null) {
         chest.setRotX(0.0F);
         chest.setRotY(0.0F);
         chest.setRotZ(0.0F);
      }

      if (animatable.isSonicStunned()) {
         animatable.thraggFlightRotInitialized = false;
         this.applySonicStunnedPose(animatable, age, all, chest, head, leftArm, rightArm, leftLeg, rightLeg);
      } else if (flying) {
         this.applyFlightPose(animatable, partialTick, all, head, leftArm, rightArm, leftLeg, rightLeg);
      } else {
         animatable.thraggFlightRotInitialized = false;
         if (head != null) {
            EntityModelData entityData = (EntityModelData)animationState.getData(DataTickets.ENTITY_MODEL_DATA);
            head.setRotX(entityData.headPitch() * (float) (Math.PI / 180.0));
            head.setRotY(entityData.netHeadYaw() * (float) (Math.PI / 180.0));
            head.setRotZ(0.0F);
         }

         float limbSwing = animatable.walkAnimation.position(partialTick);
         float limbSwingAmount = Math.min(animatable.walkAnimation.speed(partialTick), 1.0F);
         float walkPhase = limbSwing * 0.6662F;
         float idleSway = Mth.sin(age * 0.08F) * 0.035F;
         float idleLift = Mth.sin(age * 0.1F + 1.2F) * 0.025F;
         float leftLegX = Mth.cos(walkPhase) * 0.75F * limbSwingAmount;
         float rightLegX = Mth.cos(walkPhase + (float) Math.PI) * 0.75F * limbSwingAmount;
         float leftArmX = Mth.cos(walkPhase + (float) Math.PI) * 0.45F * limbSwingAmount + idleLift;
         float rightArmX = Mth.cos(walkPhase) * 0.45F * limbSwingAmount + idleLift;
         if (leftLeg != null) {
            leftLeg.setRotX(leftLegX);
            leftLeg.setRotY(0.0F);
            leftLeg.setRotZ(0.0F);
         }

         if (rightLeg != null) {
            rightLeg.setRotX(rightLegX);
            rightLeg.setRotY(0.0F);
            rightLeg.setRotZ(0.0F);
         }

         if (leftArm != null) {
            leftArm.setRotX(leftArmX);
            leftArm.setRotY(0.0F);
            leftArm.setRotZ(-0.06F + idleSway);
         }

         if (rightArm != null) {
            rightArm.setRotX(rightArmX);
            rightArm.setRotY(0.0F);
            rightArm.setRotZ(0.06F - idleSway);
         }

         int attackTicks = animatable.getAttackAnimTicks();
         if (attackTicks > 0 && rightArm != null) {
            float progress = 1.0F - Mth.clamp(((float)attackTicks - partialTick) / 10.0F, 0.0F, 1.0F);
            float punch = Mth.sin(progress * (float) Math.PI);
            rightArm.setRotX(1.35F * punch);
            rightArm.setRotY(0.15F * punch);
            rightArm.setRotZ(0.08F - 0.2F * punch);
         }
      }
   }

   private void applySonicStunnedPose(
      ThraggagerEntity animatable,
      float age,
      CoreGeoBone all,
      CoreGeoBone chest,
      CoreGeoBone head,
      CoreGeoBone leftArm,
      CoreGeoBone rightArm,
      CoreGeoBone leftLeg,
      CoreGeoBone rightLeg
   ) {
      if (all != null) {
         all.setRotX(0.0F);
         all.setRotY(0.0F);
         all.setRotZ(0.0F);
      }

      if (chest != null) {
         chest.setRotX((float) (-Math.PI / 2));
         chest.setRotY(0.0F);
         chest.setRotZ(0.0F);
      }

      if (head != null) {
         float shake = Mth.sin(age * 1.65F) * 0.42F;
         float smallerShake = Mth.sin(age * 3.3F) * 0.08F;
         head.setRotX(0.12F);
         head.setRotY(shake + smallerShake);
         head.setRotZ(Mth.sin(age * 1.9F) * 0.08F);
      }

      if (leftArm != null) {
         leftArm.setRotX((float) (Math.PI / 2));
         leftArm.setRotY(0.0F);
         leftArm.setRotZ(-0.18F);
      }

      if (rightArm != null) {
         rightArm.setRotX((float) (Math.PI / 2));
         rightArm.setRotY(0.0F);
         rightArm.setRotZ(0.18F);
      }

      if (leftLeg != null) {
         leftLeg.setRotX(0.12F);
         leftLeg.setRotY(0.0F);
         leftLeg.setRotZ(0.06F);
      }

      if (rightLeg != null) {
         rightLeg.setRotX(0.12F);
         rightLeg.setRotY(0.0F);
         rightLeg.setRotZ(-0.06F);
      }
   }

   private void applyFlightPose(
      ThraggagerEntity animatable,
      float partialTick,
      CoreGeoBone all,
      CoreGeoBone head,
      CoreGeoBone leftArm,
      CoreGeoBone rightArm,
      CoreGeoBone leftLeg,
      CoreGeoBone rightLeg
   ) {
      if (head != null) {
         head.setRotX(0.0F);
         head.setRotY(0.0F);
         head.setRotZ(0.0F);
      }

      if (leftArm != null) {
         leftArm.setRotX((float) Math.PI);
         leftArm.setRotY(0.0F);
         leftArm.setRotZ(-0.08F);
      }

      if (rightArm != null) {
         rightArm.setRotX((float) Math.PI);
         rightArm.setRotY(0.0F);
         rightArm.setRotZ(0.08F);
      }

      if (leftLeg != null) {
         leftLeg.setRotX(-0.12F);
         leftLeg.setRotY(0.0F);
         leftLeg.setRotZ(0.04F);
      }

      if (rightLeg != null) {
         rightLeg.setRotX(-0.12F);
         rightLeg.setRotY(0.0F);
         rightLeg.setRotZ(-0.04F);
      }

      if (all != null) {
         Vec3 motion = new Vec3(animatable.getX() - animatable.xo, animatable.getY() - animatable.yo, animatable.getZ() - animatable.zo);
         if (motion.lengthSqr() < 1.0E-6) {
            Vec3 fallback = animatable.getDeltaMovement();
            motion = new Vec3(fallback.x, 0.0, fallback.z);
         }

         float targetRotY;
         float targetRotZ;
         float targetRotX;
         if (motion.lengthSqr() < 1.0E-4) {
            targetRotX = (float) (-Math.PI / 2);
            targetRotY = 0.0F;
            targetRotZ = 0.0F;
         } else {
            Vec3 dir = motion.normalize();
            float bodyYaw = animatable.getYRot() * (float) (Math.PI / 180.0);
            double sin = Math.sin((double)(-bodyYaw));
            double cos = Math.cos((double)(-bodyYaw));
            double localX = dir.x * cos - dir.z * sin;
            double localY = dir.y;
            double localZ = dir.x * sin + dir.z * cos;
            double horizontal = Math.sqrt(localX * localX + localZ * localZ);
            float baseFlightX = (float) (-Math.PI / 2);
            float aimYaw = (float)Mth.atan2(-localX, -localZ) + (float) Math.PI;
            float aimPitch = (float)Mth.atan2(localY, horizontal);
            float bank = Mth.clamp(-aimYaw * 0.35F, -0.55F, 0.55F);
            bank *= Mth.clamp((float)horizontal, 0.0F, 1.0F);
            targetRotX = baseFlightX + aimPitch;
            targetRotY = aimYaw;
            targetRotZ = bank;
         }

         if (!animatable.thraggFlightRotInitialized) {
            animatable.thraggFlightRotInitialized = true;
            animatable.thraggFlightRotX = targetRotX;
            animatable.thraggFlightRotY = targetRotY;
            animatable.thraggFlightRotZ = targetRotZ;
         } else {
            float smooth = 0.21F;
            animatable.thraggFlightRotX = this.lerpRadians(smooth, animatable.thraggFlightRotX, targetRotX);
            animatable.thraggFlightRotY = this.lerpRadians(smooth, animatable.thraggFlightRotY, targetRotY);
            animatable.thraggFlightRotZ = this.lerpRadians(smooth, animatable.thraggFlightRotZ, targetRotZ);
         }

         all.setRotX(animatable.thraggFlightRotX);
         all.setRotY(animatable.thraggFlightRotY);
         all.setRotZ(animatable.thraggFlightRotZ);
      }
   }

   private float lerpRadians(float amount, float current, float target) {
      float delta = Mth.wrapDegrees((target - current) * (180.0F / (float)Math.PI)) * (float) (Math.PI / 180.0);
      return current + delta * amount;
   }
}
