package dev.sectorfall;

import com.google.gson.*;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Client-only rigid Bedrock cubes. Geometry is baked once per renderer, never synced. */
final class Rig {
    static final float RAD=(float)Math.PI/180;
    static final class Bone {
        final String name;
        final Bone parent;
        final Vector3f pivot,pose;
        final Matrix4f world=new Matrix4f();
        final List<Face> faces=new ArrayList<>();
        final List<Vector3f[]> corners=new ArrayList<>();
        Face[][] tiers;
        Face[] tier(int index,int mask,float cutoff){
            if(tiers==null)tiers=new Face[12][];
            int slot=3*(mask>>1)+index;
            if(tiers[slot]==null)
                tiers[slot]=faces.stream().filter(face->face.visible(mask,cutoff)).toArray(Face[]::new);
            return tiers[slot];
        }
        Bone(String name,Bone parent,Vector3f pivot,Vector3f pose){
            this.name=name;this.parent=parent;this.pivot=pivot;this.pose=pose;
        }
        void inherit(){
            if(parent==null)world.identity();else world.set(parent.world);
        }
        void turn(float x,float y,float z){
            world.translate(pivot).rotateZYX(z*RAD,y*RAD,x*RAD).translate(-pivot.x,-pivot.y,-pivot.z);
        }
    }
    record Face(Vector3f[] verts,Vector3f normal,float u,float v,float u2,float v2,float area,
                int layer,boolean keep){
        boolean visible(int mask,float cutoff){return (layer&mask)!=0 && (keep || area>=cutoff);}
    }
    final Map<String,Bone> parts=new LinkedHashMap<>();
    final ResourceLocation texture;
    final Motion motion;
    final Vector3f temp=new Vector3f(),normal=new Vector3f();
    final Matrix4f joint=new Matrix4f();
    final int width,height;
    final boolean detailed, layered;
    boolean skinApplied;
    int mask=Fighter.FULL, tier;
    static final float[] CUTOFF={0,.045f,.14f};
    float cutoff;

    static Rig load(boolean droid){
        String role=droid?"droid":"trooper";
        Path folder=Path.of("config","sectorfall","rigs");
        if(!Files.isRegularFile(folder.resolve(role+".geo.json")))return null;
        try{return new Rig(folder,role);}
        catch(Exception e){
            // Never log user file names, paths or file contents.
            com.mojang.logging.LogUtils.getLogger().warn("Cannot load custom {} geometry. Using fallback.",role);
            return null;
        }
    }
    static JsonObject parse(Path file)throws IOException{
        if(Files.size(file)>8_388_608)throw new IOException();
        try(var reader=Files.newBufferedReader(file)){return JsonParser.parseReader(reader).getAsJsonObject();}
    }
    Rig(Path dir,String role)throws IOException{
        var geo=parse(dir.resolve(role+".geo.json")).getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
        var desc=geo.getAsJsonObject("description");
        layered=desc.has("sectorfall_format") && desc.get("sectorfall_format").getAsInt()==6;
        width=desc.get("texture_width").getAsInt();height=desc.get("texture_height").getAsInt();
        if(width<=0 || width>4096 || height<=0 || height>4096)throw new IOException();
        var clips=parse(dir.resolve(role+".animation.json")).getAsJsonObject("animations");
        var pose=clips.entrySet().iterator().next().getValue().getAsJsonObject().getAsJsonObject("bones");
        int count=0;
        for(var el:geo.getAsJsonArray("bones")){
            var b=el.getAsJsonObject();
            String id=b.get("name").getAsString();
            Bone parent=b.has("parent")?require(b.get("parent").getAsString()):null;
            var stride=pose.has(id)?rotation(pose.getAsJsonObject(id)):new Vector3f();
            Bone bone=new Bone(id,parent,point(b.getAsJsonArray("pivot")),stride);
            if(parts.put(id,bone)!=null || parts.size()>128)throw new IOException();
            if(b.has("cubes"))for(var block:b.getAsJsonArray("cubes")){
                if(++count>2048)throw new IOException();
                bake(bone,block.getAsJsonObject());
            }
        }
        if(layered && parts.values().stream().flatMap(b->b.faces.stream()).noneMatch(f->f.layer==Fighter.BODY))
            throw new IOException();
        detailed=count>100;
        motion=new Motion(this);
        texture=ResourceLocation.fromNamespaceAndPath(Sectorfall.ID,"rig/"+role);
        try(var input=Files.newInputStream(dir.resolve(role+".png"))){
            var image=NativeImage.read(input);
            if(image.getWidth()!=width||image.getHeight()!=height){image.close();throw new IOException();}
            try{
                // A V6 atlas can reserve its upper-left 64 x 64 pixels for an ordinary skin.
                Path skin=dir.resolve(role+".skin.png");
                if(layered && width>=64 && height>=64 && Files.isRegularFile(skin)){
                    try(var stream=Files.newInputStream(skin);var pixels=NativeImage.read(stream)){
                        if(pixels.getWidth()!=64 || pixels.getHeight()!=64)throw new IOException();
                        for(int y=0;y<64;y++)for(int x=0;x<64;x++)
                            image.setPixelRGBA(x,y,pixels.getPixelRGBA(x,y));
                        skinApplied=true;
                    }catch(IOException ex){
                        com.mojang.logging.LogUtils.getLogger().warn("Invalid optional skin. Using embedded body colors.");
                    }
                }
                Minecraft.getInstance().getTextureManager().register(texture,new DynamicTexture(image));
            }catch(RuntimeException ex){image.close();throw ex;}
        }
    }
    Bone require(String key){return Objects.requireNonNull(parts.get(key));}
    static Vector3f vec(JsonArray a){return new Vector3f(a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat());}
    static Vector3f point(JsonArray a){Vector3f p=vec(a);p.y=24-p.y;return p;}
    static Vector3f rotation(JsonObject b){
        return b.has("rotation")?vec(b.getAsJsonArray("rotation")).mul(-1,1,-1):new Vector3f();
    }
    // Each quad starts at its texture's top left, winding outwards.
    static final String[] SIDE={"north","south","east","west","up","down"};
    static final int[][] INDEX={{0,1,3,2},{5,4,6,7},{1,5,7,3},{4,0,2,6},{4,5,1,0},{2,3,7,6}};
    void bake(Bone bone,JsonObject box){
        var o=point(box.getAsJsonArray("origin"));
        var size=vec(box.getAsJsonArray("size"));
        var p=box.has("pivot")?point(box.getAsJsonArray("pivot")):bone.pivot;
        var r=rotation(box).mul(RAD);
        var transform=new Matrix4f().translation(p).rotateZYX(r.z,r.y,r.x).translate(-p.x,-p.y,-p.z);
        Vector3f[] v=new Vector3f[8];
        for(int i=0;i<8;i++)v[i]=transform.transformPosition(new Vector3f(
                o.x+(i%2)*size.x,o.y-((i&2)==0?size.y:0),o.z+(i>>2)*size.z));
        int layer=Fighter.BODY;
        if(layered && box.has("sectorfall_layer"))layer=switch(box.get("sectorfall_layer").getAsString()){
            case "body"->Fighter.BODY;
            case "helmet"->Fighter.HELMET;
            case "armor"->Fighter.ARMOR;
            default->throw new IllegalArgumentException("Invalid appearance layer");
        };
        boolean keep=layered && box.has("sectorfall_keep") && box.get("sectorfall_keep").getAsBoolean();
        bone.corners.add(v);
        var uv=box.getAsJsonObject("uv");
        for(int i=0;i<6;i++){
            if(!uv.has(SIDE[i]))continue;
            var data=uv.getAsJsonObject(SIDE[i]);
            var a=data.getAsJsonArray("uv");var s=data.getAsJsonArray("uv_size");
            float u=a.get(0).getAsFloat()/width,w=a.get(1).getAsFloat()/height;
            int[] pick=INDEX[i];
            var q=new Vector3f[]{v[pick[0]],v[pick[1]],v[pick[2]],v[pick[3]]};
            var normal=new Vector3f(q[3]).sub(q[0]).cross(new Vector3f(q[1]).sub(q[0]));
            float area=normal.length();
            if(area<1e-6f)continue;
            bone.faces.add(new Face(q,normal.normalize(),u,w,u+s.get(0).getAsFloat()/width,
                    w+s.get(1).getAsFloat()/height,area,layer,keep));
        }
    }
    void select(int gear,double rangeSquared){
        mask=layered?(gear&Fighter.FULL)|Fighter.BODY:Fighter.FULL;
        tier=!Meter.tuned||!detailed||rangeSquared<24*24?0:rangeSquared<48*48?1:2;
        cutoff=CUTOFF[tier];
    }
    void animate(Fighter f,float walk,float amount,float age,float yaw,float pitch){
        double range=Minecraft.getInstance().gameRenderer.getMainCamera().getPosition().distanceToSqr(f.position());
        select(f.gear(),range);
        motion.pose(f,walk,amount,age,yaw,pitch);
        if(f.deathTime>0)motion.ground(f.deathTime+net.minecraft.util.Mth.clamp(age-f.tickCount,0,1),f.lost());
    }
    private void emit(Bone b,Face face,PoseStack.Pose base,VertexConsumer out,int light,int overlay,int color){
        b.world.transformDirection(face.normal,normal);
        base.normal().transform(normal).normalize();
        for(int i=3;i>=0;i--){
            joint.transformPosition(face.verts[i],temp);
            out.addVertex(temp.x,temp.y,temp.z,color,(i==0||i==3)?face.u:face.u2,
                i<2?face.v:face.v2,overlay,light,normal.x,normal.y,normal.z);
        }
    }
    void render(PoseStack stack,VertexConsumer out,int light,int overlay,int color){
        long t=Meter.sampling?System.nanoTime():0;
        var base=stack.last();
        int sent=0;
        boolean cached=layered && Meter.tierCache;
        for(var b:parts.values()){
            if(b.faces.isEmpty())continue;
            joint.set(base.pose()).scale(1f/16).mul(b.world);
            if(cached){
                var batch=b.tier(tier,mask,cutoff);
                for(var face:batch)emit(b,face,base,out,light,overlay,color);
                sent+=batch.length;
            }else{
                for(var face:b.faces){
                    if(!face.visible(mask,cutoff))continue;
                    emit(b,face,base,out,light,overlay,color);
                    sent++;
                }
            }
        }
        if(t!=0){
            Meter.models+=System.nanoTime()-t;Meter.draws++;Meter.quads+=sent;
            if(tier==0)Meter.near++;else if(tier==1)Meter.mid++;else Meter.far++;
        }
    }
}
