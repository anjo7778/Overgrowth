package dev.sectorfall;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.*;
import net.minecraft.client.renderer.entity.layers.HumanoidArmorLayer;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

@EventBusSubscriber(modid=Sectorfall.ID, bus=EventBusSubscriber.Bus.MOD, value=Dist.CLIENT)
public final class FieldRenderer extends HumanoidMobRenderer<Fighter,HumanoidModel<Fighter>> {
    private final ResourceLocation skin;
    public FieldRenderer(EntityRendererProvider.Context ctx, boolean droid) {
        super(ctx, new Pose(ctx.bakeLayer(droid ? ModelLayers.SKELETON : ModelLayers.PLAYER)), .45f);
        Rig custom=Rig.load(droid);
        ((Pose)model).rig=custom;
        if(custom!=null){skin=custom.texture;return;}
        skin=fallback(droid);
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),ctx.getModelManager()));
    }
    static ResourceLocation fallback(boolean droid){
        return ResourceLocation.withDefaultNamespace(droid?"textures/entity/skeleton/wither_skeleton.png"
                :"textures/entity/player/wide/steve.png");
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Sectorfall.TROOPER.get(), c->new FieldRenderer(c,false));
        e.registerEntityRenderer(Sectorfall.DROID.get(), c->new FieldRenderer(c,true));
    }
    @Override public ResourceLocation getTextureLocation(Fighter unit) {
        Rig rig=((Pose)model).rig;
        return rig==null?skin:rig.texture;
    }

    // Reuse vanilla body parts. Reset shared poses so one casualty never alters the next unit.
    static final class Pose extends HumanoidModel<Fighter> {
        Rig rig;
        boolean settled;
        Pose(ModelPart root) { super(root); }
        @Override public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack stack,
                com.mojang.blaze3d.vertex.VertexConsumer out,int light,int overlay,int color){
            if(rig!=null)rig.render(stack,out,light,settled?
                    net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY:overlay,color);
            else super.renderToBuffer(stack,out,light,overlay,color);
        }
        @Override public void translateToHand(net.minecraft.world.entity.HumanoidArm side,
                com.mojang.blaze3d.vertex.PoseStack stack){
            if(rig==null){super.translateToHand(side,stack);return;}
            rig.hand(stack,side==net.minecraft.world.entity.HumanoidArm.RIGHT);
        }
        @Override public void setupAnim(Fighter f,float walk,float amount,float age,float yaw,float pitch) {
            if(rig!=null){
                settled=f.deathTime>10;
                rig.animate(f,walk,amount,age,yaw,pitch);
                return;
            }
            rightLeg.resetPose(); leftLeg.resetPose(); rightArm.resetPose(); leftArm.resetPose();
            rightArmPose=f.isAlive()?ArmPose.CROSSBOW_HOLD:ArmPose.EMPTY;
            super.setupAnim(f,walk,amount,age,yaw,pitch);
            if (!f.isAlive() && f.lost()!=0) {
                var limb=switch (f.lost()) {
                    case 1 -> leftArm;
                    case 2 -> rightArm;
                    case 3 -> leftLeg;
                    default -> rightLeg;
                };
                float t=Math.min(1,f.deathTime/12f);
                // The vanilla death roll rotates local Y onto the ground plane.
                limb.y += (f.lost()<=2 ? -13 : 12)*t;
                limb.z += (f.lost()%2==0 ? -10 : 10)*t;
                limb.xRot += 1.35f*t;
            }
        }
    }
}
