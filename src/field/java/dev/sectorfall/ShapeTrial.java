package dev.sectorfall;

import java.util.*;
import com.mojang.blaze3d.vertex.*;
import com.mojang.math.Axis;
import org.joml.Vector3f;
import com.google.gson.*;
import static dev.sectorfall.FieldTest.*;

// Trial on generated boxes only. Gear masks and damaged limbs share the normal pose solver.
final class ShapeTrial {
    private record Box(Rig.Bone bone,int start,int layer,boolean essential,Vector3f center,int rank) {}
    private final int[] limits;
    private final int[] critical=new int[8];
    private final List<Box> boxes=new ArrayList<>();
    private final TierCheck.TrialRig rig;
    private final Rig.Bone prop=new Rig.Bone("test_prop",null,new Vector3f(),new Vector3f());
    private final PoseStack grip=new PoseStack();
    // Preserve close range exactly. Ease surplus relief away before the middle budget.
    private static final int[] START={12,14,28,56},EDGE={14,18,32,64};
    private final int accents;
    private final Vector3f[] centers;
    ShapeTrial(TierCheck.TrialRig rig,boolean mechanical){
        this.rig=rig;
        limits=mechanical?new int[]{150,75,35,15}:new int[]{110,55,25,12};
        for(var bone:rig.parts.values()){
            check(bone.faces.size()==bone.corners.size()*6,"requires complete synthetic boxes");
            for(int i=0;i<bone.faces.size();i+=6){
                var face=bone.faces.get(i);
                var center=new Vector3f(bone.corners.get(i/6)[0]).add(bone.corners.get(i/6)[7]).mul(.5f);
                boxes.add(new Box(bone,i,face.layer(),face.keep(),center,boxes.size()));
            }
        }
        // Keep the larger relief pieces first. Spread equal-sized details across both sides.
        var ranked=new ArrayList<>(boxes);
        ranked.removeIf(Box::essential);
        ranked.sort(Comparator.<Box>comparingDouble(b->-b.bone.faces.get(b.start).area())
                .thenComparingInt(b->Math.floorMod(b.rank*137,boxes.size())));
        for(int i=0;i<ranked.size();i++){
            var b=ranked.get(i);
            boxes.set(b.rank,new Box(b.bone,b.start,b.layer,false,b.center,i));
        }
        for(int gear:new int[]{1,3,5,7}){
            rig.select(gear,0);
            for(var box:boxes)if(box.essential && eligible(box))critical[gear]++;
        }
        for(float[] box:new float[][]{{-1,0,-7,2,2,10},{-.45f,.4f,-14,.9f,.9f,7},{-.65f,1,-1,1.3f,3,1.5f}})
            prop(box);
        // Generic high-contrast blocks with different proportions. No source weapon geometry.
        if(mechanical){
            prop(new float[]{-.8f,-.7f,-6,1.6f,.7f,3});
            prop(new float[]{-.7f,1.8f,-6,1.4f,1.2f,2});
        }else{
            prop(new float[]{-.7f,-.8f,-3,1.4f,.8f,5});
            prop(new float[]{-.7f,.2f,3,1.4f,1.6f,4});
            prop(new float[]{-.7f,1.8f,-6,1.4f,.7f,3});
        }
        accents=prop.corners.size()-3;
        centers=new Vector3f[accents];
        for(int i=0;i<accents;i++){
            var c=prop.corners.get(i+3);
            centers[i]=new Vector3f(c[0]).add(c[7]).mul(.5f);
        }
        check(prop.faces.size()==(mechanical?30:36),"proxy shape");
        audit(mechanical);
    }
    private void prop(float[] v){
        var box=new JsonObject();
        var origin=new JsonArray();var size=new JsonArray();
        origin.add(v[0]);origin.add(24-v[1]-v[4]);origin.add(v[2]);
        for(int i=3;i<6;i++)size.add(v[i]);
        box.add("origin",origin);box.add("size",size);
        var uv=new JsonObject();
        for(String side:Rig.SIDE)uv.add(side,JsonParser.parseString("{\"uv\":[96,0],\"uv_size\":[4,4]}"));
        box.add("uv",uv);rig.bake(prop,box);
    }
    private boolean eligible(Box b){return (rig.mask&b.layer)!=0 && b.start>=rig.hidden(b.bone);}
    private float scale(Box b,float distance){
        if(!eligible(b))return 0;
        if(b.essential)return 1;
        int rank=critical[rig.mask]+b.rank;
        for(int i=0;i<4;i++)if(rank>=limits[i])return fade(distance,i);
        return 1;
    }
    private static float fade(float distance,int i){
        float x=Math.clamp((EDGE[i]-distance)/(EDGE[i]-START[i]),0f,1f);
        return x*x*(3-2*x);
    }
    static boolean original(float distance,boolean casualty){
        return casualty || distance<=12;
    }
    private void audit(boolean mechanical){
        int[] totals=new int[4];
        for(int mask:new int[]{1,3,5,7}){
            rig.select(mask,0);
            for(int j=0;j<4;j++){
                float dist=new float[]{14,20,45,90}[j];
                int n=0,layers=0;
                for(var b:boxes){
                    if(scale(b,dist)>0){n++;layers|=b.layer;}
                    if(b.essential && eligible(b))check(scale(b,dist)==1,"missing structural box");
                    if(eligible(b))check(scale(b,12)==1,"near relief changed");
                    if(b.start==0 && rig.shell.containsKey(b.bone))
                        check((scale(b,90)>0)==((mask&rig.shell.get(b.bone))==0),"base restoration");
                    float last=1;
                    for(int step=0;step<=256;step++){
                        float s=scale(b,step*.5f);
                        check(s>=0 && s<=last,"non-monotone tier");
                        last=s;
                    }
                    for(int edge:new int[]{12,14,18,28,32,56,64})
                        check(Math.abs(scale(b,edge-.001f)-scale(b,edge+.001f))<.0001,"tier pop");
                }
                check(layers==mask && n>=critical[mask],"lost layer");
                if(mask==7)totals[j]=n;
            }
        }
        check(original(12,false) && original(128,true) && !original(13,false),"reference routing");
        if(mechanical)for(String side:List.of("left","right"))
            for(String digit:List.of("thumb","outer","index")){
                var hand=rig.require(side+"_hand");
                var base=rig.require(side+"_"+digit);var end=rig.require(side+"_"+digit+"_tip");
                check(base.parent==hand && end.parent==base,"broken digit chain");
                for(var joint:List.of(base,end,rig.require("neck")))
                    check(boxes.stream().anyMatch(b->b.bone==joint && b.essential && scale(b,128)==1),"lost joint");
            }
        check(totals[0]>totals[1] && totals[1]>totals[2] && totals[2]>=totals[3],"missing progressive reduction");
        log("PASS progressive "+(mechanical?"mechanical":"humanoid")+" fullGearCubes="+Arrays.toString(totals)
            +" structuralFloor="+critical[7]+" samples=14/20/45/90 fullThrough=12");
    }
    void draw(float distance,PoseStack.Pose base,VertexConsumer out,int light,int overlay,int color){
        long start=Meter.sampling?System.nanoTime():0;
        int sent=0;
        Rig.Bone previous=null;
        for(var b:boxes){
            float s=scale(b,distance);
            if(s<=0)continue;
            if(previous!=b.bone || s!=1){
                rig.joint.set(base.pose()).scale(1f/16).mul(b.bone.world);
                if(s!=1)rig.joint.translate(b.center).scale(s).translate(-b.center.x,-b.center.y,-b.center.z);
                previous=s==1?b.bone:null;
            }
            for(int i=0;i<6;i++)rig.emit(b.bone,b.bone.faces.get(b.start+i),base,out,light,overlay,color);
            sent+=6;
        }
        if(start!=0){
            Meter.models+=System.nanoTime()-start;Meter.draws++;Meter.quads+=sent;
            if(rig.tier==0)Meter.near++;else if(rig.tier==1)Meter.mid++;else Meter.far++;
        }
    }
    void align(){
        grip.pushPose();
        rig.motion.hand(grip,true);
        grip.mulPose(Axis.XP.rotationDegrees(-90));
        grip.mulPose(Axis.YP.rotationDegrees(180));
        grip.translate(1f/16,.125f,-.625f);
        prop.world.set(grip.last().pose());
        prop.world.getTranslation(rig.temp).mul(16);
        prop.world.setTranslation(rig.temp);
        grip.popPose();
    }
    void verifyGrip(Vector3f origin){
        align();
        check(prop.world.getTranslation(rig.temp).distance(origin)<.001f,"proxy weapon origin");
    }
    void verifyBasis(org.joml.Matrix4f item){
        align();
        for(var v:List.of(new Vector3f(0,0,-1),new Vector3f(0,1,0),new Vector3f(1,0,0))){
            var expected=item.transformDirection(new Vector3f(v));
            check(prop.world.transformDirection(v).distance(expected)<.0001f,"proxy basis changed");
        }
        verifyGrip(item.getTranslation(new Vector3f()).mul(16));
    }
    void weapon(PoseStack.Pose base,VertexConsumer out,int light,int overlay,int color,float distance){
        align();
        rig.joint.set(base.pose()).scale(1f/16).mul(prop.world);
        for(int i=0;i<18;i++)rig.emit(prop,prop.faces.get(i),base,out,light,overlay,color);
        float s=fade(distance,3);
        if(s>0)for(int i=0;i<accents;i++){
            if(s<1){
                var c=centers[i];
                rig.joint.set(base.pose()).scale(1f/16).mul(prop.world).translate(c).scale(s).translate(-c.x,-c.y,-c.z);
            }
            for(int k=18+i*6;k<24+i*6;k++)rig.emit(prop,prop.faces.get(k),base,out,light,overlay,color);
        }
        if(Meter.sampling){
            TierCheck.proxies++;DistanceTrial.propQuads+=18+(s>0?6*accents:0);
            if(rig.mechanical)DistanceTrial.mechanical++;else DistanceTrial.humanoid++;
        }
    }
}
