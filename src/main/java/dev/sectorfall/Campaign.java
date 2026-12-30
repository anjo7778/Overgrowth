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
        hold=outcome=elapsed=humans=droids=lostH=lostD=shots=0;setDirty();
    }
    BlockPos point(int index){
        return origin.relative(face,25).relative(face.getClockWise(),(index-1)*16);
    }
    Vec3 center(int index){return Vec3.atBottomCenterOf(point(index));}
    Vec3 destination(Fighter f){
        Vec3 target=center(1);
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
        mode=type;
        try { b.spawn(Vec3.atBottomCenterOf(origin),face,h,d,viewer); }
        catch(RuntimeException e){reset();throw e;}
        checkpoint(b);
    }
    void restore(Battle b,UUID viewer){
        if(!b.reload)return;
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
    int step(Battle b){
        int n=balance(b,center(1));
        if(advance(1,n))announce(b,(owners[1]==1?"§bTroopers":"§6Droids")+" captured the point!");
        if(n!=0 && owners[1]==(n>0?1:2) && pressure[1]==0)hold++;
        if(b.ticks%8==0)mark(b,1);
        if(hold>=HOLD)return owners[1];
        if(b.troops.isEmpty() && b.bots.isEmpty())return 3;
        return b.ticks>=20*300 ? (owners[1]==0?3:owners[1]) : 0;
    }
}
