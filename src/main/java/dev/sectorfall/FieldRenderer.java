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
        skin = ResourceLocation.withDefaultNamespace(droid ? "textures/entity/skeleton/wither_skeleton.png"
                : "textures/entity/player/wide/steve.png");
        addLayer(new HumanoidArmorLayer<>(this,
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_INNER_ARMOR)),
                new HumanoidModel<>(ctx.bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR)),ctx.getModelManager()));
    }
    @SubscribeEvent public static void register(EntityRenderersEvent.RegisterRenderers e) {
        e.registerEntityRenderer(Sectorfall.TROOPER.get(), c->new FieldRenderer(c,false));
        e.registerEntityRenderer(Sectorfall.DROID.get(), c->new FieldRenderer(c,true));
    }
    @Override public ResourceLocation getTextureLocation(Fighter unit) { return skin; }

    // Reuse vanilla body parts. Reset shared poses so one casualty never alters the next unit.
    static final class Pose extends HumanoidModel<Fighter> {
        Pose(ModelPart root) { super(root); }
        @Override public void setupAnim(Fighter f,float walk,float amount,float age,float yaw,float pitch) {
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
