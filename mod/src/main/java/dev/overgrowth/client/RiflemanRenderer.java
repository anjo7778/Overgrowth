package dev.overgrowth.client;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.casualties.CasualtyView;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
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
        layers.removeIf(layer -> layer instanceof ItemInHandLayer<?, ?>);
        addLayer(new ItemInHandLayer<Rifleman, HumanoidModel<Rifleman>>(this, context.getItemInHandRenderer()) {
            @Override
            protected void renderArmWithItem(LivingEntity entity, ItemStack stack, ItemDisplayContext display,
                                             HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light) {
                var injury = CasualtyView.state(entity);
                if (injury != null && injury.lost().contains(arm == HumanoidArm.RIGHT ? "right_arm" : "left_arm")) return;
                super.renderArmWithItem(entity, stack, display, arm, pose, buffers, light);
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(Rifleman soldier) {
        return DefaultPlayerSkin.get(soldier.getUUID()).texture();
    }

    @Override
    protected void setupRotations(Rifleman soldier, PoseStack pose,
                                  float age, float yaw, float partial, float scale) {
        super.setupRotations(soldier, pose, age, yaw, partial, scale);
        model.rightArmPose = soldier.isAggressive() ? HumanoidModel.ArmPose.CROSSBOW_HOLD
                : HumanoidModel.ArmPose.ITEM;
    }
}
