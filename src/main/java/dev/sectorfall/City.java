package dev.sectorfall;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

/** A reversible street grid, with three plazas, sheltered alleys and an exposed central lane. */
final class City {
    private final Map<BlockPos,Block> plan=new LinkedHashMap<>();
    private final Campaign match;
    City(Campaign match){
        this.match=match;
        for(int sign:new int[]{-1,1}){
            for(int x:new int[]{-16,0,16})tower(x,sign*16,3,3,x==0?10:7);
            for(int x:new int[]{-8,8}){
                tower(x,sign*7,1,2,4);
                for(int k=-1;k<=1;k++)place(x+k,0,sign*12,Blocks.POLISHED_ANDESITE);
            }
            // Lit low cover in the middle of each intersection. Lanes on both sides stay open.
            for(int z=-1;z<=1;z++){
                place(sign*8,0,z,Blocks.DEEPSLATE_BRICKS);
                place(sign*8,1,z,z==0?Blocks.SEA_LANTERN:Blocks.LIGHT_GRAY_CONCRETE);
            }
            for(int x:new int[]{-21,-5,5,21}){
                for(int y=0;y<4;y++)place(x,y,sign*11,Blocks.POLISHED_DEEPSLATE);
                place(x,4,sign*11,Blocks.SEA_LANTERN);
            }
        }
    }
    private void place(int x,int y,int z,Block block){
        plan.put(match.point(1).relative(match.face.getClockWise(),x).relative(match.face,z).above(y),block);
    }
    private void tower(int x,int z,int w,int d,int height){
        Block accent=x<0?Blocks.CYAN_CONCRETE:x>0?Blocks.ORANGE_CONCRETE:Blocks.WHITE_CONCRETE;
        for(int dx=-w;dx<=w;dx++)for(int dz=-d;dz<=d;dz++)for(int y=0;y<=height;y++){
            boolean end=Math.abs(dx)==w, side=Math.abs(dz)==d;
            if(!end&&!side&&y!=height)continue;
            Block mat=Blocks.LIGHT_GRAY_CONCRETE;
            if(y==0 || y==height)mat=Blocks.DEEPSLATE_TILES;
            else if(y==height-1)mat=accent;
            else if(end&&side)mat=Blocks.GRAY_CONCRETE;
            else if(y%3==2)mat=(dx+dz+y)%4==0?Blocks.SEA_LANTERN:Blocks.BLACK_STAINED_GLASS;
            place(x+dx,y,z+dz,mat);
        }
    }
    void build(ServerLevel level){
        for(var p:plan.keySet()){
            if(!level.hasChunkAt(p)||level.isOutsideBuildHeight(p)||!level.getWorldBorder().isWithinBounds(p)
                    ||!level.getBlockState(p).is(Blocks.AIR)
                    ||!level.getEntitiesOfClass(LivingEntity.class,new AABB(p)).isEmpty())
                throw new IllegalArgumentException("City requires clear air at "+p.toShortString()+". Move to an empty Superflat area.");
        }
        for(var entry:plan.entrySet()){
            if(!level.setBlock(entry.getKey(),entry.getValue().defaultBlockState(),Block.UPDATE_CLIENTS)){
                remove(level);
                throw new IllegalStateException("Could not place the city. Use a clear area.");
            }
        }
    }
    void remove(ServerLevel level){
        for(var entry:plan.entrySet()){
            var pos=entry.getKey();
            if(level.getBlockState(pos).is(entry.getValue()))
                level.setBlock(pos,Blocks.AIR.defaultBlockState(),Block.UPDATE_CLIENTS);
        }
    }
}
