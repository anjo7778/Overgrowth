package dev.sectorfall;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;

/** A defender can shelter and then peek from the same ring. Never place blocks. */
final class GuardCover {
    private Vec3 shelter,peek;
    private int until,searchAfter;
    private boolean hidden;
    private static boolean clear(Fighter f,Vec3 stand){
        return f.level().clip(new ClipContext(stand.add(0,f.getEyeHeight(),0),f.enemy.getEyePosition(),
                ClipContext.Block.COLLIDER,ClipContext.Fluid.NONE,f)).getType()==HitResult.Type.MISS;
    }
    void reset(){shelter=peek=null;hidden=false;searchAfter=0;}
    Vec3 choose(Fighter f,Conquest r,Vec3 fallback){
        Vec3 center=r.points[f.order];
        if(f.enemy==null || f.duty==ConquestTactics.Duty.ADVANCE || !Campaign.inside(f.position(),center)){
            shelter=null;return fallback;
        }
        int now=r.b.ticks;
        if(shelter!=null){
            if(now>=until){shelter=null;searchAfter=now+35;f.repath();return fallback;}
            if(!hidden && f.distanceToSqr(shelter)<.65 && !f.hasLineOfSight(f.enemy)){
                hidden=true;until=now+55;
            }
            if(hidden && now>=until-34){
                if(now==until-34)f.repath();
                return peek;
            }
            return shelter;
        }
        if(now<searchAfter || (f.hurtTime==0 && f.distanceToSqr(f.enemy)>14*14))return fallback;
        searchAfter=now+35+Math.floorMod(f.getId(),11);
        var delta=f.enemy.position().subtract(center);
        boolean x=Math.abs(delta.x)>Math.abs(delta.z);
        int dx=x?(delta.x<0?-1:1):0,dz=x?0:(delta.z<0?-1:1);
        for(int depth=2;depth<=4;depth++)for(int off=-2;off<=2;off++){
            var wall=BlockPos.containing(center).offset(dx*depth-dz*off,0,dz*depth+dx*off);
            if(!r.b.level.getBlockState(wall).isCollisionShapeFullBlock(r.b.level,wall)
                || !r.b.level.getBlockState(wall.above()).isCollisionShapeFullBlock(r.b.level,wall.above()))continue;
            Vec3 safe=Vec3.atBottomCenterOf(wall.offset(-dx,0,-dz));
            if(!r.floor(BlockPos.containing(safe)) || clear(f,safe))continue;
            for(int side:new int[]{-2,2}){
                var edge=safe.add(-side*dz,0,side*dx);
                if(edge.distanceToSqr(center)>24 || !r.floor(BlockPos.containing(edge)) || !clear(f,edge))continue;
                shelter=safe;peek=edge;until=now+85;hidden=false;f.repath();
                return shelter;
            }
        }
        return fallback;
    }
    boolean peeking(int tick){return active() && hidden && tick>=until-34;}
    boolean active(){return shelter!=null;}
}
