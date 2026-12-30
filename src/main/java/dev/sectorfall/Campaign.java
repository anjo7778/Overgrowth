package dev.sectorfall;

import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.*;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** One per dimension. Fighters are transient. A reload restores the roster at deployment. */
final class Campaign extends SavedData {
    static final int CAPTURE=60, HOLD=200, RADIUS=6;
    static final Factory<Campaign> FACTORY = new Factory<>(Campaign::new, Campaign::read);
    static final DustParticleOptions[] COLORS={
        new DustParticleOptions(new Vector3f(0.9f,0.94f,1),1.6f),
        new DustParticleOptions(new Vector3f(.12f,.83f,1),1.6f),
        new DustParticleOptions(new Vector3f(1,.44f,.04f),1.6f)};
    String mode="";
    BlockPos origin=BlockPos.ZERO;
    Direction face=Direction.SOUTH;
    int[] owners=new int[3], pressure=new int[3];
    int hold,elapsed,outcome,humans,droids,lostH,lostD,shots;
    int maxH,maxD,reserveH,reserveD;
    boolean linked(){return active() && !mode.equals("hold");}
    boolean city(){return mode.equals("city");}
    boolean loaded(ServerLevel level){
        int length=linked()?54:47;
        var c=point(1);
        int x=face.getStepX()==0?length:24,z=face.getStepZ()==0?length:24;
        return level.hasChunksAt(c.offset(-x,0,-z),c.offset(x,0,z));
    }
    boolean active(){return !mode.isEmpty();}
    static Campaign get(ServerLevel level){
        return level.getDataStorage().computeIfAbsent(FACTORY,"sectorfall_campaign");
    }
    static Campaign read(CompoundTag tag, HolderLookup.Provider registries){
        Campaign c=new Campaign();
        if (!tag.contains("mode")) return c;
        c.mode=tag.getString("mode");
        c.origin=BlockPos.of(tag.getLong("start"));
        c.face=Direction.from2DDataValue(tag.getInt("face"));
        c.owners=tag.getIntArray("owners");
        c.pressure=tag.getIntArray("pressure");
        c.hold=tag.getInt("hold"); c.elapsed=tag.getInt("time"); c.outcome=tag.getInt("result");
        c.humans=tag.getInt("humans"); c.droids=tag.getInt("droids");
        c.lostH=tag.getInt("lostH"); c.lostD=tag.getInt("lostD"); c.shots=tag.getInt("shots");
        c.maxH=tag.getInt("maxH");c.maxD=tag.getInt("maxD");
        c.reserveH=tag.getInt("reserveH");c.reserveD=tag.getInt("reserveD");
        return c;
    }
    @Override public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries){
        if(!active())return tag;
        tag.putString("mode",mode);
        tag.putLong("start",origin.asLong()); tag.putInt("face",face.get2DDataValue());
        tag.putIntArray("owners",owners.clone()); tag.putIntArray("pressure",pressure.clone());
        tag.putInt("hold",hold);tag.putInt("time",elapsed);tag.putInt("result",outcome);
        tag.putInt("humans",humans);tag.putInt("droids",droids);
        tag.putInt("lostH",lostH);tag.putInt("lostD",lostD);tag.putInt("shots",shots);
        tag.putInt("maxH",maxH);tag.putInt("maxD",maxD);
        tag.putInt("reserveH",reserveH);tag.putInt("reserveD",reserveD);
        return tag;
    }
    void checkpoint(Battle b){
        humans=b.troops.size(); droids=b.bots.size();
        lostH=b.lostTroops;lostD=b.lostBots;shots=b.shots;
        elapsed=b.ticks; outcome=b.lastOutcome;
        setDirty();
    }
    void reset(){
        mode=""; Arrays.fill(owners,0);Arrays.fill(pressure,0);
        reserveH=reserveD=maxH=maxD=0;
        hold=outcome=elapsed=humans=droids=lostH=lostD=shots=0;setDirty();
    }
    BlockPos point(int index){
        return origin.relative(face,25).relative(face.getClockWise(),(index-1)*16);
    }
    Vec3 center(int index){return Vec3.atBottomCenterOf(point(index));}
    int target(boolean droid){
        if(!linked())return 1;
        if(droid && owners[2]!=2)return 2;
        if(!droid && owners[0]!=1)return 0;
        if(droid && owners[1]==2)return 0;
        if(!droid && owners[1]==1)return 2;
        return 1;
    }
    Vec3 destination(Fighter f){
        Vec3 target=center(target(f.droid()));
        double phi=f.getId()*2.399963;
        double radius=1+(f.getId()%5)*.8;
        return target.add(Math.cos(phi)*radius,0,Math.sin(phi)*radius);
    }
    void start(Battle b,String type,BlockPos start,Direction direction,int h,int d,UUID viewer){
        if(active()||b.ticks!=0||!b.troops.isEmpty()||!b.bots.isEmpty())
            throw new IllegalArgumentException("Use /og clear before starting a new match.");
        origin=start;face=direction;
        var pos=point(1);
        if (!b.level.hasChunkAt(pos) || !b.level.getBlockState(pos.below()).isFaceSturdy(b.level,pos.below(),Direction.UP)
                || !b.level.isEmptyBlock(pos) || !b.level.isEmptyBlock(pos.above()))
            throw new IllegalArgumentException("Stand on flat ground. Clear the point 25 blocks ahead.");
        if(h+d>Battle.LIMIT)throw new IllegalArgumentException("At most 500 active units.");
        mode=type;
        maxH=h;maxD=d;
        City street=null;
        try {
            if(!loaded(b.level))throw new IllegalArgumentException("Wait for the arena to load or increase simulation distance.");
            if(linked()){
                owners[0]=1;owners[2]=2;
                reserveH=h;reserveD=d;
                for(int i:new int[]{0,2}){
                    var edge=point(i);
                    if(!b.level.hasChunkAt(edge)||!b.level.isEmptyBlock(edge)||!b.level.isEmptyBlock(edge.above())
                        ||!b.level.getBlockState(edge.below()).isFaceSturdy(b.level,edge.below(),Direction.UP))
                        throw new IllegalArgumentException("Clear both bases 16 blocks either side of center.");
                }
            }
            if(city()){
                City plan=new City(this);
                plan.build(b.level);
                street=plan;
            }
            b.spawn(Vec3.atBottomCenterOf(origin),face,h,d,viewer);
            b.paused=false;
        }
        catch(RuntimeException e){
            if(street!=null)street.remove(b.level);
            reset();throw e;
        }
        checkpoint(b);
    }
    void restore(Battle b,UUID viewer){
        if(!b.reload)return;
        if(!loaded(b.level))throw new IllegalArgumentException("Move closer to "+point(1).toShortString()+" and wait for terrain.");
        if(outcome!=0)throw new IllegalArgumentException("Finished match. Use /og clear.");
        b.spawn(Vec3.atBottomCenterOf(origin),face,humans,droids,viewer);
        b.reload=false;
    }
    static boolean inside(Vec3 p, Vec3 center){
        double x=p.x-center.x,z=p.z-center.z;
        return x*x+z*z<=RADIUS*RADIUS && Math.abs(p.y-center.y)<=3;
    }
    int balance(Battle b, Vec3 c){
        int n=0;
        for(var f:b.troops) if(inside(f.position(),c)) n++;
        for(var f:b.bots) if(inside(f.position(),c)) n--;
        for(var p:b.level.players()) if(b.enlisted.contains(p.getUUID()) && p.isAlive()
                && !p.isCreative() && !p.isSpectator() && inside(p.position(),c)) n++;
        return n;
    }
    // Positive pressure is a trooper advance. The losing side must undo it first.
    boolean advance(int index,int balance){
        if(balance==0)return false;
        int side=balance>0?1:2;
        if(owners[index]==side && pressure[index]==0)return false;
        pressure[index]+=Integer.signum(balance);
        if(Math.abs(pressure[index])<CAPTURE)return false;
        owners[index]=side;pressure[index]=0;hold=0;
        return true;
    }
    String label(int i){
        String name=owners[i]==1?"§bT":owners[i]==2?"§6D":"§f–";
        int n=pressure[i];
        return name+(n==0?"":(n>0?" §bT ":" §6D ")+Math.abs(n)*100/CAPTURE+"%")+"§r";
    }
    String status(){
        if(linked())return "A "+label(0)+"  B "+label(1)+"  C "+label(2)
                +"   §b+"+reserveH+" §6+"+reserveD+"§r"+(hold>0?"  Hold "+hold/20+"/5s":"");
        return "Point "+label(1)+"  Hold "+hold/20+"/"+HOLD/20+"s";
    }
    void mark(Battle b,int i){
        Vec3 c=center(i);
        for(var player:b.level.players()){
            if(player.distanceToSqr(c)>100*100)continue;
            var dust=COLORS[owners[i]];
            for(int k=0;k<20;k++){
                double phi=Math.PI*k/10;
                b.level.sendParticles(player,dust,true,c.x+RADIUS*Math.cos(phi),c.y+.24,c.z+RADIUS*Math.sin(phi),1,0,0,0,0);
            }
            b.level.sendParticles(player,dust,true,c.x,c.y+2,c.z,14,.12,1.2,.12,0);
        }
    }
    void announce(Battle b,String text){
        for(var p:b.level.players())if(p.distanceToSqr(center(1))<128*128)
            p.displayClientMessage(Component.literal(text),false);
    }
    private void reinforce(Battle b,boolean droid){
        int max=droid?maxD:maxH;
        int need=max-(droid?b.bots:b.troops).size();
        int count=Math.min(Math.min(need,droid?reserveD:reserveH),Math.max(1,(max+3)/4));
        if(count<=0)return;
        int deployed=b.wave(Vec3.atBottomCenterOf(origin),face,count,droid);
        if(droid)reserveD-=deployed;else reserveH-=deployed;
    }
    private int frontline(Battle b){
        if(b.ticks%120==0){
            reinforce(b,false);reinforce(b,true);
        }
        int[] n={balance(b,center(0)),balance(b,center(1)),balance(b,center(2))};
        int before=owners[1];
        for(int i:new int[]{1,0,2}){
            if(b.ticks%8==0)mark(b,i);
            // Bases require a continuous route through B. The home side may always retake its base.
            if((i==0 && n[i]<0 && (before!=2 || owners[1]!=2)) ||
               (i==2 && n[i]>0 && (before!=1 || owners[1]!=1)))continue;
            if(advance(i,n[i])) {
                announce(b,(owners[i]==1?"§bTroopers":"§6Droids")+" captured "+(char)('A'+i)+"!");
                if(i==1){
                    if(owners[1]!=1 && pressure[2]>0)pressure[2]=0;
                    if(owners[1]!=2 && pressure[0]<0)pressure[0]=0;
                }
            }
        }
        int army=owners[0]==owners[1] && owners[1]==owners[2]?owners[1]:0;
        if(army==0)hold=0;
        else if(n[army==1?2:0]*(army==1?1:-1)>0)hold++;
        if(hold>=100)return army;
        if(b.troops.isEmpty()&&b.bots.isEmpty()&&reserveH+reserveD==0)return 3;
        if(b.ticks>=6000){
            int score=0;
            for(int owner:owners)score+=owner==1?1:owner==2?-1:0;
            return score==0?3:score>0?1:2;
        }
        return 0;
    }
    int step(Battle b){
        if(linked())return frontline(b);
        int n=balance(b,center(1));
        if(advance(1,n))announce(b,(owners[1]==1?"§bTroopers":"§6Droids")+" captured the point!");
        if(n!=0 && owners[1]==(n>0?1:2) && pressure[1]==0)hold++;
        if(b.ticks%8==0)mark(b,1);
        if(hold>=HOLD)return owners[1];
        if(b.troops.isEmpty() && b.bots.isEmpty())return 3;
        return b.ticks>=20*300 ? (owners[1]==0?3:owners[1]) : 0;
    }
}
