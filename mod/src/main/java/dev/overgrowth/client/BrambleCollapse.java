package dev.overgrowth.client;

import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.plant.PlantImpact;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.util.UUID;

/** Short rooted collapse in Java model coordinates (pixels, positive Y down).
 * The mound stays fixed. The four spine segments carry the launcher and attached foliage. */
final class BrambleCollapse {
    private static final float RAD = Mth.DEG_TO_RAD;
    private static final int SUBSTEPS = 3;
    private static final float DT = 1F / SUBSTEPS;
    private static final class Link {
        final float mass, radius;
        final Vector3f center;
        final Vector3f minimum, maximum;
        final Vector3f pivot = new Vector3f();
        final Vector3f worldCenter = new Vector3f();
        final Quaternionf orientation = new Quaternionf();
        final Vector3f rest = new Vector3f();
        final Vector3f previous = new Vector3f();
        final Vector3f angle = new Vector3f();
        final Vector3f velocity = new Vector3f();
        final Vector3f anchor = new Vector3f();

        Link(float mass, float radius, float y, float z, int lowX, int highX, int limitY, int limitZ) {
            this.mass = mass;
            this.radius = radius;
            center = new Vector3f(0, y, z);
            minimum = new Vector3f(lowX, -limitY, -limitZ).mul(RAD);
            maximum = new Vector3f(highX, limitY, limitZ).mul(RAD);
        }

        void constrain() {
            for (int axis = 0; axis < 3; axis++) {
                float raw = angle.get(axis);
                float bounded = Mth.clamp(raw, minimum.get(axis), maximum.get(axis));
                if (bounded != raw) {
                    angle.setComponent(axis, bounded);
                    velocity.setComponent(axis, -.12F * velocity.get(axis));
                }
            }
        }
    }

    // Joint limits are relative to the exported rest pose. Blockbench X and Y signs are reversed.
    private final Link[] links = {
            new Link(.875F, 2.5F, -2.5F, 0, -25, 30, 15, 20),
            new Link(.56F, 2, -2.5F, 0, -40, 35, 20, 25),
            new Link(.48F, 2, -2, 0, -45, 40, 20, 25),
            new Link(.27F, 1.5F, -2, 0, -50, 45, 25, 30),
            new Link(.4F, 2, 0, -1.5F, -40, 50, 35, 25)
    };
    final UUID encounter;
    private final int entityId;
    private int age;
    private final Vector3f torque = new Vector3f();
    private final Vector3f lever = new Vector3f();
    private final Quaternionf inverse = new Quaternionf();

    BrambleCollapse(Brambleback plant, PlantImpact hit, ModelPart[] spine) {
        entityId = plant.getId();
        encounter = hit.encounter();
        float yaw = plant.yBodyRot * RAD;
        float side = Mth.cos(yaw) * hit.pushX() + Mth.sin(yaw) * hit.pushZ();
        float forward = Mth.cos(yaw) * hit.pushZ() - Mth.sin(yaw) * hit.pushX();
        for (int i = 0; i < links.length; i++) {
            Link link = links[i];
            ModelPart part = spine[i];
            var initial = part.getInitialPose();
            link.anchor.set(part.x, part.y, part.z);
            link.rest.set(initial.xRot, initial.yRot, initial.zRot);
            link.angle.set(part.xRot, part.yRot, part.zRot).sub(link.rest);
            link.velocity.set(forward, 0, side).mul(.09F / (.5F + link.mass));
            link.constrain();
            link.previous.set(link.angle);
        }
    }

    boolean expired(ClientLevel level, UUID id) {
        if (++age > 25 || !(level.getEntity(entityId) instanceof Brambleback plant)
                || !plant.getUUID().equals(id)) return true;
        for (Link link : links) link.previous.set(link.angle);
        for (int n = 0; n < SUBSTEPS; n++) integrate();
        return false;
    }

    private void integrate() {
        // Forward kinematics anchors each child to its parent, including during impact.
        for (int i = 0; i < links.length; i++) {
            Link link = links[i];
            link.pivot.set(link.anchor);
            if (i == 0) link.orientation.identity();
            else {
                Link parent = links[i - 1];
                link.orientation.set(parent.orientation);
                link.orientation.transform(link.pivot).add(parent.pivot);
            }
            link.orientation.rotateZYX(link.rest.z + link.angle.z, link.rest.y + link.angle.y,
                    link.rest.x + link.angle.x);
            link.orientation.transform(link.worldCenter.set(link.center)).add(link.pivot);
        }
        for (int i = 0; i < links.length; i++) {
            Link link = links[i];
            torque.zero();
            float inertia = 1;
            for (int child = i; child < links.length; child++) {
                Link body = links[child];
                lever.set(body.worldCenter).sub(link.pivot);
                float penetration = Math.max(0F, body.worldCenter.y + body.radius);
                float load = body.mass * (1.12F - penetration * 2.4F);
                torque.add(-lever.z * load, 0, lever.x * load);
                inertia += body.mass * (lever.lengthSquared() + body.radius * body.radius);
            }
            if (i > 0) inverse.set(links[i - 1].orientation).conjugate().transform(torque);
            // Approximate the rig's stiffness and damping at the simulation tick rate.
            link.velocity.fma(DT / inertia, torque).fma(-.05F * DT, link.angle).mul(1F - .25F * DT);
            link.angle.fma(DT, link.velocity);
            link.constrain();
        }
    }

    void apply(ModelPart[] spine, float partial) {
        for (int i = 0; i < links.length; i++) {
            Link link = links[i];
            spine[i].setRotation(
                    link.rest.x + Mth.lerp(partial, link.previous.x, link.angle.x),
                    link.rest.y + Mth.lerp(partial, link.previous.y, link.angle.y),
                    link.rest.z + Mth.lerp(partial, link.previous.z, link.angle.z));
        }
    }
}
