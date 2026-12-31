package dev.overgrowth.client;

import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.casualties.CasualtyView;
import java.util.Set;
import net.minecraft.client.model.EntityModel;
import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

// Derived from the original brambleback.bbmodel and brambleback.rig.json.
// Mask bit n means this bone is visible during damage stage n.
final class BramblebackModel extends EntityModel<Brambleback> {
    private record Bone(ModelPart part, int mask, String loss, boolean stump) {}
    private final List<Bone> controlled = new ArrayList<>();
    private final ModelPart root = geometry().bakeRoot();
    private final ModelPart mound = root.getChild("root").getChild("mound");
    private final ModelPart base = mound.getChild("spine_1");
    private final ModelPart middle = base.getChild("spine_2");
    private final ModelPart neck = middle.getChild("spine_3");
    private final ModelPart tip = neck.getChild("spine_4");
    private final ModelPart launcher = tip.getChild("launcher");
    private final ModelPart[] spine = {base, middle, neck, tip, launcher};
    private final ModelPart frontLeft = mound.getChild("claw_front_left_upper");
    private final ModelPart frontRight = mound.getChild("claw_front_right_upper");
    private final ModelPart backLeft = mound.getChild("claw_back_left_upper");
    private final ModelPart backRight = mound.getChild("claw_back_right_upper");
    private int previous = -1;
    private Set<String> previousLosses = Set.of();

    ModelPart rootPart() { return root; }
    ModelPart[] spine() { return spine; }

    BramblebackModel() {
        Map<String, Integer> masks = new HashMap<>();
        masks.put("gore_wound_claw_front_left_lower", 0);
        masks.put("gore_stump_claw_front_left_lower", 0);
        masks.put("gore_wound_claw_front_right_lower", 0);
        masks.put("gore_stump_claw_front_right_lower", 0);
        masks.put("gore_wound_claw_back_left_lower", 0);
        masks.put("gore_stump_claw_back_left_lower", 0);
        masks.put("gore_wound_claw_back_right_lower", 0);
        masks.put("gore_stump_claw_back_right_lower", 0);
        masks.put("bract_left", 7);
        masks.put("gore_wound_bract_left", 0);
        masks.put("gore_wound_bract_right", 0);
        masks.put("bract_top", 3);
        masks.put("gore_wound_bract_top", 0);
        masks.put("gore_wound_bract_bottom", 0);
        masks.put("gore_wound_thorn_nock", 0);
        masks.put("gore_wound_launcher", 0);
        masks.put("gore_stump_bract_left", 8);
        masks.put("gore_stump_bract_right", 0);
        masks.put("gore_stump_bract_top", 12);
        masks.put("gore_stump_bract_bottom", 0);
        masks.put("gore_stump_thorn_nock", 0);
        masks.put("gore_drip_launcher", 8);
        masks.put("gore_wound_quill_4_mid", 0);
        masks.put("gore_stump_launcher", 0);
        masks.put("gore_stump_quill_4_mid", 0);
        masks.put("sap_bladder", 7);
        masks.put("gore_wound_sap_bladder", 0);
        masks.put("gore_drip_bladder", 4);
        masks.put("gore_wound_quill_3_mid", 0);
        masks.put("quill_3_left", 1);
        masks.put("gore_wound_quill_3_left", 0);
        masks.put("gore_wound_quill_3_right", 0);
        masks.put("gore_stump_sap_bladder", 8);
        masks.put("gore_stump_quill_3_mid", 0);
        masks.put("gore_stump_quill_3_left", 14);
        masks.put("gore_stump_quill_3_right", 0);
        masks.put("gore_drip_spine", 12);
        masks.put("quill_2_mid", 3);
        masks.put("gore_wound_quill_2_mid", 0);
        masks.put("quill_2_left", 7);
        masks.put("gore_wound_quill_2_left", 0);
        masks.put("gore_wound_quill_2_right", 0);
        masks.put("gore_wound_leaf_high_left", 0);
        masks.put("leaf_high_right", 3);
        masks.put("gore_wound_leaf_high_right", 0);
        masks.put("gore_wound_spine_2", 0);
        masks.put("gore_stump_quill_2_mid", 12);
        masks.put("gore_stump_quill_2_left", 8);
        masks.put("gore_stump_quill_2_right", 0);
        masks.put("gore_stump_leaf_high_left", 0);
        masks.put("gore_stump_leaf_high_right", 12);
        masks.put("gore_wound_quill_1_left", 0);
        masks.put("quill_1_right", 1);
        masks.put("gore_wound_quill_1_right", 0);
        masks.put("leaf_low_left", 7);
        masks.put("gore_wound_leaf_low_left", 0);
        masks.put("gore_wound_leaf_low_right", 0);
        masks.put("gore_stump_spine_2", 0);
        masks.put("gore_stump_quill_1_left", 0);
        masks.put("gore_stump_quill_1_right", 14);
        masks.put("gore_stump_leaf_low_left", 8);
        masks.put("gore_stump_leaf_low_right", 0);
        masks.put("gore_wound_leaf_cane_left", 0);
        masks.put("gore_stump_leaf_cane_left", 0);
        masks.put("gore_wound_quill_cane_left", 0);
        masks.put("gore_wound_cane_left_1", 0);
        masks.put("gore_stump_quill_cane_left", 0);
        masks.put("cane_right_1", 7);
        masks.put("gore_wound_leaf_cane_right", 0);
        masks.put("gore_stump_leaf_cane_right", 0);
        masks.put("gore_wound_quill_cane_right", 0);
        masks.put("gore_wound_cane_right_1", 0);
        masks.put("gore_stump_quill_cane_right", 0);
        masks.put("gore_stump_cane_left_1", 0);
        masks.put("gore_stump_cane_right_1", 8);
        masks.put("gore_pool", 8);
        // Some parts (claws and launcher, for example) can be lost without a stage change.
        String prefix = "gore_stump_";
        for (String id : List.copyOf(masks.keySet())) {
            if (id.startsWith(prefix)) masks.putIfAbsent(id.substring(prefix.length()), 15);
        }
        root.y = 24;
        root.getAllParts().forEach(parent -> masks.forEach((name, mask) -> {
            boolean stump = name.startsWith(prefix);
            if (parent.hasChild(name)) controlled.add(new Bone(parent.getChild(name), mask,
                    stump ? name.substring(prefix.length()) : name, stump));
        }));
        visibility(0, Set.of());
    }

    static int stage(Brambleback plant) {
        return plant.damageStage(plant.getHealth());
    }

    void visibility(int stage, Set<String> lost) {
        if (stage == previous && previousLosses.equals(lost)) return;
        for (Bone bone : controlled) {
            bone.part.visible = lost.contains(bone.loss) ? bone.stump : (bone.mask & (1 << stage)) != 0;
        }
        previous = stage;
        previousLosses = lost;
    }

    @Override
    public void setupAnim(Brambleback plant, float stride, float speed, float age, float yaw, float pitch) {
        var injury = CasualtyView.state(plant);
        visibility(stage(plant), injury == null ? Set.of() : injury.lost());
        animate(plant, stride, speed, age, yaw, pitch, plant.isAlive() ? 1F : 0F);
        if (plant.deathTime > 0) {
            BrambleCollapse collapse = PlantDebris.collapse(plant);
            if (collapse != null) collapse.apply(spine, Mth.clamp(age - plant.tickCount, 0F, 1F));
        }
    }

    void snapshot(Brambleback plant) {
        attackTime = plant.getAttackAnim(1);
        animate(plant, plant.walkAnimation.position(), plant.walkAnimation.speed(), plant.tickCount,
                Mth.wrapDegrees(plant.yHeadRot - plant.yBodyRot), plant.getXRot(), 1F);
    }

    private void animate(Brambleback plant, float stride, float speed, float age, float yaw, float pitch,
                         float active) {
        // The renderer shares this model across the swarm. Restore only animated joints.
        mound.resetPose();
        for (ModelPart joint : spine) joint.resetPose();
        float weight = active * Mth.clamp(speed, 0F, 1F);
        float phase = stride * 1.15F;
        float sweep = Mth.cos(phase) * weight;
        float lift = Mth.sin(phase) * weight;
        step(frontLeft, sweep, lift);
        step(backRight, -sweep, lift);
        step(frontRight, sweep, -lift);
        step(backLeft, -sweep, -lift);
        mound.y -= Math.abs(lift) * .48F;
        mound.zRot += sweep * .055F;

        float breath = Mth.sin(age * .115F + plant.getId() * .73F) * active;
        float lunge = Mth.sin(attackTime * Mth.PI) * active;
        base.xRot += breath * .035F + lunge * .24F;
        neck.xRot -= lunge * .14F;
        float turn = Mth.clamp(yaw, -55F, 55F) * Mth.DEG_TO_RAD * active;
        float tilt = Mth.clamp(pitch, -35F, 40F) * Mth.DEG_TO_RAD * active;
        // Each hinge inherits the pitch upstream. At the launcher, body yaw is mostly local Z.
        float parentPitch = base.xRot + middle.xRot;
        turnJoint(neck, parentPitch, turn * .28F);
        parentPitch += neck.xRot;
        turnJoint(tip, parentPitch, turn * .32F);
        tip.xRot += tilt * .3F;
        turnJoint(launcher, parentPitch + tip.xRot, turn * .4F);
        launcher.xRot += tilt * .7F - breath * .035F;
    }

    private static void turnJoint(ModelPart joint, float parentPitch, float yaw) {
        joint.yRot += yaw * Mth.cos(parentPitch);
        joint.zRot -= yaw * Mth.sin(parentPitch);
    }

    private static void step(ModelPart claw, float sweep, float lift) {
        claw.resetPose();
        claw.yRot += sweep * .29F;
        claw.xRot += Math.max(0F, lift) * .26F;
    }

    @Override
    public void renderToBuffer(PoseStack pose, VertexConsumer buffer, int light, int overlay, int color) {
        root.render(pose, buffer, light, overlay, color);
    }

    private static LayerDefinition geometry() {
        MeshDefinition mesh = new MeshDefinition();
        var p0 = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p1 = p0.addOrReplaceChild("mound", CubeListBuilder.create()
                .texOffs(80, 0).addBox(-4F, -3F, -4F, 8F, 3F, 8F)
                .texOffs(0, 25).addBox(-3F, -5F, -3F, 6F, 2F, 6F),
                PartPose.offsetAndRotation(0F, 0F, 5F, 0F, 0F, 0F));
        var p2 = p1.addOrReplaceChild("claw_front_left_upper", CubeListBuilder.create()
                .texOffs(24, 25).addBox(-1.5F, -1F, -5F, 3F, 2F, 6F),
                PartPose.offsetAndRotation(3F, -2F, -3F, -0.383972F, -0.733038F, 0F));
        var p3 = p2.addOrReplaceChild("claw_front_left_lower", CubeListBuilder.create()
                .texOffs(52, 33).addBox(-1F, -1F, -4F, 2F, 2F, 4F)
                .texOffs(44, 67).addBox(-0.5F, -0.5F, -6F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p4 = p3.addOrReplaceChild("gore_wound_claw_front_left_lower", CubeListBuilder.create()
                .texOffs(22, 71).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F)
                .texOffs(28, 71).addBox(-1F, 0F, 0F, 2F, 0F, 3F)
                .texOffs(28, 57).addBox(0F, -1F, 0F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p5 = p2.addOrReplaceChild("gore_stump_claw_front_left_lower", CubeListBuilder.create()
                .texOffs(6, 71).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F)
                .texOffs(12, 71).addBox(-1F, 0F, -3F, 2F, 0F, 3F)
                .texOffs(22, 57).addBox(0F, -1F, -3F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p6 = p1.addOrReplaceChild("claw_front_right_upper", CubeListBuilder.create()
                .texOffs(42, 25).addBox(-1.5F, -1F, -5F, 3F, 2F, 6F),
                PartPose.offsetAndRotation(-3F, -2F, -3F, -0.383972F, 0.628319F, 0F));
        var p7 = p6.addOrReplaceChild("claw_front_right_lower", CubeListBuilder.create()
                .texOffs(64, 33).addBox(-1F, -1F, -4F, 2F, 2F, 4F)
                .texOffs(50, 67).addBox(-0.5F, -0.5F, -6F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p8 = p7.addOrReplaceChild("gore_wound_claw_front_right_lower", CubeListBuilder.create()
                .texOffs(54, 71).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F)
                .texOffs(60, 71).addBox(-1F, 0F, 0F, 2F, 0F, 3F)
                .texOffs(40, 57).addBox(0F, -1F, 0F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p9 = p6.addOrReplaceChild("gore_stump_claw_front_right_lower", CubeListBuilder.create()
                .texOffs(38, 71).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F)
                .texOffs(44, 71).addBox(-1F, 0F, -3F, 2F, 0F, 3F)
                .texOffs(34, 57).addBox(0F, -1F, -3F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p10 = p1.addOrReplaceChild("claw_back_left_upper", CubeListBuilder.create()
                .texOffs(60, 25).addBox(-1.5F, -1F, -5F, 3F, 2F, 6F),
                PartPose.offsetAndRotation(3F, -2F, 3F, -0.383972F, -2.234021F, 0F));
        var p11 = p10.addOrReplaceChild("claw_back_left_lower", CubeListBuilder.create()
                .texOffs(76, 33).addBox(-1F, -1F, -4F, 2F, 2F, 4F)
                .texOffs(56, 67).addBox(-0.5F, -0.5F, -6F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p12 = p11.addOrReplaceChild("gore_wound_claw_back_left_lower", CubeListBuilder.create()
                .texOffs(86, 71).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F)
                .texOffs(92, 71).addBox(-1F, 0F, 0F, 2F, 0F, 3F)
                .texOffs(52, 57).addBox(0F, -1F, 0F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p13 = p10.addOrReplaceChild("gore_stump_claw_back_left_lower", CubeListBuilder.create()
                .texOffs(70, 71).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F)
                .texOffs(76, 71).addBox(-1F, 0F, -3F, 2F, 0F, 3F)
                .texOffs(46, 57).addBox(0F, -1F, -3F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p14 = p1.addOrReplaceChild("claw_back_right_upper", CubeListBuilder.create()
                .texOffs(78, 25).addBox(-1.5F, -1F, -5F, 3F, 2F, 6F),
                PartPose.offsetAndRotation(-3F, -2F, 3F, -0.383972F, 2.443461F, 0F));
        var p15 = p14.addOrReplaceChild("claw_back_right_lower", CubeListBuilder.create()
                .texOffs(88, 33).addBox(-1F, -1F, -4F, 2F, 2F, 4F)
                .texOffs(62, 67).addBox(-0.5F, -0.5F, -6F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p16 = p15.addOrReplaceChild("gore_wound_claw_back_right_lower", CubeListBuilder.create()
                .texOffs(118, 71).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F)
                .texOffs(0, 74).addBox(-1F, 0F, 0F, 2F, 0F, 3F)
                .texOffs(64, 57).addBox(0F, -1F, 0F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p17 = p14.addOrReplaceChild("gore_stump_claw_back_right_lower", CubeListBuilder.create()
                .texOffs(102, 71).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F)
                .texOffs(108, 71).addBox(-1F, 0F, -3F, 2F, 0F, 3F)
                .texOffs(58, 57).addBox(0F, -1F, -3F, 0F, 2F, 3F),
                PartPose.offsetAndRotation(0F, 0F, -5F, 1.012291F, 0F, 0F));
        var p18 = p1.addOrReplaceChild("spine_1", CubeListBuilder.create()
                .texOffs(60, 0).addBox(-2.5F, -6F, -2.5F, 5F, 7F, 5F),
                PartPose.offsetAndRotation(0F, -4F, 0F, -0.383972F, 0F, 0F));
        var p19 = p18.addOrReplaceChild("spine_2", CubeListBuilder.create()
                .texOffs(112, 0).addBox(-2F, -6F, -2F, 4F, 7F, 4F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 0.593412F, 0F, 0F));
        var p20 = p19.addOrReplaceChild("spine_3", CubeListBuilder.create()
                .texOffs(32, 14).addBox(-2F, -5F, -2F, 4F, 6F, 4F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 0.785398F, 0F, 0F));
        var p21 = p20.addOrReplaceChild("spine_4", CubeListBuilder.create()
                .texOffs(68, 14).addBox(-1.5F, -5F, -1.5F, 3F, 6F, 3F),
                PartPose.offsetAndRotation(0F, -5F, 0F, 0.663225F, 0F, 0F));
        var p22 = p21.addOrReplaceChild("launcher", CubeListBuilder.create()
                .texOffs(80, 14).addBox(-2F, -2F, -4F, 4F, 4F, 5F),
                PartPose.offsetAndRotation(0F, -5F, 0F, -1.658063F, 0F, 0F));
        var p23 = p22.addOrReplaceChild("bract_left", CubeListBuilder.create()
                .texOffs(0, 14).addBox(-0.5F, -2F, -7F, 1F, 4F, 7F)
                .texOffs(64, 46).addBox(-0.5F, -1F, -10F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(2.5F, 0F, -3F, 0F, -0.226893F, 0F));
        var p24 = p23.addOrReplaceChild("gore_wound_bract_left", CubeListBuilder.create()
                .texOffs(4, 67).addBox(-0.5F, -1.5F, -0.25F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p25 = p22.addOrReplaceChild("bract_right", CubeListBuilder.create()
                .texOffs(16, 14).addBox(-0.5F, -2F, -7F, 1F, 4F, 7F)
                .texOffs(72, 46).addBox(-0.5F, -1F, -10F, 1F, 2F, 3F),
                PartPose.offsetAndRotation(-2.5F, 0F, -3F, 0F, 0.226893F, 0F));
        var p26 = p25.addOrReplaceChild("gore_wound_bract_right", CubeListBuilder.create()
                .texOffs(12, 67).addBox(-0.5F, -1.5F, -0.25F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p27 = p22.addOrReplaceChild("bract_top", CubeListBuilder.create()
                .texOffs(0, 33).addBox(-1.5F, -0.5F, -6F, 3F, 1F, 6F)
                .texOffs(68, 67).addBox(-0.5F, -0.5F, -8F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, -2.5F, -3F, -0.279253F, 0F, 0F));
        var p28 = p27.addOrReplaceChild("gore_wound_bract_top", CubeListBuilder.create()
                .texOffs(24, 80).addBox(-1.5F, -0.5F, -0.25F, 3F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p29 = p22.addOrReplaceChild("bract_bottom", CubeListBuilder.create()
                .texOffs(100, 33).addBox(-1.5F, -0.5F, -5F, 3F, 1F, 5F)
                .texOffs(74, 67).addBox(-0.5F, -0.5F, -7F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, 2.5F, -3F, 0.279253F, 0F, 0F));
        var p30 = p29.addOrReplaceChild("gore_wound_bract_bottom", CubeListBuilder.create()
                .texOffs(40, 80).addBox(-1.5F, -0.5F, -0.25F, 3F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p31 = p22.addOrReplaceChild("thorn_nock", CubeListBuilder.create()
                .texOffs(18, 33).addBox(-1F, -1F, -5F, 2F, 2F, 5F)
                .texOffs(96, 25).addBox(-0.5F, -0.5F, -12F, 1F, 1F, 7F),
                PartPose.offsetAndRotation(0F, 0F, -4F, 0F, 0F, 0F));
        var p32 = p31.addOrReplaceChild("gore_wound_thorn_nock", CubeListBuilder.create()
                .texOffs(56, 74).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p33 = p22.addOrReplaceChild("tendril_left_1", CubeListBuilder.create()
                .texOffs(116, 33).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 5F),
                PartPose.offsetAndRotation(2F, -1F, 0F, 0.488692F, 0.698132F, 0F));
        var p34 = p33.addOrReplaceChild("tendril_left_2", CubeListBuilder.create()
                .texOffs(80, 46).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 5F, 1.082104F, 0F, 0F));
        var p35 = p22.addOrReplaceChild("tendril_right_1", CubeListBuilder.create()
                .texOffs(0, 40).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 5F),
                PartPose.offsetAndRotation(-2F, -1F, 0F, 0.488692F, -0.698132F, 0F));
        var p36 = p35.addOrReplaceChild("tendril_right_2", CubeListBuilder.create()
                .texOffs(90, 46).addBox(-0.5F, -0.5F, 0F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 5F, 1.082104F, 0F, 0F));
        var p37 = p22.addOrReplaceChild("gore_wound_launcher", CubeListBuilder.create()
                .texOffs(120, 62).addBox(-1.5F, -1.5F, -0.25F, 3F, 3F, 1F)
                .texOffs(38, 74).addBox(-1.5F, 0F, 0F, 3F, 0F, 3F)
                .texOffs(58, 46).addBox(0F, -1.5F, 0F, 0F, 3F, 3F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p38 = p22.addOrReplaceChild("gore_stump_bract_left", CubeListBuilder.create()
                .texOffs(0, 67).addBox(-0.5F, -1.5F, -0.75F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(2.5F, 0F, -3F, 0F, -0.226893F, 0F));
        var p39 = p22.addOrReplaceChild("gore_stump_bract_right", CubeListBuilder.create()
                .texOffs(8, 67).addBox(-0.5F, -1.5F, -0.75F, 1F, 3F, 1F),
                PartPose.offsetAndRotation(-2.5F, 0F, -3F, 0F, 0.226893F, 0F));
        var p40 = p22.addOrReplaceChild("gore_stump_bract_top", CubeListBuilder.create()
                .texOffs(16, 80).addBox(-1.5F, -0.5F, -0.75F, 3F, 1F, 1F),
                PartPose.offsetAndRotation(0F, -2.5F, -3F, -0.279253F, 0F, 0F));
        var p41 = p22.addOrReplaceChild("gore_stump_bract_bottom", CubeListBuilder.create()
                .texOffs(32, 80).addBox(-1.5F, -0.5F, -0.75F, 3F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 2.5F, -3F, 0.279253F, 0F, 0F));
        var p42 = p22.addOrReplaceChild("gore_stump_thorn_nock", CubeListBuilder.create()
                .texOffs(50, 74).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, -4F, 0F, 0F, 0F));
        var p43 = p22.addOrReplaceChild("gore_drip_launcher", CubeListBuilder.create()
                .texOffs(16, 67).addBox(-0.5F, 0F, -0.5F, 1F, 3F, 1F)
                .texOffs(20, 67).addBox(-1F, 2.5F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(0F, 2F, -3F, 0F, 0F, 0F));
        var p44 = p21.addOrReplaceChild("quill_4_mid", CubeListBuilder.create()
                .texOffs(88, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(116, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, -2.5F, 1.5F, 0.244346F, 0F, 0F));
        var p45 = p44.addOrReplaceChild("gore_wound_quill_4_mid", CubeListBuilder.create()
                .texOffs(60, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p46 = p21.addOrReplaceChild("gore_stump_launcher", CubeListBuilder.create()
                .texOffs(112, 62).addBox(-1.5F, -1.5F, -0.75F, 3F, 3F, 1F)
                .texOffs(26, 74).addBox(-1.5F, 0F, -3F, 3F, 0F, 3F)
                .texOffs(52, 46).addBox(0F, -1.5F, -3F, 0F, 3F, 3F),
                PartPose.offsetAndRotation(0F, -5F, 0F, -1.658063F, 0F, 0F));
        var p47 = p21.addOrReplaceChild("gore_stump_quill_4_mid", CubeListBuilder.create()
                .texOffs(54, 77).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -2.5F, 1.5F, 0.244346F, 0F, 0F));
        var p48 = p20.addOrReplaceChild("sap_bladder", CubeListBuilder.create()
                .texOffs(4, 62).addBox(-1F, -0.5F, -2F, 2F, 2F, 2F)
                .texOffs(48, 14).addBox(-2.5F, 1F, -3.5F, 5F, 5F, 5F)
                .texOffs(12, 62).addBox(-1.5F, 6F, -2.5F, 3F, 1F, 3F),
                PartPose.offsetAndRotation(0F, -2F, -2F, -0.994838F, 0F, 0F));
        var p49 = p48.addOrReplaceChild("gore_wound_sap_bladder", CubeListBuilder.create()
                .texOffs(74, 74).addBox(-1F, -0.75F, -1F, 2F, 1F, 2F)
                .texOffs(82, 74).addBox(-1F, -3F, 0F, 2F, 3F, 0F)
                .texOffs(106, 57).addBox(0F, -3F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p50 = p48.addOrReplaceChild("gore_drip_bladder", CubeListBuilder.create()
                .texOffs(12, 80).addBox(-0.5F, 0F, -0.5F, 1F, 2F, 1F)
                .texOffs(36, 67).addBox(-1F, 1.5F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-1F, 7F, -1F, 0F, 0F, 0F));
        var p51 = p20.addOrReplaceChild("quill_3_mid", CubeListBuilder.create()
                .texOffs(64, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(110, 46).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, -2F, 2F, 0.314159F, 0F, 0F));
        var p52 = p51.addOrReplaceChild("gore_wound_quill_3_mid", CubeListBuilder.create()
                .texOffs(24, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p53 = p20.addOrReplaceChild("quill_3_left", CubeListBuilder.create()
                .texOffs(72, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(104, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(1.5F, -1F, 2F, 0.20944F, 0.785398F, 0F));
        var p54 = p53.addOrReplaceChild("gore_wound_quill_3_left", CubeListBuilder.create()
                .texOffs(36, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p55 = p20.addOrReplaceChild("quill_3_right", CubeListBuilder.create()
                .texOffs(80, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(110, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(-1.5F, -3.5F, 2F, 0.20944F, -0.785398F, 0F));
        var p56 = p55.addOrReplaceChild("gore_wound_quill_3_right", CubeListBuilder.create()
                .texOffs(48, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p57 = p20.addOrReplaceChild("gore_stump_sap_bladder", CubeListBuilder.create()
                .texOffs(62, 74).addBox(-1F, -0.25F, -1F, 2F, 1F, 2F)
                .texOffs(70, 74).addBox(-1F, 0F, 0F, 2F, 3F, 0F)
                .texOffs(102, 57).addBox(0F, 0F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(0F, -2F, -2F, -0.994838F, 0F, 0F));
        var p58 = p20.addOrReplaceChild("gore_stump_quill_3_mid", CubeListBuilder.create()
                .texOffs(18, 77).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -2F, 2F, 0.314159F, 0F, 0F));
        var p59 = p20.addOrReplaceChild("gore_stump_quill_3_left", CubeListBuilder.create()
                .texOffs(30, 77).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(1.5F, -1F, 2F, 0.20944F, 0.785398F, 0F));
        var p60 = p20.addOrReplaceChild("gore_stump_quill_3_right", CubeListBuilder.create()
                .texOffs(42, 77).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(-1.5F, -3.5F, 2F, 0.20944F, -0.785398F, 0F));
        var p61 = p20.addOrReplaceChild("gore_drip_spine", CubeListBuilder.create()
                .texOffs(0, 62).addBox(-0.5F, 0F, -0.5F, 1F, 4F, 1F)
                .texOffs(28, 67).addBox(-1F, 3.5F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-1F, -4F, -1.5F, -0.994838F, 0F, 0F));
        var p62 = p19.addOrReplaceChild("quill_2_mid", CubeListBuilder.create()
                .texOffs(40, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(100, 46).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 4F),
                PartPose.offsetAndRotation(0F, -4.5F, 2F, 0.488692F, 0F, 0F));
        var p63 = p62.addOrReplaceChild("gore_wound_quill_2_mid", CubeListBuilder.create()
                .texOffs(116, 74).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p64 = p19.addOrReplaceChild("quill_2_left", CubeListBuilder.create()
                .texOffs(48, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(92, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(1.5F, -1.5F, 2F, 0.349066F, 0.610865F, 0F));
        var p65 = p64.addOrReplaceChild("gore_wound_quill_2_left", CubeListBuilder.create()
                .texOffs(0, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p66 = p19.addOrReplaceChild("quill_2_right", CubeListBuilder.create()
                .texOffs(56, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(98, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(-1.5F, -2F, 2F, 0.349066F, -0.610865F, 0F));
        var p67 = p66.addOrReplaceChild("gore_wound_quill_2_right", CubeListBuilder.create()
                .texOffs(12, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p68 = p19.addOrReplaceChild("leaf_high_left", CubeListBuilder.create()
                .texOffs(68, 40).addBox(-4F, 0F, -6F, 8F, 0F, 6F),
                PartPose.offsetAndRotation(2F, -4F, 0F, -0.488692F, -1.745329F, 0F));
        var p69 = p68.addOrReplaceChild("leaf_high_left_tip", CubeListBuilder.create()
                .texOffs(52, 52).addBox(-4F, 0F, -5F, 8F, 0F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0.733038F, 0F, 0F));
        var p70 = p68.addOrReplaceChild("gore_wound_leaf_high_left", CubeListBuilder.create()
                .texOffs(68, 80).addBox(-0.5F, -0.5F, -0.25F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p71 = p19.addOrReplaceChild("leaf_high_right", CubeListBuilder.create()
                .texOffs(96, 40).addBox(-4F, 0F, -6F, 8F, 0F, 6F),
                PartPose.offsetAndRotation(-2F, -3F, 0F, -0.523599F, 1.605703F, 0F));
        var p72 = p71.addOrReplaceChild("leaf_high_right_tip", CubeListBuilder.create()
                .texOffs(78, 52).addBox(-4F, 0F, -5F, 8F, 0F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0.785398F, 0F, 0F));
        var p73 = p71.addOrReplaceChild("gore_wound_leaf_high_right", CubeListBuilder.create()
                .texOffs(76, 80).addBox(-0.5F, -0.5F, -0.25F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p74 = p19.addOrReplaceChild("gore_wound_spine_2", CubeListBuilder.create()
                .texOffs(86, 57).addBox(-2F, -0.25F, -2F, 4F, 1F, 4F)
                .texOffs(18, 74).addBox(-2F, 0F, 0F, 4F, 3F, 0F)
                .texOffs(44, 33).addBox(0F, 0F, -2F, 0F, 3F, 4F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p75 = p19.addOrReplaceChild("gore_stump_quill_2_mid", CubeListBuilder.create()
                .texOffs(110, 74).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -4.5F, 2F, 0.488692F, 0F, 0F));
        var p76 = p19.addOrReplaceChild("gore_stump_quill_2_left", CubeListBuilder.create()
                .texOffs(122, 74).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(1.5F, -1.5F, 2F, 0.349066F, 0.610865F, 0F));
        var p77 = p19.addOrReplaceChild("gore_stump_quill_2_right", CubeListBuilder.create()
                .texOffs(6, 77).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(-1.5F, -2F, 2F, 0.349066F, -0.610865F, 0F));
        var p78 = p19.addOrReplaceChild("gore_stump_leaf_high_left", CubeListBuilder.create()
                .texOffs(64, 80).addBox(-0.5F, -0.5F, -0.75F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(2F, -4F, 0F, -0.488692F, -1.745329F, 0F));
        var p79 = p19.addOrReplaceChild("gore_stump_leaf_high_right", CubeListBuilder.create()
                .texOffs(72, 80).addBox(-0.5F, -0.5F, -0.75F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(-2F, -3F, 0F, -0.523599F, 1.605703F, 0F));
        var p80 = p18.addOrReplaceChild("quill_1_left", CubeListBuilder.create()
                .texOffs(24, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(80, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(1.5F, -4F, 2.5F, 0.349066F, 0.436332F, 0F));
        var p81 = p80.addOrReplaceChild("gore_wound_quill_1_left", CubeListBuilder.create()
                .texOffs(92, 74).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p82 = p18.addOrReplaceChild("quill_1_right", CubeListBuilder.create()
                .texOffs(32, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(86, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(-1.5F, -2.5F, 2.5F, 0.349066F, -0.436332F, 0F));
        var p83 = p82.addOrReplaceChild("gore_wound_quill_1_right", CubeListBuilder.create()
                .texOffs(104, 74).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p84 = p18.addOrReplaceChild("leaf_low_left", CubeListBuilder.create()
                .texOffs(12, 40).addBox(-4F, 0F, -6F, 8F, 0F, 6F),
                PartPose.offsetAndRotation(2.4F, -3F, -1F, -0.314159F, -1.082104F, 0F));
        var p85 = p84.addOrReplaceChild("leaf_low_left_tip", CubeListBuilder.create()
                .texOffs(0, 52).addBox(-4F, 0F, -5F, 8F, 0F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0.593412F, 0F, 0F));
        var p86 = p84.addOrReplaceChild("gore_wound_leaf_low_left", CubeListBuilder.create()
                .texOffs(52, 80).addBox(-0.5F, -0.5F, -0.25F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p87 = p18.addOrReplaceChild("leaf_low_right", CubeListBuilder.create()
                .texOffs(40, 40).addBox(-4F, 0F, -6F, 8F, 0F, 6F),
                PartPose.offsetAndRotation(-2.4F, -2F, -1F, -0.20944F, 1.22173F, 0F));
        var p88 = p87.addOrReplaceChild("leaf_low_right_tip", CubeListBuilder.create()
                .texOffs(26, 52).addBox(-4F, 0F, -5F, 8F, 0F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0.523599F, 0F, 0F));
        var p89 = p87.addOrReplaceChild("gore_wound_leaf_low_right", CubeListBuilder.create()
                .texOffs(60, 80).addBox(-0.5F, -0.5F, -0.25F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p90 = p18.addOrReplaceChild("gore_stump_spine_2", CubeListBuilder.create()
                .texOffs(70, 57).addBox(-2F, -0.75F, -2F, 4F, 1F, 4F)
                .texOffs(10, 74).addBox(-2F, -3F, 0F, 4F, 3F, 0F)
                .texOffs(36, 33).addBox(0F, -3F, -2F, 0F, 3F, 4F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 0.593412F, 0F, 0F));
        var p91 = p18.addOrReplaceChild("gore_stump_quill_1_left", CubeListBuilder.create()
                .texOffs(86, 74).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(1.5F, -4F, 2.5F, 0.349066F, 0.436332F, 0F));
        var p92 = p18.addOrReplaceChild("gore_stump_quill_1_right", CubeListBuilder.create()
                .texOffs(98, 74).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(-1.5F, -2.5F, 2.5F, 0.349066F, -0.436332F, 0F));
        var p93 = p18.addOrReplaceChild("gore_stump_leaf_low_left", CubeListBuilder.create()
                .texOffs(48, 80).addBox(-0.5F, -0.5F, -0.75F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(2.4F, -3F, -1F, -0.314159F, -1.082104F, 0F));
        var p94 = p18.addOrReplaceChild("gore_stump_leaf_low_right", CubeListBuilder.create()
                .texOffs(56, 80).addBox(-0.5F, -0.5F, -0.75F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(-2.4F, -2F, -1F, -0.20944F, 1.22173F, 0F));
        var p95 = p1.addOrReplaceChild("cane_left_1", CubeListBuilder.create()
                .texOffs(98, 14).addBox(-1F, -6F, -1F, 2F, 7F, 2F),
                PartPose.offsetAndRotation(3F, -3F, 1F, -0.314159F, 0F, 0.593412F));
        var p96 = p95.addOrReplaceChild("cane_left_2", CubeListBuilder.create()
                .texOffs(112, 25).addBox(-0.5F, -6.5F, -0.5F, 1F, 7F, 1F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 1.082104F, 0F, -0.237365F));
        var p97 = p96.addOrReplaceChild("cane_left_3", CubeListBuilder.create()
                .texOffs(124, 40).addBox(-0.5F, -4.5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -6F, 0F, 0.959931F, 0F, 0F));
        var p98 = p96.addOrReplaceChild("leaf_cane_left", CubeListBuilder.create()
                .texOffs(0, 46).addBox(-3F, 0F, -6F, 6F, 0F, 6F),
                PartPose.offsetAndRotation(0.5F, -2F, 0F, 0F, -1.396263F, 0F));
        var p99 = p98.addOrReplaceChild("leaf_cane_left_tip", CubeListBuilder.create()
                .texOffs(104, 52).addBox(-3F, 0F, -5F, 6F, 0F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0.436332F, 0F, 0F));
        var p100 = p98.addOrReplaceChild("gore_wound_leaf_cane_left", CubeListBuilder.create()
                .texOffs(84, 80).addBox(-0.5F, -0.5F, -0.25F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p101 = p96.addOrReplaceChild("gore_stump_leaf_cane_left", CubeListBuilder.create()
                .texOffs(80, 80).addBox(-0.5F, -0.5F, -0.75F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0.5F, -2F, 0F, 0F, -1.396263F, 0F));
        var p102 = p95.addOrReplaceChild("quill_cane_left", CubeListBuilder.create()
                .texOffs(96, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(122, 67).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, -4F, 1F, 0.436332F, 0.349066F, 0F));
        var p103 = p102.addOrReplaceChild("gore_wound_quill_cane_left", CubeListBuilder.create()
                .texOffs(96, 77).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p104 = p95.addOrReplaceChild("gore_wound_cane_left_1", CubeListBuilder.create()
                .texOffs(78, 77).addBox(-1F, -0.25F, -1F, 2F, 1F, 2F)
                .texOffs(86, 77).addBox(-1F, 0F, 0F, 2F, 3F, 0F)
                .texOffs(114, 57).addBox(0F, 0F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p105 = p95.addOrReplaceChild("gore_stump_quill_cane_left", CubeListBuilder.create()
                .texOffs(90, 77).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -4F, 1F, 0.436332F, 0.349066F, 0F));
        var p106 = p1.addOrReplaceChild("cane_right_1", CubeListBuilder.create()
                .texOffs(116, 25).addBox(-1F, -5F, -1F, 2F, 6F, 2F),
                PartPose.offsetAndRotation(-3F, -3F, 1F, -0.314159F, 0F, -0.698132F));
        var p107 = p106.addOrReplaceChild("cane_right_2", CubeListBuilder.create()
                .texOffs(32, 33).addBox(-0.5F, -5.5F, -0.5F, 1F, 6F, 1F),
                PartPose.offsetAndRotation(0F, -5F, 0F, 1.082104F, 0F, 0.279253F));
        var p108 = p107.addOrReplaceChild("cane_right_3", CubeListBuilder.create()
                .texOffs(24, 46).addBox(-0.5F, -4.5F, -0.5F, 1F, 5F, 1F),
                PartPose.offsetAndRotation(0F, -5F, 0F, 0.959931F, 0F, 0F));
        var p109 = p107.addOrReplaceChild("leaf_cane_right", CubeListBuilder.create()
                .texOffs(28, 46).addBox(-3F, 0F, -6F, 6F, 0F, 6F),
                PartPose.offsetAndRotation(-0.5F, -2F, 0F, 0F, 1.396263F, 0F));
        var p110 = p109.addOrReplaceChild("leaf_cane_right_tip", CubeListBuilder.create()
                .texOffs(0, 57).addBox(-3F, 0F, -5F, 6F, 0F, 5F),
                PartPose.offsetAndRotation(0F, 0F, -6F, 0.436332F, 0F, 0F));
        var p111 = p109.addOrReplaceChild("gore_wound_leaf_cane_right", CubeListBuilder.create()
                .texOffs(92, 80).addBox(-0.5F, -0.5F, -0.25F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p112 = p107.addOrReplaceChild("gore_stump_leaf_cane_right", CubeListBuilder.create()
                .texOffs(88, 80).addBox(-0.5F, -0.5F, -0.75F, 1F, 1F, 1F),
                PartPose.offsetAndRotation(-0.5F, -2F, 0F, 0F, 1.396263F, 0F));
        var p113 = p106.addOrReplaceChild("quill_cane_right", CubeListBuilder.create()
                .texOffs(104, 62).addBox(-1F, -1F, -0.5F, 2F, 2F, 2F)
                .texOffs(0, 71).addBox(-0.5F, -0.5F, 1.5F, 1F, 1F, 2F),
                PartPose.offsetAndRotation(0F, -3F, 1F, 0.436332F, -0.349066F, 0F));
        var p114 = p113.addOrReplaceChild("gore_wound_quill_cane_right", CubeListBuilder.create()
                .texOffs(6, 80).addBox(-1F, -1F, -0.75F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p115 = p106.addOrReplaceChild("gore_wound_cane_right_1", CubeListBuilder.create()
                .texOffs(114, 77).addBox(-1F, -0.25F, -1F, 2F, 1F, 2F)
                .texOffs(122, 77).addBox(-1F, 0F, 0F, 2F, 3F, 0F)
                .texOffs(122, 57).addBox(0F, 0F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        var p116 = p106.addOrReplaceChild("gore_stump_quill_cane_right", CubeListBuilder.create()
                .texOffs(0, 80).addBox(-1F, -1F, -0.25F, 2F, 2F, 1F),
                PartPose.offsetAndRotation(0F, -3F, 1F, 0.436332F, -0.349066F, 0F));
        var p117 = p1.addOrReplaceChild("gore_stump_cane_left_1", CubeListBuilder.create()
                .texOffs(66, 77).addBox(-1F, -0.75F, -1F, 2F, 1F, 2F)
                .texOffs(74, 77).addBox(-1F, -3F, 0F, 2F, 3F, 0F)
                .texOffs(110, 57).addBox(0F, -3F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(3F, -3F, 1F, -0.314159F, 0F, 0.593412F));
        var p118 = p1.addOrReplaceChild("gore_stump_cane_right_1", CubeListBuilder.create()
                .texOffs(102, 77).addBox(-1F, -0.75F, -1F, 2F, 1F, 2F)
                .texOffs(110, 77).addBox(-1F, -3F, 0F, 2F, 3F, 0F)
                .texOffs(118, 57).addBox(0F, -3F, -1F, 0F, 3F, 2F),
                PartPose.offsetAndRotation(-3F, -3F, 1F, -0.314159F, 0F, -0.698132F));
        var p119 = p0.addOrReplaceChild("gore_pool", CubeListBuilder.create()
                .texOffs(0, 0).addBox(-8F, -0.05F, -7F, 16F, 0F, 14F),
                PartPose.offsetAndRotation(0F, 0F, 0F, 0F, 0F, 0F));
        return LayerDefinition.create(mesh, 128, 128);
    }
}
