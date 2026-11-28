package com.sacredarts.client;

import com.sacredarts.SacredArts;
import com.sacredarts.entity.SandviperEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

public class SandviperRenderer extends MobRenderer<SandviperEntity, SandviperModel<SandviperEntity>> {
    private static final ResourceLocation TEXTURE =
            new ResourceLocation(SacredArts.MODID, "textures/entity/sandviper.png");

    public SandviperRenderer(EntityRendererProvider.Context context) {
        super(context, new SandviperModel<>(context.bakeLayer(SandviperModel.LAYER_LOCATION)), 0.3F);
    }

    @Override
    public ResourceLocation getTextureLocation(SandviperEntity entity) {
        return TEXTURE;
    }
}
