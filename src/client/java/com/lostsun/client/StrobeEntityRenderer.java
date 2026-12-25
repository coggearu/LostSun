package com.lostsun.client;

import com.lostsun.LostSunContent;
import com.lostsun.StrobeEntity;
import net.minecraft.client.render.*;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** A flat 1x1 star that always faces the camera and glows in the dark. */
public class StrobeEntityRenderer extends EntityRenderer<StrobeEntity> {
    private final Identifier texture;

    public StrobeEntityRenderer(EntityRendererFactory.Context context, String name) {
        super(context);
        this.texture = new Identifier("lostsun", "textures/entity/" + name + ".png");
    }

    @Override
    public void render(StrobeEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vertexConsumers, int light) {
        if (entity.isInvisible()) return; // flashing
        if (entity.getType() == LostSunContent.RED_STROBE) {
            RedGlow.render(entity, tickDelta, matrices, vertexConsumers);
        }
        matrices.push();
        float size = entity.getWidth();
        matrices.translate(0.0F, size / 2, 0.0F);
        matrices.multiply(this.dispatcher.getRotation());
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180.0F));
        matrices.scale(size, size, size);
        MatrixStack.Entry entry = matrices.peek();
        VertexConsumer buffer = vertexConsumers.getBuffer(RenderLayer.getEntityTranslucentEmissive(texture));
        vertex(buffer, entry.getPositionMatrix(), entry.getNormalMatrix(), -0.5F, -0.5F, 0, 1);
        vertex(buffer, entry.getPositionMatrix(), entry.getNormalMatrix(), 0.5F, -0.5F, 1, 1);
        vertex(buffer, entry.getPositionMatrix(), entry.getNormalMatrix(), 0.5F, 0.5F, 1, 0);
        vertex(buffer, entry.getPositionMatrix(), entry.getNormalMatrix(), -0.5F, 0.5F, 0, 0);
        matrices.pop();
    }

    private static void vertex(VertexConsumer buffer, Matrix4f position, Matrix3f normal,
                               float x, float y, float u, float v) {
        buffer.vertex(position, x, y, 0.0F)
                .color(255, 255, 255, 255)
                .texture(u, v)
                .overlay(OverlayTexture.DEFAULT_UV)
                .light(LightmapTextureManager.MAX_LIGHT_COORDINATE)
                .normal(normal, 0.0F, 1.0F, 0.0F)
                .next();
    }

    /** The red glow must stay on the walls even when the star itself is off screen. */
    @Override
    public boolean shouldRender(StrobeEntity entity, Frustum frustum, double x, double y, double z) {
        return entity.getType() == LostSunContent.RED_STROBE || super.shouldRender(entity, frustum, x, y, z);
    }

    @Override
    public Identifier getTexture(StrobeEntity entity) {
        return texture;
    }
}
