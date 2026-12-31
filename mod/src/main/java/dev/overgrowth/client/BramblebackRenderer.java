package dev.overgrowth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.overgrowth.Overgrowth;
import dev.overgrowth.plant.Brambleback;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Temporary silhouette using runtime block references until the segmented rig arrives. */
@EventBusSubscriber(modid = Overgrowth.ID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BramblebackRenderer extends EntityRenderer<Brambleback> {
    private final BlockRenderDispatcher blocks;

    @SubscribeEvent
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(Overgrowth.BRAMBLEBACK.get(), BramblebackRenderer::new);
    }

    private BramblebackRenderer(EntityRendererProvider.Context context) {
        super(context);
        blocks = context.getBlockRenderDispatcher();
        shadowRadius = 0.45F;
    }

    @Override
    public ResourceLocation getTextureLocation(Brambleback plant) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    @Override
    public void render(Brambleback plant, float yaw, float partial, PoseStack pose,
                       MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-yaw));
        float collapse = Math.min(1F, (plant.deathTime + partial) / 20F);
        if (plant.deathTime > 0) pose.scale(1, 1 - 0.95F * collapse, 1);
        int overlay = OverlayTexture.pack(0F, plant.hurtTime > 0);
        part(Blocks.MOSS_BLOCK, pose, buffers, light, overlay, 0, .18F, 0, .72F, .55F, .84F);
        part(Blocks.MANGROVE_ROOTS, pose, buffers, light, overlay, 0, .59F, -.18F, .61F, .36F, .54F);
        part(Blocks.SHROOMLIGHT, pose, buffers, light, overlay, 0, .38F, .43F, .36F, .13F, .08F);
        for (int side : new int[]{-1, 1}) {
            part(Blocks.STRIPPED_MANGROVE_LOG, pose, buffers, light, overlay,
                    side * .37F, 0, 0, .2F, .32F, .7F);
        }
        pose.popPose();
        super.render(plant, yaw, partial, pose, buffers, light);
    }

    private void part(Block block, PoseStack pose, MultiBufferSource buffers, int light,
                      int overlay, float x, float y, float z, float w, float h, float d) {
        pose.pushPose();
        pose.translate(x - w / 2, y, z - d / 2);
        pose.scale(w, h, d);
        blocks.renderSingleBlock(block.defaultBlockState(), pose, buffers, light, overlay);
        pose.popPose();
    }
}
