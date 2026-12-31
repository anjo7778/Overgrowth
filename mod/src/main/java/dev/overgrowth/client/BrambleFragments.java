package dev.overgrowth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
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
    private record Joint(int stage, float mass, ModelPart[] chain, ModelPart loose) {}
    private final BramblebackModel poseModel = new BramblebackModel();
    private final List<Joint> joints = new ArrayList<>();

    BrambleFragments() {
        ModelPart posed = poseModel.rootPart();
        ModelPart pieces = new BramblebackModel().rootPart();
        // First severing stage, mass and bone path from the original Brambleback rig.
        bind(posed, pieces, 1, 0.05F, "root/mound/spine_1/quill_1_right");
        bind(posed, pieces, 1, 0.05F, "root/mound/spine_1/spine_2/spine_3/quill_3_left");
        bind(posed, pieces, 2, 0.06F, "root/mound/spine_1/spine_2/quill_2_mid");
        bind(posed, pieces, 3, 0.05F, "root/mound/spine_1/spine_2/quill_2_left");
        bind(posed, pieces, 2, 0.02F, "root/mound/spine_1/spine_2/leaf_high_right");
        bind(posed, pieces, 3, 0.02F, "root/mound/spine_1/leaf_low_left");
        bind(posed, pieces, 2, 0.1F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher/bract_top");
        bind(posed, pieces, 3, 0.17F, "root/mound/spine_1/spine_2/spine_3/spine_4/launcher/bract_left");
        bind(posed, pieces, 3, 0.781F, "root/mound/spine_1/spine_2/spine_3/sap_bladder");
        bind(posed, pieces, 3, 0.12F, "root/mound/cane_right_1");
    }

    private void bind(ModelPart posed, ModelPart piece, int stage, float mass, String path) {
        String[] names = path.split("/");
        ModelPart[] chain = new ModelPart[names.length + 1];
        chain[0] = posed;
        for (int i = 0; i < names.length; i++) {
            chain[i + 1] = chain[i].getChild(names[i]);
            piece = piece.getChild(names[i]);
        }
        String bone = names[names.length - 1];
        // The snapshot supplies the rotation and pivot. The loose mesh starts at local zero.
        piece.setPos(0, 0, 0);
        piece.setRotation(0, 0, 0);
        piece.getChild("gore_wound_" + bone).visible = true;
        joints.add(new Joint(stage, mass, chain, bone.equals("sap_bladder") ? null : piece));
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
        for (Joint joint : joints) {
            if (joint.stage <= hit.before() || joint.stage > hit.after()) continue;
            pose.pushPose();
            for (ModelPart bone : joint.chain) bone.translateAndRotate(pose);
            if (joint.loose == null) {
                // bladder_burst locator in Java model coordinates
                pose.translate(0, 3.5 / 16, -1.0 / 16);
            }
            var transform = pose.last().pose();
            Vector3f offset = transform.getTranslation(new Vector3f());
            Vec3 origin = plant.position().add(offset.x, offset.y, offset.z);
            burst.release(origin, transform.getNormalizedRotation(new Quaternionf()), joint.loose, joint.mass);
            pose.popPose();
        }
    }
}
