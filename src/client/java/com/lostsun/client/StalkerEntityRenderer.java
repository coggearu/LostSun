package com.lostsun.client;

import com.lostsun.StalkerEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.BipedEntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.util.Identifier;

public class StalkerEntityRenderer extends BipedEntityRenderer<StalkerEntity, StalkerModel> {
    private static final Identifier SKIN = new Identifier("lostsun", "textures/entity/stalker.png");
    private static final Identifier EYES = new Identifier("lostsun", "textures/entity/stalker_eyes.png");

    public StalkerEntityRenderer(EntityRendererFactory.Context context) {
        super(context, new StalkerModel(context.getPart(EntityModelLayers.PLAYER)), 0.5F);
        // The eyes stay visible in the dark.
        addFeature(new EyesFeatureRenderer<StalkerEntity, StalkerModel>(this) {
            @Override
            public RenderLayer getEyesTexture() {
                return RenderLayer.getEyes(EYES);
            }
        });
    }

    @Override
    public Identifier getTexture(StalkerEntity entity) {
        return SKIN;
    }
}
