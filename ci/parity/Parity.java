package dev.sectorfall;

import java.util.*;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.TimelessAPI;

final class Parity {
    static final int first=Integer.parseInt(System.getenv("SF_FIRST"));
    static final Stats[] sides={new Stats(),new Stats()};
    static final Map<Integer,Integer> timers=new HashMap<>();
    static final Map<Fighter,Vec3> last=new IdentityHashMap<>();
    static int tick=-1,opening=-1;
    static boolean live;
    static void require(boolean ok,String what){
        if(!ok)throw new IllegalStateException("Parity failure "+what);
    }
    static void log(String msg){System.out.println("SFTEST PARITY "+msg);}
    static class Stats {
        int lives,plans,updates,firsts,scans,locks,attempts,shots,hits,losses,cover,brace,shared,near,samples,behind;
        long delay,rank;
        double raw,damage,metres,range;
        int[] trailingLanes=new int[3]; int trailingNear,trailingShared,trailingCover; int[] lanes=new int[3],orders=new int[7],roles=new int[3];
        String info(){
            return " lives="+lives+" classes="+Arrays.toString(roles)+" plans="+plans+" updates="+updates+" firstTicks="+firsts+
                " rankSum="+rank+" scans="+scans+" delaySum="+delay+" locks="+locks+" rangeSum="+range+
                " attempts="+attempts+" shots="+shots+" incomingEventsByShooter="+hits+" rawSum="+raw+
                " applied="+losses+" hpTakenFromEnemy="+damage+" travel="+metres+" samples="+samples+
                " lanes="+Arrays.toString(lanes)+" objectives="+Arrays.toString(orders)+" nearWall="+near+
                " activeCover="+cover+" bracing="+brace+" sharedTarget="+shared+" trailingSamples="+behind+" trailingLanes="+Arrays.toString(trailingLanes)+" trailingNear="+trailingNear+" trailingShared="+trailingShared+" trailingCover="+trailingCover;
        }
    }
    static Stats stat(Fighter f){return sides[f.droid()?1:0];}
    static void geometry(Battle b,BlockPos o,boolean install){
        int solid=0,holes=0;
        StringBuilder layout=new StringBuilder();
        for(int x=-54;x<=54;x++)for(int z=-40;z<=40;z++){
            var p=o.offset(x,0,z);
            if(!b.level.getBlockState(p.below()).isFaceSturdy(b.level,p.below(),net.minecraft.core.Direction.UP))holes++;
            for(int y=0;y<4;y++)if(!b.level.isEmptyBlock(p.above(y))){
                solid++;layout.append(x+","+y+","+z+"="+b.level.getBlockState(p.above(y))+" ");
                if(layout.length()>1500){log("blocks "+layout);layout.setLength(0);}
            }
        }
        log("origin="+o+" bounds=+-54,+-40 floorY="+(o.getY()-1)+" holes="+holes+" occupiedY0to3="+solid+" blocks="+layout);
        if(install && solid==0 && holes==0){
            for(int x:new int[]{-16,-9,13})for(int z:(x<0?new int[]{-12,6}:new int[]{-6}))
                for(int k=0;k<5;k++)for(int y=0;y<2;y++)
                    require(b.level.setBlockAndUpdate(o.offset(x,y,z+k),Blocks.STONE.defaultBlockState()),"wall");
            geometry(b,o,false);
        }
        if(!install)require(solid==50 && holes==0,"fixture");
    }
    static void setup(Battle b,BlockPos o){geometry(b,o,true); live=true;}
    static void plan(Conquest r,int s){
        if(!live)return;
        var a=sides[s];a.plans++;
        if(s==first)require(a.plans==sides[1-s].plans+1,"plan order");
        else require(a.plans==sides[first].plans,"plan cadence");
        if(a.plans<=2 || a.plans%100==0)
            log("planner="+s+" tick="+r.b.ticks+" own="+r.rules.tickets(s)+" enemy="+r.rules.tickets(1-s)+
                " nearby="+Arrays.deepToString(r.counts)+" mode="+r.brain);
    }
    static final Set<String> seen=new HashSet<>();
    static void normalize(Fighter f){
        if(!live || f.level().isClientSide || f.battle==null || f.battle.round==null)return;
        for(var key:List.of(Attributes.MOVEMENT_SPEED,Attributes.FOLLOW_RANGE,Attributes.ARMOR,Attributes.ARMOR_TOUGHNESS,Attributes.MAX_HEALTH)){
            var a=f.getAttribute(key);
            if(a.getModifiers().isEmpty())continue;
            String entry="droid="+f.droid()+" attr="+key+" base="+a.getBaseValue()+" effective="+a.getValue()+" mods="+a.getModifiers();
            if(seen.size()<24 && seen.add(entry))log("beforeNormalization "+entry);
            for(var mod:List.copyOf(a.getModifiers()))a.removeModifier(mod.id());
        }
    }
    static void verify(Fighter f){
        normalize(f);
        var gun=f.getMainHandItem();
        require(f.getMaxHealth()==40 && f.getArmorValue()==0 && f.getAttributeValue(Attributes.ARMOR_TOUGHNESS)==0 &&
            Math.abs(f.getAttributeValue(Attributes.MOVEMENT_SPEED)-.24)<1e-6 && f.getAttributeValue(Attributes.FOLLOW_RANGE)==96 &&
            IGun.getIGunOrNull(gun).getGunId(gun).toString().equals("swb2:dc15a") &&
            f.role.ordinal()==f.index%3 && (f.cover!=null)==(f.battle.round.command!=null), "kit "+f.index+" side="+f.droid()+" hp="+f.getMaxHealth()+" armor="+f.getArmorValue()+
            " tough="+f.getAttributeValue(Attributes.ARMOR_TOUGHNESS)+" speed="+f.getAttributeValue(Attributes.MOVEMENT_SPEED)+
            " range="+f.getAttributeValue(Attributes.FOLLOW_RANGE)+" role="+f.role+" cover="+(f.cover!=null)+" gun="+gun);
    }
    static void spawn(Fighter f){
        verify(f);
        var a=stat(f);
        require(f.getHealth()==40 && f.index==a.lives++,"life");
        a.roles[f.role.ordinal()]++;
        require(timers.computeIfAbsent(f.index,i->f.delay())==f.delay(),"reaction");
        last.put(f,f.position());
    }
    static void open(Conquest r){
        var data=TimelessAPI.getCommonGunIndex(Armory.id(false)).orElseThrow().getGunData();
        log("first="+first+" points="+Arrays.toString(r.points)+" hp=40 armor=0 speed=.24 follow=96 gun="+Armory.id(false)+
            " ammo="+data.getAmmoAmount()+" heat="+data.hasHeatData()+" mode="+data.getFireModeSet().getFirst()+
            " fixedEventDamage=8 delays="+new TreeMap<>(timers));
    }
    static int rank;
    static void update(Fighter f){
        if(!live)return;
        normalize(f);
        var a=stat(f);
        if(tick!=f.battle.ticks){
            tick=f.battle.ticks;rank=0;a.firsts++;
            if(opening<0){opening=f.droid()?1:0;require(opening==first,"actual opening AI order");}
        }
        a.rank+=rank++;a.updates++;
    }
    static void target(Fighter f,int delay){
        if(!live)return;
        require(delay>=10 && delay<=19,"scan cadence");
        var a=stat(f);a.scans++;a.delay+=delay;
        if(f.enemy!=null){a.locks++;a.range+=f.distanceTo(f.enemy);}
    }
    static void aim(Fighter f,float spread){
        if(!live)return;
        verify(f);
        require(spread==(f.role==Conquest.Role.MARKSMAN?1.2f:2.2f),"accuracy");
        stat(f).attempts++;
    }
    static void shot(Fighter f){if(live)stat(f).shots++;}
    static void hit(Fighter f,float amount,float factor){
        if(!live)return;
        var a=stat(f);a.hits++;a.raw+=amount;
        require(Float.isFinite(amount) && amount>=0,"raw damage");
    }
    static void loss(Fighter f,float delta,float hp){
        if(!live)return;
        var a=stat(f);a.losses++;a.damage+=delta;
        require(Math.abs(delta-Math.min(hp,8))<.001,"effective hp loss "+delta+" from "+hp);
    }
    static void sample(Conquest r){
        if(r.b.ticks%20!=0)return;
        last.keySet().removeIf(f->!f.isAlive());
        for(int s=0;s<2;s++){
            var a=sides[s];
            for(var f:r.side(s))if(f.isAlive()){
                verify(f);
                var p=f.position();var prev=last.put(f,p);
                if(prev!=null)a.metres+=prev.distanceTo(p);
                a.samples++;a.lanes[p.z<-10?0:p.z>10?2:1]++;a.orders[f.order]++;
                boolean trailing=r.rules.tickets(s)<r.rules.tickets(1-s); if(trailing){a.behind++;a.trailingLanes[p.z<-10?0:p.z>10?2:1]++;}
                if(f.cover!=null && f.cover.active()){a.cover++;if(trailing)a.trailingCover++;}
                if(f.covering)a.brace++;
                if(f.team!=null && f.enemy!=null && f.team.members.stream().anyMatch(m->m!=f && m.isAlive() && m.enemy==f.enemy)){a.shared++;if(trailing)a.trailingShared++;}
                var q=f.blockPosition().above();
                for(var pos:BlockPos.betweenClosed(q.offset(-2,0,-2),q.offset(2,0,2)))
                    if(!r.b.level.isEmptyBlock(pos)){a.near++;if(trailing)a.trailingNear++;break;}
            }
            if(r.b.ticks%2400==0)log("checkpoint tick="+r.b.ticks+" side="+s+" tickets="+r.rules.tickets(s)+a.info());
        }
    }
    static void finish(Conquest r,String id){
        live=false;
        for(int s=0;s<2;s++){
            var a=sides[s];
            log("final side="+s+a.info());
            require(a.plans>0 && a.plans==sides[1-s].plans && a.shots>0 && a.losses>0 && a.locks>0 && a.samples>0,"observations");
        }
        log("VERIFIED "+id+" openingFirst="+opening+" winner="+r.rules.outcome());
    }
}
