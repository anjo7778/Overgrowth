package dev.overgrowth.client;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.infantry.Rifleman;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Overgrowth.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class RiflemanRenderer extends HumanoidMobRenderer<Rifleman, HumanoidModel<Rifleman>> {
    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Overgrowth.RIFLEMAN.get(), RiflemanRenderer::new);
    }

    private RiflemanRenderer(EntityRendererProvider.Context context) {
        super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(Rifleman soldier) {
        return DefaultPlayerSkin.get(soldier.getUUID()).texture();
    }

    @Override
    protected void setupRotations(Rifleman soldier, com.mojang.blaze3d.vertex.PoseStack pose,
                                  float age, float yaw, float partial, float scale) {
        super.setupRotations(soldier, pose, age, yaw, partial, scale);
        model.rightArmPose = soldier.isAggressive() ? HumanoidModel.ArmPose.CROSSBOW_HOLD
                : HumanoidModel.ArmPose.ITEM;
    }
}
