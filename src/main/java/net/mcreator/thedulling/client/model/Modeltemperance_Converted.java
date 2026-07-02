package net.mcreator.thedulling.client.model;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import net.minecraft.world.entity.Entity;

public class Modeltemperance_Converted<T extends Entity> extends EntityModel<T> {
   public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("thedulling", "modeltemperance_converted"), "main");
   public final ModelPart all;

   public Modeltemperance_Converted(ModelPart root) {
      this.all = root.getChild("all");
   }

   public static LayerDefinition createBodyLayer() {
      MeshDefinition meshdefinition = new MeshDefinition();
      PartDefinition partdefinition = meshdefinition.getRoot();
      PartDefinition all = partdefinition.addOrReplaceChild(
         "all",
         CubeListBuilder.create()
            .texOffs(14, 18)
            .addBox(-1.5F, 2.75F, -1.5F, 3.0F, 5.0F, 3.0F, new CubeDeformation(0.0F))
            .texOffs(6, 3)
            .addBox(-1.0F, -3.25F, -1.0F, 2.0F, 6.0F, 2.0F, new CubeDeformation(0.0F))
            .texOffs(0, 4)
            .addBox(-2.0F, -7.25F, -3.0F, 4.0F, 4.0F, 6.0F, new CubeDeformation(0.0F))
            .texOffs(17, 10)
            .addBox(-2.5F, -7.75F, -5.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F))
            .texOffs(0, 14)
            .addBox(-2.5F, -7.75F, 3.0F, 5.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
         PartPose.offset(0.0F, 16.25F, 0.0F)
      );
      return LayerDefinition.create(meshdefinition, 32, 32);
   }

   public void renderToBuffer(
      PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay, float red, float green, float blue, float alpha
   ) {
      this.all.render(poseStack, vertexConsumer, packedLight, packedOverlay, red, green, blue, alpha);
   }

   public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
      this.all.xRot = ageInTicks;
   }
}
