package com.holty07.modernminions.client.renderer;

import com.holty07.modernminions.ModernMinions;
import com.holty07.modernminions.entity.MinionEntity;
import net.minecraft.client.model.ZombieModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

public class MinionRenderer extends HumanoidMobRenderer<MinionEntity, ZombieModel<MinionEntity>> {

    // Placeholder: reuse the zombie skin until a custom texture is added
    private static final ResourceLocation TEXTURE =
            ResourceLocation.withDefaultNamespace("textures/entity/zombie/zombie.png");

    public MinionRenderer(EntityRendererProvider.Context context) {
        super(context, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), 0.5f);
    }

    @Override
    public ResourceLocation getTextureLocation(MinionEntity entity) {
        return TEXTURE;
    }
}
