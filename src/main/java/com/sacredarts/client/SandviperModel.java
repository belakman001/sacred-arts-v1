package com.sacredarts.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sacredarts.SacredArts;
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
import net.minecraft.world.entity.Entity;

/** Segmented slithering model for the Sandviper. */
public class SandviperModel<T extends Entity> extends EntityModel<T> {
    public static final ModelLayerLocation LAYER_LOCATION =
            new ModelLayerLocation(new ResourceLocation(SacredArts.MODID, "sandviper"), "main");

    private final ModelPart head;
    private final ModelPart seg1;
    private final ModelPart seg2;
    private final ModelPart seg3;
    private final ModelPart tail;

    public SandviperModel(ModelPart root) {
        this.head = root.getChild("head");
        this.seg1 = root.getChild("seg1");
        this.seg2 = root.getChild("seg2");
        this.seg3 = root.getChild("seg3");
        this.tail = root.getChild("tail");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        root.addOrReplaceChild("head", CubeListBuilder.create()
                        .texOffs(0, 0).addBox(-2.0F, -2.0F, -4.0F, 4.0F, 3.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 22.5F, -4.0F));
        root.addOrReplaceChild("seg1", CubeListBuilder.create()
                        .texOffs(0, 8).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 22.5F, -4.0F));
        root.addOrReplaceChild("seg2", CubeListBuilder.create()
                        .texOffs(12, 8).addBox(-1.5F, -1.5F, 0.0F, 3.0F, 3.0F, 5.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 22.5F, 1.0F));
        root.addOrReplaceChild("seg3", CubeListBuilder.create()
                        .texOffs(0, 16).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 5.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 23.0F, 6.0F));
        root.addOrReplaceChild("tail", CubeListBuilder.create()
                        .texOffs(16, 16).addBox(-0.5F, -0.5F, 0.0F, 1.0F, 1.0F, 4.0F, CubeDeformation.NONE),
                PartPose.offset(0.0F, 23.5F, 11.0F));

        return LayerDefinition.create(mesh, 32, 32);
    }

    @Override
    public void setupAnim(T entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                          float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180F);
        this.head.xRot = headPitch * ((float) Math.PI / 180F);
        float amp = 0.25F + 0.35F * limbSwingAmount;
        this.seg1.yRot = Mth.sin(ageInTicks * 0.4F) * amp * 0.5F;
        this.seg2.yRot = Mth.sin(ageInTicks * 0.4F - 1.2F) * amp;
        this.seg3.yRot = Mth.sin(ageInTicks * 0.4F - 2.4F) * amp * 1.2F;
        this.tail.yRot = Mth.sin(ageInTicks * 0.4F - 3.6F) * amp * 1.4F;
    }

    @Override
    public void renderToBuffer(PoseStack poseStack, VertexConsumer buffer, int packedLight,
                               int packedOverlay, float r, float g, float b, float a) {
        head.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, a);
        seg1.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, a);
        seg2.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, a);
        seg3.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, a);
        tail.render(poseStack, buffer, packedLight, packedOverlay, r, g, b, a);
    }
}
