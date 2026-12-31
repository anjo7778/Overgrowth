package dev.overgrowth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.overgrowth.casualties.CasualtyView;
import java.util.Set;
import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.plant.PlantImpact;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Two private rigs shared by all impacts. Never reparent or unhide a bone on a living renderer. */
final class BrambleFragments {
    private record Joint(String name, String[] path, float mass, ModelPart[] chain, ModelPart loose) {}
    private final BramblebackModel poseModel = new BramblebackModel();
    private final BramblebackModel pieces = new BramblebackModel();
    private final List<Joint> joints = new ArrayList<>();

    BrambleFragments() {
        // Positive-health detachable parts, masses and paths from the original Brambleback rig.
        bind(0.09F, "root/mound/claw_front_left_upper/claw_front_left_lower");
        bind(0.09F, "root/mound/claw_front_right_upper/claw_front_right_lower");
        bind(0.09F, "root/mound/claw_back_left_upper/claw_back_left_lower");
        bind(0.09F, "root/mound/claw_back_right_upper/claw_back_right_lower");
        bind(0.56F, "root/mound/spine_1/spine_2");
        bind(0.4F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher");
        bind(0.17F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher/bract_left");
        bind(0.17F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher/bract_right");
        bind(0.1F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher/bract_top");
        bind(0.085F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher/bract_bottom");
        bind(0.781F, "root/mound/spine_1/spine_2/spine_3/sap_bladder");
        bind(0.05F, "root/mound/spine_1/quill_1_left");
        bind(0.05F, "root/mound/spine_1/quill_1_right");
        bind(0.06F, "root/mound/spine_1/spine_2/quill_2_mid");
        bind(0.05F, "root/mound/spine_1/spine_2/quill_2_left");
        bind(0.05F, "root/mound/spine_1/spine_2/quill_2_right");
        bind(0.06F, "root/mound/spine_1/spine_2/spine_3/quill_3_mid");
        bind(0.05F, "root/mound/spine_1/spine_2/spine_3/quill_3_left");
        bind(0.05F, "root/mound/spine_1/spine_2/spine_3/quill_3_right");
        bind(0.05F, "root/mound/spine_1/spine_2/spine_3/spine_4/quill_4_mid");
        bind(0.02F, "root/mound/spine_1/leaf_low_left");
        bind(0.02F, "root/mound/spine_1/leaf_low_right");
        bind(0.02F, "root/mound/spine_1/spine_2/leaf_high_left");
        bind(0.02F, "root/mound/spine_1/spine_2/leaf_high_right");
        bind(0.14F, "root/mound/cane_left_1");
        bind(0.05F, "root/mound/cane_left_1/quill_cane_left");
        bind(0.02F, "root/mound/cane_left_1/cane_left_2/leaf_cane_left");
        bind(0.12F, "root/mound/cane_right_1");
        bind(0.05F, "root/mound/cane_right_1/quill_cane_right");
        bind(0.02F, "root/mound/cane_right_1/cane_right_2/leaf_cane_right");
    }

    private void bind(float mass, String path) {
        String[] names = path.split("/");
        ModelPart[] chain = new ModelPart[names.length + 1];
        chain[0] = poseModel.rootPart();
        ModelPart piece = pieces.rootPart();
        for (int i = 0; i < names.length; i++) {
            chain[i + 1] = chain[i].getChild(names[i]);
            piece = piece.getChild(names[i]);
        }
        String bone = names[names.length - 1];
        joints.add(new Joint(bone, names, mass, chain, bone.equals("sap_bladder") ? null : piece));
    }

    // The same subtree may appear inside a larger loose piece. Restore all shared state after drawing.
    record Loose(BramblebackModel model, ModelPart part, ModelPart wound, Set<String> losses) {
        void render(PoseStack pose, VertexConsumer out, int light, int overlay) {
            model.visibility(0, losses);
            var original = part.storePose();
            boolean shown = part.visible;
            boolean torn = wound.visible;
            try {
                part.setPos(0, 0, 0);
                part.setRotation(0, 0, 0);
                part.visible = true;
                wound.visible = true;
                part.render(pose, out, light, overlay);
            } finally {
                part.loadPose(original);
                part.visible = shown;
                wound.visible = torn;
            }
        }
    }

    void snapshot(Brambleback plant) { poseModel.snapshot(plant); }

    BrambleCollapse collapse(Brambleback plant, PlantImpact hit) {
        return new BrambleCollapse(plant, hit, poseModel.spine());
    }

    void detach(Brambleback plant, PlantImpact hit, PlantDebris.Burst burst) {
        PoseStack pose = new PoseStack();
        // Match the living renderer's model space before death rotation.
        pose.mulPose(Axis.YP.rotationDegrees(180 - plant.yBodyRot));
        pose.scale(-1, -1, 1);
        pose.translate(0, -1.501, 0);
        var injury = CasualtyView.state(plant);
        Set<String> losses = injury == null ? hit.detached() : injury.lost();
        outer: for (Joint joint : joints) {
            if (!hit.detached().contains(joint.name)) continue;
            // An older severed parent already carried this child away.
            for (int i = 0; i < joint.path.length - 1; i++) {
                String ancestor = joint.path[i];
                if (losses.contains(ancestor) && !hit.detached().contains(ancestor)) continue outer;
            }
            pose.pushPose();
            for (ModelPart bone : joint.chain) bone.translateAndRotate(pose);
            if (joint.loose == null) {
                // bladder_burst locator in Java model coordinates
                pose.translate(0, 3.5 / 16, -1.0 / 16);
            }
            var transform = pose.last().pose();
            Vector3f offset = transform.getTranslation(new Vector3f());
            Vec3 origin = plant.position().add(offset.x, offset.y, offset.z);
            Loose mesh = joint.loose == null ? null : new Loose(pieces, joint.loose,
                    joint.loose.getChild("gore_wound_" + joint.name), losses);
            burst.release(origin, transform.getNormalizedRotation(new Quaternionf()), mesh, joint.mass);
            pose.popPose();
        }
    }
}
