package dev.sectorfall;

import java.util.Arrays;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;

import static dev.sectorfall.FieldTest.check;
import static dev.sectorfall.FieldTest.log;

/** Development source only. No archived worlds or personal data are used. */
final class RuleCheck {
    private static void reject(Runnable invalid) {
        try { invalid.run(); }
        catch(IllegalArgumentException expected) { return; }
        throw new IllegalStateException("Invalid settings or tick accepted");
    }

    static void run(ServerLevel level) {
        var defaults=ConquestSettings.standard(8);
        check(defaults.equals(new ConquestSettings(8,40,60,40,80,16,16,12000)),"small defaults");
        check(ConquestSettings.standard(100).startingTickets()==300 && ConquestSettings.standard(4).startingTickets()==40,"size scaling");
        reject(()->ConquestSettings.standard(3));
        reject(()->ConquestSettings.standard(101));
        reject(()->new ConquestSettings(8,0,60,40,80,16,16,12000));
        reject(()->new ConquestSettings(8,40,0,40,80,16,16,12000));
        reject(()->new ConquestSettings(8,40,60,0,80,16,16,12000));
        reject(()->new ConquestSettings(8,40,60,40,0,16,16,12000));
        reject(()->new ConquestSettings(8,40,60,40,80,0,16,12000));
        reject(()->new ConquestSettings(8,40,60,40,80,16,0,12000));
        reject(()->new ConquestSettings(8,40,60,40,80,16,16,59));
        var a=SectorfallField.newRound(defaults);
        var b=SectorfallField.newRound(defaults);
        int[] blue=new int[7], orange=new int[7];
        check(a.lead()==0 && a.owner(3)==0 && a.canDeploy(0,0,0) && !a.canDeploy(0,0,1),"initial ownership");
        reject(()->a.advance(1,new int[6],orange));
        orange[6]=-1;reject(()->a.advance(1,blue,orange));orange[6]=0;
        blue[3]=3;
        for(int t=1;t<60;t++)check(a.advance(t,blue,orange)==0,"early capture");
        orange[3]=1;
        a.advance(60,blue,orange);
        reject(()->a.advance(60,blue,orange));
        check(a.progress(3)==59 && a.owner(3)==0,"outnumbered contest");
        orange[3]=0;blue[3]=0;
        a.advance(61,blue,orange);
        check(a.progress(3)==59,"empty point");
        blue[3]=1;
        check(a.advance(62,blue,orange)==8 && a.owner(3)==1,"capture mask");
        check(b.owner(3)==0 && b.tickets(1)==40,"round isolation");
        blue[3]=0;orange[3]=1;
        for(int t=63;t<=80;t++)a.advance(t,blue,orange);
        check(a.tickets(1)==39 && a.progress(3)==-18 && !a.canDeploy(0,3,0),"bleed and spawn lock");
        for(int t=81;t<=122;t++)a.advance(t,blue,orange);
        check(a.owner(3)==2 && a.tickets(1)==38 && a.canDeploy(1,3,0),"recapture and bleed order");
        for(int n=0;n<45;n++){a.casualty(0);a.casualty(1);}
        check(a.tickets(0)==0 && a.tickets(1)==0 && !a.canDeploy(1,3,0),"zero floor");
        a.advance(123,blue,orange);
        check(a.outcome()==3 && a.advance(124,blue,orange)==0,"simultaneous loss and terminal latch");
        var quick=SectorfallField.newRound(new ConquestSettings(4,2,1,2,2,1,12,6));
        Arrays.fill(orange,1);
        check(quick.advance(1,blue,orange)==15 && quick.lead()==-7,"simultaneous captures");
        for(int i=0;i<7;i++)check(!quick.canDeploy(0,i,0),"all spawns lost");
        quick.advance(2,blue,orange);
        quick.casualty(1);
        check(quick.outcome()==2 && quick.tickets(1)==2 && quick.tickets(0)==0,"custom settings and terminal latch");
        var timeout=SectorfallField.newRound(new ConquestSettings(4,8,1,2,1,1,16,3));
        Arrays.fill(orange,0);
        timeout.advance(1,blue,orange);
        timeout.advance(2,blue,orange);
        blue[3]=1;
        timeout.advance(3,blue,orange);
        check(timeout.outcome()==1 && timeout.tickets(0)==timeout.tickets(1),"timed sector tiebreak");
        log("PASS rules defaults, validation, occupancy, bleed, simultaneous captures, rematch isolation and outcomes");
        legacy(level);
    }

    static void legacy(ServerLevel level) {
        var access=level.registryAccess();
        check(!Campaign.read(new CompoundTag(),access).active(),"empty save");
        for(String mode:new String[]{"hold","front","city"}){
            CompoundTag old=new CompoundTag();
            old.putString("mode",mode);
            old.putLong("start",new BlockPos(-32,70,42).asLong());
            old.putInt("face",2);
            old.putIntArray("owners",new int[]{1,0,2});
            old.putIntArray("pressure",new int[]{0,-21,0});
            old.putInt("hold",0);old.putInt("time",241);old.putInt("result",0);
            old.putInt("humans",7);old.putInt("droids",8);
            old.putInt("lostH",1);old.putInt("lostD",2);old.putInt("shots",93);
            old.putInt("maxH",8);old.putInt("maxD",10);
            old.putInt("reserveH",5);old.putInt("reserveD",4);
            var match=Campaign.read(old.copy(),access);
            check(match.active() && match.elapsed==241 && match.pressure[1]==-21,"legacy "+mode);
            check(old.equals(match.save(new CompoundTag(),access)),"legacy save changed "+mode);
        }
        log("PASS legacy empty, hold, front and city campaign NBT fixtures");
    }
}
