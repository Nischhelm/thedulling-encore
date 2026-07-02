package net.mcreator.thedulling.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.ArmedModel;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.UseAnim;

public class ModelStratager<T extends LivingEntity> extends EntityModel<T> implements ArmedModel {
   public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thedulling", "model_stratager"), "main");
   public final ModelPart head;
   public final ModelPart nose;
   public final ModelPart body;
   public final ModelPart left_arm;
   public final ModelPart right_arm;
   public final ModelPart left_leg;
   public final ModelPart right_leg;

   public ModelStratager(ModelPart root) {
      this.head = root.getChild("head");
      this.nose = this.head.getChild("nose");
      this.body = root.getChild("body");
      this.left_arm = root.getChild("left_arm");
      this.right_arm = root.getChild("right_arm");
      this.left_leg = root.getChild("left_leg");
      this.right_leg = root.getChild("right_leg");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition meshdefinition = new MeshDefinition();
      PartDefinition partdefinition = meshdefinition.getRoot();
      PartDefinition head = partdefinition.addOrReplaceChild(
         "head",
         CubeListBuilder.create()
            .texOffs(28, 15)
            .addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F, new CubeDeformation(0.0F))
            .texOffs(0, 0)
            .addBox(-5.0F, -11.0F, -5.0F, 10.0F, 5.0F, 10.0F, new CubeDeformation(0.0F))
            .texOffs(40, 10)
            .addBox(-1.0F, -6.0F, -5.0F, 2.0F, 2.0F, 1.0F, new CubeDeformation(0.0F))
            .texOffs(40, 0)
            .addBox(-5.0F, -6.0F, -1.0F, 10.0F, 4.0F, 6.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      head.addOrReplaceChild(
         "head_r1",
         CubeListBuilder.create().texOffs(46, 2).addBox(1.4142F, -11.0F, -5.4142F, 0.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(0.0F, -4.0F, 2.0F, 0.0F, 0.7854F, 0.0F)
      );
      head.addOrReplaceChild(
         "head_r2",
         CubeListBuilder.create().texOffs(46, 2).addBox(-1.4142F, -11.0F, -5.4142F, 0.0F, 4.0F, 8.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(0.0F, -4.0F, 2.0F, 0.0F, -0.7854F, 0.0F)
      );
      head.addOrReplaceChild(
         "head_r3",
         CubeListBuilder.create()
            .texOffs(66, 49)
            .mirror()
            .addBox(-8.0F, -2.0F, -1.4142F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
            .mirror(false)
            .texOffs(66, 49)
            .addBox(5.0F, -3.4142F, -4.2426F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(0.0F, -4.0F, 2.0F, -0.7854F, 0.0F, 0.0F)
      );
      head.addOrReplaceChild(
         "head_r4",
         CubeListBuilder.create()
            .texOffs(66, 53)
            .addBox(5.0F, -6.2426F, 1.4142F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
            .texOffs(66, 53)
            .mirror()
            .addBox(-8.0F, -3.4142F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F))
            .mirror(false),
         PartPose.offsetAndRotation(0.0F, -4.0F, 2.0F, 0.7854F, 0.0F, 0.0F)
      );
      head.addOrReplaceChild(
         "nose",
         CubeListBuilder.create().texOffs(16, 41).addBox(-1.0F, -1.0F, -2.0F, 2.0F, 4.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, -2.0F, -4.0F)
      );
      partdefinition.addOrReplaceChild(
         "body",
         CubeListBuilder.create()
            .texOffs(28, 33)
            .addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F, new CubeDeformation(0.0F))
            .texOffs(0, 15)
            .addBox(-4.0F, 0.0F, -3.0F, 8.0F, 20.0F, 6.0F, new CubeDeformation(0.5F)),
         PartPose.offset(0.0F, 0.0F, 0.0F)
      );
      PartDefinition left_arm = partdefinition.addOrReplaceChild(
         "left_arm",
         CubeListBuilder.create()
            .texOffs(0, 41)
            .mirror()
            .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
            .mirror(false)
            .texOffs(52, 51)
            .addBox(0.0F, -3.0F, -3.0F, 4.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
            .texOffs(56, 33)
            .addBox(0.0F, 4.0F, -3.0F, 4.0F, 3.0F, 6.0F, new CubeDeformation(0.0F)),
         PartPose.offset(5.0F, 2.0F, 0.0F)
      );
      left_arm.addOrReplaceChild(
         "left_arm_r1",
         CubeListBuilder.create().texOffs(66, 49).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(5.5F, 0.0F, 0.0F, -0.7854F, 0.0F, 0.0F)
      );
      left_arm.addOrReplaceChild(
         "left_arm_r2",
         CubeListBuilder.create().texOffs(66, 53).addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)),
         PartPose.offsetAndRotation(5.5F, 0.0F, 0.0F, 0.7854F, 0.0F, 0.0F)
      );
      PartDefinition right_arm = partdefinition.addOrReplaceChild(
         "right_arm",
         CubeListBuilder.create()
            .texOffs(0, 41)
            .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F))
            .texOffs(32, 51)
            .addBox(-4.0F, -3.0F, -3.0F, 4.0F, 5.0F, 6.0F, new CubeDeformation(0.0F)),
         PartPose.offset(-5.0F, 2.0F, 0.0F)
      );
      right_arm.addOrReplaceChild(
         "right_arm_r1",
         CubeListBuilder.create().texOffs(66, 49).mirror().addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
         PartPose.offsetAndRotation(-5.5F, -1.0F, 0.0F, -0.7854F, 0.0F, 0.0F)
      );
      right_arm.addOrReplaceChild(
         "right_arm_r2",
         CubeListBuilder.create().texOffs(66, 53).mirror().addBox(-1.5F, -2.0F, 0.0F, 3.0F, 4.0F, 0.0F, new CubeDeformation(0.0F)).mirror(false),
         PartPose.offsetAndRotation(-5.5F, -1.0F, 0.0F, 0.7854F, 0.0F, 0.0F)
      );
      partdefinition.addOrReplaceChild(
         "left_leg",
         CubeListBuilder.create().texOffs(16, 51).mirror().addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)).mirror(false),
         PartPose.offset(2.0F, 12.0F, 0.0F)
      );
      partdefinition.addOrReplaceChild(
         "right_leg",
         CubeListBuilder.create().texOffs(16, 51).addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F, new CubeDeformation(0.0F)),
         PartPose.offset(-2.0F, 12.0F, 0.0F)
      );
      return LayerDefinition.create(meshdefinition, 128, 128);
   }

   public void renderToBuffer(
      PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha
   ) {
      this.head.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
      this.body.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
      this.left_arm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
      this.right_arm.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
      this.left_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
      this.right_leg.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
   }

   public void translateToHand(HumanoidArm arm, PoseStack poseStack) {
      ModelPart armPart = this.getArm(arm);
      armPart.translateAndRotate(poseStack);
   }

   private ModelPart getArm(HumanoidArm arm) {
      return arm == HumanoidArm.LEFT ? this.left_arm : this.right_arm;
   }

   private HumanoidArm getUsedArm(T entity) {
      return entity.getUsedItemHand() == InteractionHand.MAIN_HAND ? entity.getMainArm() : entity.getMainArm().getOpposite();
   }

   private void poseHoldingArm(HumanoidArm arm) {
      ModelPart part = this.getArm(arm);
      part.xRot = part.xRot * 0.5F - (float) (Math.PI / 10);
      part.yRot = 0.0F;
      part.zRot = 0.0F;
   }

   private void poseBlockingArm(HumanoidArm arm) {
      ModelPart part = this.getArm(arm);
      part.xRot = part.xRot * 0.5F - 0.9424779F;
      part.yRot = arm == HumanoidArm.RIGHT ? (float) (-Math.PI / 6) : (float) (Math.PI / 6);
      part.zRot = 0.0F;
   }

   private void poseSpearArm(HumanoidArm arm) {
      ModelPart part = this.getArm(arm);
      part.xRot = part.xRot * 0.5F - (float) Math.PI;
      part.yRot = 0.0F;
      part.zRot = 0.0F;
   }

   private void poseBowArms(HumanoidArm arm) {
      ModelPart main = this.getArm(arm);
      ModelPart off = this.getArm(arm.getOpposite());
      if (arm == HumanoidArm.RIGHT) {
         main.yRot = -0.1F + this.head.yRot;
         off.yRot = 0.4F + this.head.yRot;
      } else {
         main.yRot = 0.1F + this.head.yRot;
         off.yRot = -0.4F + this.head.yRot;
      }

      main.xRot = (float) (-Math.PI / 2) + this.head.xRot;
      off.xRot = (float) (-Math.PI / 2) + this.head.xRot;
   }

   public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
      this.head.yRot = netHeadYaw * (float) (Math.PI / 180.0);
      this.head.xRot = headPitch * (float) (Math.PI / 180.0);
      this.body.xRot = 0.0F;
      this.body.yRot = 0.0F;
      this.body.zRot = 0.0F;
      this.right_arm.yRot = 0.0F;
      this.right_arm.zRot = 0.0F;
      this.left_arm.yRot = 0.0F;
      this.left_arm.zRot = 0.0F;
      this.right_leg.yRot = 0.0F;
      this.right_leg.zRot = 0.0F;
      this.left_leg.yRot = 0.0F;
      this.left_leg.zRot = 0.0F;
      this.right_arm.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount * 0.5F;
      this.left_arm.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount * 0.5F;
      this.right_leg.xRot = Mth.cos(limbSwing * 0.6662F) * 1.4F * limbSwingAmount;
      this.left_leg.xRot = Mth.cos(limbSwing * 0.6662F + (float) Math.PI) * 1.4F * limbSwingAmount;
      if (this.attackTime > 0.0F) {
         HumanoidArm attackArm = entity.getMainArm();
         ModelPart attackPart = this.getArm(attackArm);
         float swing = Mth.sin(this.attackTime * (float) Math.PI);
         attackPart.xRot -= swing * 1.4F;
         attackPart.yRot = attackPart.yRot + (attackArm == HumanoidArm.RIGHT ? -1.0F : 1.0F) * (0.2F + 0.6F * swing);
      }

      if (entity.isUsingItem() && !entity.getUseItem().isEmpty()) {
         HumanoidArm usedArm = this.getUsedArm(entity);
         UseAnim useAnim = entity.getUseItem().getUseAnimation();
         switch (useAnim) {
            case BLOCK:
               this.poseBlockingArm(usedArm);
               break;
            case BOW:
               this.poseBowArms(usedArm);
               break;
            case SPEAR:
               this.poseSpearArm(usedArm);
               break;
            default:
               this.poseHoldingArm(usedArm);
         }
      }
   }
}
