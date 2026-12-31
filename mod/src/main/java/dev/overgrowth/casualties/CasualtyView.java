package dev.overgrowth.casualties;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.overgrowth.Overgrowth;
import dev.overgrowth.infantry.Rifleman;
import dev.overgrowth.plant.*;
import net.minecraft.client.*;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.*;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.*;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.*;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.*;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import org.joml.*;
import java.util.*;

@EventBusSubscriber(modid=Overgrowth.ID,value=Dist.CLIENT)
public final class CasualtyView {
    private static final Map<UUID,TraumaSync> states=new HashMap<>();
    private static final Map<UUID,Quaternionf[]> poses=new HashMap<>();
    private static final List<Body> bodies=new ArrayList<>();
    private static final Set<UUID> corpses=new HashSet<>();
    private static final List<Drop> drops=new ArrayList<>();
    private static final ResourceLocation WHITE=ResourceLocation.withDefaultNamespace("textures/block/white_wool.png");
    private static HumanoidModel<Rifleman> mesh;
    private static int budget=48;

    public static TraumaSync state(Entity e) { return states.get(e.getUUID()); }
    private static boolean near(Vec3 p,int range) {
        return Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(p)<range*range;
    }
    private static int color(Mob m) {
        return switch(Trauma.profile(m)) {
            case "rifleman" -> 0xff870e19;
            case "dewcradle" -> 0xff89f8ec;
            default -> 0xffdb6919;
        };
    }
    private static Vec3 wound(Mob m,String id) {
        if (!(m instanceof Rifleman)) return m.getBoundingBox().getCenter().add(m.getLookAngle().scale(.48));
        double lateral=id.startsWith("left")?.29:id.startsWith("right")?-.29:0;
        double y=id.contains("leg")?.63:id.equals("head")?1.65:id.equals("liver")?.96:1.3;
        return m.position().add(new Vec3(lateral,y,.15).yRot((float)java.lang.Math.toRadians(-m.yBodyRot)));
    }
    private static final class Drop {
        Vec3 p,v;
        final UUID battle;
        final int color;
        int life=36;
        boolean stuck;
        Drop(Mob m,TraumaSync s) {
            battle=s.battle();
            color=color(m);
            p=wound(m,s.wound());
            var random=m.level().random;
            v=s.push().scale(.55).add((random.nextFloat()-.5)*.22,random.nextFloat()*.18,(random.nextFloat()-.5)*.22);
        }
        boolean expired(ClientLevel level) {
            if(--life<=0 || !near(p,40)) return true;
            if(!stuck) {
                v=v.add(0,-.032,0);
                var hit=level.clip(new net.minecraft.world.level.ClipContext(p,p.add(v),
                        net.minecraft.world.level.ClipContext.Block.COLLIDER,
                        net.minecraft.world.level.ClipContext.Fluid.NONE,
                        net.minecraft.world.phys.shapes.CollisionContext.empty()));
                stuck=hit.getType()!=net.minecraft.world.phys.HitResult.Type.MISS;
                p=hit.getLocation();
                if(stuck) life=80;
            }
            return false;
        }
    }
    private static void burst(Mob m,TraumaSync s,int n) {
        while(n-->0 && drops.size()<144 && budget>0) {
            drops.add(new Drop(m,s));
            budget--;
        }
    }
    @SubscribeEvent public static void receive(TraumaSync.Received e) {
        var s=e.value;
        var game=Minecraft.getInstance();
        if(game.level==null || !(game.level.getEntity(s.entity()) instanceof Mob m)
                || !m.getUUID().equals(s.uuid())) return;
        var old=states.put(s.uuid(),s);
        if(s.effect()==0 || !near(m.position(),32) || game.options.particles().get()==ParticleStatus.MINIMAL) return;
        if(s.effect()==1 && !(m instanceof Brambleback)) burst(m,s,6);
        if(!(m instanceof Rifleman r) || !near(m.position(),24)) return;
        if(s.effect()==2 && bodies.size()<16 && corpses.add(s.uuid()))
            bodies.add(new Body(r,s,poses.get(s.uuid()),-1));
        if(s.effect()==1) for(int i=1;i<6 && bodies.size()<12;i++) {
            String id=Body.IDS[i];
            if(s.lost().contains(id) && (old==null || !old.lost().contains(id)))
                bodies.add(new Body(r,s,poses.get(s.uuid()),i));
        }
    }
    @SubscribeEvent public static void clear(PlantImpact.Received e) {
        if(e.hit.entityId()!=-1) return;
        UUID battle=e.hit.encounter();
        bodies.removeIf(b->b.battle.equals(battle));
        drops.removeIf(d->d.battle.equals(battle));
        corpses.removeIf(id->bodies.stream().noneMatch(b->b.fragment<0 && b.owner.equals(id)));
    }
    @SubscribeEvent public static void leave(EntityLeaveLevelEvent e) {
        if(e.getLevel() instanceof ClientLevel) {
            states.remove(e.getEntity().getUUID());
            poses.remove(e.getEntity().getUUID());
        }
    }
    @SubscribeEvent public static void unload(LevelEvent.Unload e) {
        if(e.getLevel() instanceof ClientLevel) {
            states.clear(); poses.clear(); bodies.clear(); corpses.clear(); drops.clear(); mesh=null;
        }
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e) {
        var game=Minecraft.getInstance();
        if(game.level==null || game.isPaused()) return;
        budget=48;
        drops.removeIf(d->d.expired(game.level));
        bodies.removeIf(b->{
            Entity owner=game.level.getEntity(findId(b.owner));
            if(--b.life<=0 || !near(b.point[0],40) || !game.level.hasChunkAt(BlockPos.containing(b.point[0]))
                    || (b.fragment<0 && b.life<354 && owner!=null && owner.isAlive())) {
                if(b.fragment<0) corpses.remove(b.owner);
                return true;
            }
            b.step(game.level);
            return false;
        });
        if(game.options.particles().get()==ParticleStatus.MINIMAL) return;
        for(var s:states.values()) {
            if(budget<=0) break;
            if((s.state()==Trauma.Condition.DOWN || s.state()==Trauma.Condition.BLEEDING
                    || s.lost().contains("sap_bladder") || s.lost().contains("throat_sac"))
                    && (game.level.getGameTime()+s.entity())%13==0
                    && game.level.getEntity(s.entity()) instanceof Mob m && m.isAlive()
                    && m.getUUID().equals(s.uuid()) && near(m.position(),18)) burst(m,s,1);
        }
    }
    private static int findId(UUID id) { var s=states.get(id); return s==null?-1:s.entity(); }

    @SubscribeEvent(priority=EventPriority.LOWEST)
    public static void before(RenderLivingEvent.Pre<?,?> e) {
        if(!(e.getEntity() instanceof Rifleman r) || !(e.getRenderer().getModel() instanceof HumanoidModel<?> model)) return;
        if(corpses.contains(r.getUUID()) && !r.isAlive()) { e.setCanceled(true); return; }
        var s=state(r);
        var parts=Body.bones(model);
        for(int i=1;i<6;i++) parts[i].visible=s==null || !s.lost().contains(Body.IDS[i]);
        model.hat.visible=model.head.visible;
        e.getPoseStack().pushPose();
        if(s!=null && Trauma.disabled(s.state()) && r.isAlive()) {
            e.getPoseStack().translate(0,.32,0);
            e.getPoseStack().mulPose(new Quaternionf().rotationY((float)java.lang.Math.toRadians(-r.yBodyRot))
                    .rotateX(1.5f).rotateY((float)java.lang.Math.toRadians(r.yBodyRot)));
        }
    }
    @SubscribeEvent public static void after(RenderLivingEvent.Post<?,?> e) {
        if(!(e.getEntity() instanceof Rifleman r) || !(e.getRenderer().getModel() instanceof HumanoidModel<?> model)) return;
        if(near(r.position(),28) && (poses.size()<128 || poses.containsKey(r.getUUID()))) {
            var pose=Body.capture(model,r.yBodyRot);
            var state=state(r);
            if(state!=null && Trauma.disabled(state.state())) {
                float yaw=(float)java.lang.Math.toRadians(-r.yBodyRot);
                var tilt=new Quaternionf().rotationY(yaw).rotateX(1.5f).rotateY(-yaw);
                for(var rotation:pose) rotation.premul(tilt);
            }
            poses.put(r.getUUID(),pose);
        } else poses.remove(r.getUUID());
        e.getPoseStack().popPose();
        model.setAllVisible(true);
    }

    private static void spot(PoseStack stack,MultiBufferSource buffers,Vec3 pos,int tint,float size,boolean flat,int light) {
        stack.pushPose();
        stack.translate(pos.x,pos.y,pos.z);
        if(flat) stack.mulPose(new Quaternionf().rotationX(1.5708f));
        else stack.mulPose(Minecraft.getInstance().gameRenderer.getMainCamera().rotation());
        var out=buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
        for(int i=0;i<4;i++) {
            int u=(i==1||i==2)?1:0,v=i>=2?1:0;
            out.addVertex(stack.last(),(2*u-1)*size,(2*v-1)*size,0).setColor(tint).setUv(u,v)
                    .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(stack.last(),0,0,1);
        }
        stack.popPose();
    }
    @SubscribeEvent public static void render(RenderLevelStageEvent e) {
        if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        var game=Minecraft.getInstance();
        if(game.level==null || (states.isEmpty() && bodies.isEmpty() && drops.isEmpty())) return;
        var stack=e.getPoseStack();
        var buffers=game.renderBuffers().bufferSource();
        var eye=e.getCamera().getPosition();
        float delta=e.getPartialTick().getGameTimeDeltaPartialTick(false);
        stack.pushPose();
        stack.translate(-eye.x,-eye.y,-eye.z);
        for(var b:bodies) {
            if(mesh==null) mesh=new HumanoidModel<>(game.getEntityModels().bakeLayer(ModelLayers.PLAYER));
            var parts=Body.bones(mesh);
            var type=RenderType.entityCutoutNoCull(DefaultPlayerSkin.get(b.owner).texture());
            var out=buffers.getBuffer(type);
            int light=LevelRenderer.getLightColor(game.level,BlockPos.containing(b.point[0]));
            for(int i=0;i<6;i++) if(b.show[i]) {
                int root=b.fragment>0 || i>=4?0:1;
                Vec3 p=b.previous[root].lerp(b.point[root],delta);
                if(i>0 && b.fragment<0) p=p.add(b.socket(i).subtract(b.point[root]));
                stack.pushPose();
                stack.translate(p.x,p.y,p.z);
                stack.mulPose(b.pose[i]);
                parts[i].setPos(0,0,0);
                parts[i].setRotation(0,0,0);
                parts[i].render(stack,out,light,OverlayTexture.NO_OVERLAY);
                stack.popPose();
            }
            buffers.endBatch(type);
        }
        for(var d:drops) spot(stack,buffers,d.p.add(0,.006,0),d.color,d.stuck?.067f:.024f,d.stuck,
                LevelRenderer.getLightColor(game.level,BlockPos.containing(d.p)));
        int marks=64;
        for(var s:states.values()) {
            if(marks==0) break;
            if(s.wound().isEmpty() || !(game.level.getEntity(s.entity()) instanceof Mob m)
                    || !m.getUUID().equals(s.uuid()) || !m.isAlive() || m.isInvisible() || !near(m.position(),24)) continue;
            Vec3 p=wound(m,s.wound());
            if(Trauma.disabled(s.state())) p=m.position().add(new Vec3(0,.51,1.05)
                    .yRot((float)java.lang.Math.toRadians(-m.yBodyRot)));
            spot(stack,buffers,p,color(m),.08f,false,LevelRenderer.getLightColor(game.level,m.blockPosition()));
            if(m instanceof Rifleman && !Trauma.disabled(s.state())) {
                for(String id:s.lost()) if(id.endsWith("_arm") || id.endsWith("_leg"))
                    spot(stack,buffers,wound(m,id),0xff590912,.106f,false,
                            LevelRenderer.getLightColor(game.level,m.blockPosition()));
            }
            marks--;
        }
        buffers.endBatch(RenderType.entityCutoutNoCull(WHITE));
        stack.popPose();
    }
}
