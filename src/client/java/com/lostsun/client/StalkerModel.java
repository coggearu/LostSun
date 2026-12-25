package com.lostsun.client;

import com.lostsun.StalkerEntity;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.util.math.MathHelper;

/** A normal player model; the head shakes when the stalker is aggressive. */
public class StalkerModel extends PlayerEntityModel<StalkerEntity> {
    public StalkerModel(ModelPart root) {
        super(root, false); // false = wide "Steve" arms
    }

    @Override
    public void setAngles(StalkerEntity entity, float limbAngle, float limbDistance, float animationProgress,
                          float headYaw, float headPitch) {
        super.setAngles(entity, limbAngle, limbDistance, animationProgress, headYaw, headPitch);
        head.roll = 0.0F;
        if (entity.isMad()) {
            head.yaw += MathHelper.sin(animationProgress * 9.0F) * 0.25F;
            head.roll = MathHelper.sin(animationProgress * 13.0F) * 0.2F;
        }
        hat.copyTransform(head);
    }
}
