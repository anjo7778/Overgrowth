package dev.overgrowth.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import dev.overgrowth.Overgrowth;
import dev.overgrowth.plant.Brambleback;
import dev.overgrowth.plant.PlantImpact;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ParticleStatus;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.Quaternionf;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;
import java.util.Random;
import java.util.UUID;

/** Client-only effects. No items, entities, chunk tickets or damage sources. */
@EventBusSubscriber(modid = Overgrowth.ID, value = Dist.CLIENT)
public final class PlantDebris {
    private static final int MAX_PIECES = 192;
    private static final int MAX_MESHES = 48;
    private static final int MAX_COLLAPSES = 12;
    private static final Map<UUID, BrambleCollapse> collapses = new HashMap<>();
    private static final List<Piece> pieces = new ArrayList<>(MAX_PIECES);
    private static int meshes;
    private static boolean regroup;
    private static BrambleFragments fragments;

    private enum Style {
        DROP("sap_drop", .115F), SPLAT("sap_splat", .31F),
        LEAF_A("leaf_scrap_1", .21F), LEAF_B("leaf_scrap_2", .17F),
        FIBRE("fibre", .24F), MESH(null, 0);

        final ResourceLocation texture;
        final float width;
        Style(String name, float width) {
            this.texture = name == null ? null : ResourceLocation.fromNamespaceAndPath(
                    Overgrowth.ID, "textures/entity/fx/brambleback_" + name + ".png");
            this.width = width;
        }
    }

    private PlantDebris() {}

    static BrambleCollapse collapse(Brambleback plant) {
        return collapses.get(plant.getUUID());
    }

    @SubscribeEvent
    public static void impact(PlantImpact.Received event) {
        PlantImpact hit = event.hit;
        if (hit.entityId() == -1) {
            collapses.values().removeIf(collapse -> collapse.encounter.equals(hit.encounter()));
            pieces.removeIf(piece -> piece.encounter.equals(hit.encounter()));
            meshes = (int) pieces.stream().filter(piece -> piece.mesh != null).count();
            return;
        }
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || hit.after() > 3
                || !(game.level.getEntity(hit.entityId()) instanceof Brambleback plant)) return;
        ParticleStatus detail = game.options.particles().get();
        double distance = game.gameRenderer.getMainCamera().getPosition().distanceToSqr(plant.position());
        if (detail == ParticleStatus.MINIMAL || distance > 48 * 48) return;
        boolean close = distance <= (detail == ParticleStatus.ALL ? 24 * 24 : 12 * 12);
        boolean collapse = close && hit.lethal() && collapses.size() < MAX_COLLAPSES;
        boolean detach = close && hit.before() < hit.after() && meshes < MAX_MESHES
                && pieces.size() < MAX_PIECES;
        if (collapse || detach) {
            if (fragments == null) fragments = new BrambleFragments();
            fragments.snapshot(plant);
            if (collapse) collapses.put(plant.getUUID(), fragments.collapse(plant, hit));
        }
        if (pieces.size() >= MAX_PIECES) return;
        Burst burst = new Burst(hit);
        if (detach) fragments.detach(plant, hit, burst);
        Vec3 center = plant.getBoundingBox().getCenter();
        burst.drops(center, close ? Math.min(hit.drops(), 9) : 2);
        if (close && hit.lethal()) {
            burst.sprite(center, Style.LEAF_A);
            burst.sprite(center, Style.LEAF_B);
            burst.sprite(center, Style.FIBRE);
        }
    }

    static final class Burst {
        private final PlantImpact hit;
        private final Random random;
        private final Vec3 push;

        Burst(PlantImpact hit) {
            this.hit = hit;
            random = new Random(hit.seed());
            push = new Vec3(hit.pushX(), 0, hit.pushZ()).scale(hit.lethal() ? .17 : .11);
        }

        void release(Vec3 pivot, Quaternionf orientation, ModelPart mesh, float mass) {
            if (mesh == null) {
                drops(pivot, 6);
                return;
            }
            if (pieces.size() >= MAX_PIECES || meshes >= MAX_MESHES) return;
            double response = Math.min(1.35, Math.sqrt(.06 / mass));
            add(pivot, Style.MESH, mesh, orientation, response);
            sprite(pivot, Style.DROP);
            sprite(pivot, random.nextBoolean() ? Style.FIBRE : Style.LEAF_A);
        }

        void drops(Vec3 origin, int count) {
            for (int i = 0; i < count; i++) sprite(origin, Style.DROP);
        }

        private void sprite(Vec3 origin, Style style) {
            if (pieces.size() < MAX_PIECES) add(origin, style, null, new Quaternionf(), 1);
        }

        private void add(Vec3 origin, Style style, ModelPart mesh, Quaternionf orientation, double response) {
            Vec3 velocity = push.add((random.nextDouble() - .5) * .27, .06 + random.nextDouble() * .19,
                    (random.nextDouble() - .5) * .27).scale(response);
            float spin = (random.nextFloat() - .5F) * .75F;
            pieces.add(new Piece(hit.encounter(), origin, velocity, style, mesh, orientation, spin,
                    mesh == null ? style.texture : BramblebackRenderer.skin(hit.after()),
                    (mesh == null ? 22 : 36) + random.nextInt(12)));
            regroup = true;
            if (mesh != null) meshes++;
        }
    }

    private static final class Piece {
        final UUID encounter;
        final ModelPart mesh;
        final Quaternionf orientation;
        final float spin;
        final int lifetime;
        Vec3 previous, position, velocity;
        Style style;
        ResourceLocation texture;
        int age;
        boolean settled;

        Piece(UUID encounter, Vec3 position, Vec3 velocity, Style style, ModelPart mesh,
              Quaternionf orientation, float spin, ResourceLocation texture, int lifetime) {
            this.encounter = encounter;
            this.previous = this.position = position;
            this.velocity = velocity;
            this.style = style;
            this.mesh = mesh;
            this.orientation = orientation;
            this.spin = spin;
            this.texture = texture;
            this.lifetime = lifetime;
        }

        boolean expired(ClientLevel level) {
            if (++age >= lifetime) return true;
            previous = position;
            if (settled) return false;
            boolean light = style != Style.DROP && mesh == null;
            velocity = velocity.scale(light ? .89 : .98).add(0, light ? -.015 : -.035, 0);
            Vec3 end = position.add(velocity);
            if (!level.hasChunkAt(BlockPos.containing(end))) return true;
            var contact = level.clip(new ClipContext(position, end, ClipContext.Block.COLLIDER,
                    ClipContext.Fluid.NONE, CollisionContext.empty()));
            if (contact.getType() == HitResult.Type.MISS) {
                position = end;
                return false;
            }
            Vec3 normal = Vec3.atLowerCornerOf(contact.getDirection().getNormal());
            position = contact.getLocation().add(normal.scale(mesh == null ? .012 : .06));
            if (style == Style.DROP) {
                style = Style.SPLAT;
                texture = style.texture;
                regroup = true;
                orientation.rotationTo(0, 0, 1, (float) normal.x, (float) normal.y, (float) normal.z);
                settled = true;
            } else {
                double inward = velocity.dot(normal);
                velocity = velocity.subtract(normal.scale(1.25 * inward)).scale(.55);
                settled = normal.y > 0 && velocity.lengthSqr() < .004;
                if (settled && mesh != null) rotate(orientation, age);
            }
            return false;
        }

        private void rotate(Quaternionf rotation, float time) {
            rotation.rotateXYZ(time * spin, time * spin * .6F, time * spin * .3F);
        }

        void draw(PoseStack pose, VertexConsumer out, Camera camera, float partial, int light) {
            Vec3 relative = previous.lerp(position, partial).subtract(camera.getPosition());
            float time = age - 1 + partial;
            pose.pushPose();
            pose.translate(relative.x, relative.y, relative.z);
            float fade = Math.min(1F, (lifetime - time) / 5F);
            pose.scale(fade, fade, fade);
            if (mesh != null) {
                Quaternionf rotation = new Quaternionf(orientation);
                if (!settled) rotate(rotation, time);
                pose.mulPose(rotation);
                mesh.render(pose, out, light, OverlayTexture.NO_OVERLAY);
            } else {
                pose.mulPose(style == Style.SPLAT ? orientation : camera.rotation());
                pose.mulPose(new Quaternionf().rotationZ(style == Style.SPLAT || settled ? spin : time * spin));
                float h = style.width * .5F;
                corner(pose.last(), out, -h, -h, 0, 1, light);
                corner(pose.last(), out, h, -h, 1, 1, light);
                corner(pose.last(), out, h, h, 1, 0, light);
                corner(pose.last(), out, -h, h, 0, 0, light);
            }
            pose.popPose();
        }
    }

    private static void corner(PoseStack.Pose pose, VertexConsumer out, float x, float y, float u, float v, int light) {
        out.addVertex(pose, x, y, 0).setColor(255, 255, 255, 255).setUv(u, v)
                .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(pose, 0, 0, 1);
    }

    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        Minecraft game = Minecraft.getInstance();
        if (game.level == null || game.isPaused()) return;
        collapses.entrySet().removeIf(entry -> entry.getValue().expired(game.level, entry.getKey()));
        pieces.removeIf(piece -> {
            if (!piece.expired(game.level)) return false;
            if (piece.mesh != null) meshes--;
            return true;
        });
    }

    @SubscribeEvent
    public static void unload(LevelEvent.Unload event) {
        if (event.getLevel() instanceof ClientLevel) {
            collapses.clear();
            pieces.clear();
            meshes = 0;
        }
    }

    @SubscribeEvent
    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES || pieces.isEmpty()) return;
        Minecraft game = Minecraft.getInstance();
        if (game.level == null) return;
        Camera camera = event.getCamera();
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        var source = game.renderBuffers().bufferSource();
        RenderType current = null;
        VertexConsumer out = null;
        if (regroup) {
            pieces.sort((a, b) -> a.texture.compareTo(b.texture));
            regroup = false;
        }
        for (Piece piece : pieces) {
            if (camera.getPosition().distanceToSqr(piece.position) > 48 * 48) continue;
            RenderType type = RenderType.entityCutoutNoCull(piece.texture);
            if (current != type) {
                if (current != null) source.endBatch(current);
                current = type;
                out = source.getBuffer(type);
            }
            int light = LevelRenderer.getLightColor(game.level, BlockPos.containing(piece.position));
            piece.draw(event.getPoseStack(), out, camera, partial, light);
        }
        if (current != null) source.endBatch(current);
    }
}
