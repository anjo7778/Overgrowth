package dev.overgrowth.client;

import dev.overgrowth.Overgrowth;
import dev.overgrowth.plant.Brambleback;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid = Overgrowth.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BramblebackRenderer extends MobRenderer<Brambleback, BramblebackModel> {
    private static final ResourceLocation[] SKINS = {
        ResourceLocation.fromNamespaceAndPath(Overgrowth.ID, "textures/entity/brambleback_0_pristine.png"),
        ResourceLocation.fromNamespaceAndPath(Overgrowth.ID, "textures/entity/brambleback_1_nicked.png"),
        ResourceLocation.fromNamespaceAndPath(Overgrowth.ID, "textures/entity/brambleback_2_torn.png"),
        ResourceLocation.fromNamespaceAndPath(Overgrowth.ID, "textures/entity/brambleback_3_ruptured.png")
    };

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Overgrowth.BRAMBLEBACK.get(), BramblebackRenderer::new);
    }

    private BramblebackRenderer(EntityRendererProvider.Context context) {
        super(context, new BramblebackModel(), 0.5F);
    }

    static ResourceLocation skin(int stage) {
        return SKINS[stage];
    }

    @Override
    protected float getFlipDegrees(Brambleback plant) {
        return PlantDebris.collapse(plant) == null ? super.getFlipDegrees(plant) : 0F;
    }

    @Override
    public ResourceLocation getTextureLocation(Brambleback plant) {
        return skin(BramblebackModel.stage(plant));
    }
}
