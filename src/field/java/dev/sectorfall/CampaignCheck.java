package dev.sectorfall;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.level.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.MobSpawnEvent;
import static dev.sectorfall.FieldTest.*;

final class CampaignCheck {
    static volatile boolean watching,shown,cleared,removed,replacedFood,restoredFood;
    static void run(ServerPlayer p,Battle b){
        int t=++phase;
        var level=b.level;
        if(t==1){
            p.server.setDifficulty(Difficulty.NORMAL,true);
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,p.server);
            p.setGameMode(GameType.SURVIVAL);
            p.teleportTo(level,.5,-60,.5,0,0);
            check(CampaignRules.participant(p)==null,"before campaign");
            command(p,"hold 1 1");
            check(b.campaign.active(),"campaign setup");
            b.troops.getFirst().setNoAi(true);b.bots.getFirst().setNoAi(true);
            check(CampaignRules.participant(p)==null,"uninvolved player");
            command(p,"join");
            check(CampaignRules.participant(p)==b,"enlist");
            p.getFoodData().setFoodLevel(0);
            p.setHealth(p.getMaxHealth()-4);
            watching=true;
            check(CampaignRules.arena(level,.5,-60,.5)==b,"arena bounds");
            var zombie=EntityType.ZOMBIE.create(level);
            zombie.moveTo(1,-60,8,0,0);
            var cow=EntityType.COW.create(level);
            cow.moveTo(1,-60,8,0,0);
            check(denied(zombie),"vanilla hostile spawning");
            check(!denied(cow) && !denied(b.troops.getFirst()) && !denied(b.bots.getFirst()),"non-hostile spawning");
            zombie.setTarget(p);
            check(zombie.getTarget()==null,"hostile targeting");
            check(!p.hurt(p.damageSources().mobAttack(zombie),2),"hostile hit");
            zombie.moveTo(128,-60,8,0,0);
            check(!denied(zombie),"outside arena");
            var g=new CampaignRules.Reserve();
            for(int k=0;k<160;k++)g.update(true,true);
            check(g.tired && g.value==0,"exhaustion");
            for(int k=0;k<39;k++)g.update(false,true);
            check(g.tired && g.value==39,"walk recovery lock");
            g.update(true,false);
            check(!g.tired && g.value==41,"rest recovery");
            g.update(true,false);
            check(g.value==43,"stationary recovery");
            log("PASS hostile spawn and target isolation, wildlife, stamina drain and recovery");
        }
        if(t==20){
            check(p.getFoodData().getFoodLevel()==0,"food overwritten");
            p.getFoodData().addExhaustion(12);
            check(!p.hurt(p.damageSources().starve(),1),"starvation");
        }
        if(t==140){
            check(p.getFoodData().getFoodLevel()==0 && p.getHealth()>p.getMaxHealth()-4,"food-independent healing");
            check(shown && replacedFood,"client stamina layer missing");
            var g=b.reserves.get(p.getUUID());
            check(g!=null,"stamina state missing");
            g.value=5;g.tired=true;
            command(p,"leave");
            check(CampaignRules.participant(p)==null && p.getFoodData().getFoodLevel()==0,"leave restores hunger");
            command(p,"join");
            check(b.reserves.get(p.getUUID())==g && g.tired && g.value==5,"rejoin refill");
            p.setSprinting(true);
        }
        if(t==142){
            check(!p.isSprinting(),"exhausted sprint");
            command(p,"clear");
            cleared=true;
            check(CampaignRules.participant(p)==null && b.reserves.isEmpty(),"clear player state");
            var zombie=EntityType.ZOMBIE.create(level);
            zombie.moveTo(1,-60,8,0,0);
            check(!denied(zombie),"spawn after clear");
            p.getFoodData().setFoodLevel(12);
        }
        if(t>=165 && removed && restoredFood){
            check(p.getFoodData().getFoodLevel()==12,"vanilla food outside campaign");
            watching=false;
            p.setGameMode(GameType.SPECTATOR);
            log("PASS campaign food isolation, healing, stamina sync and layer replacement, sprint lock, leave, rejoin and clear");
            log("PASS");closing=true;
        }
        if(t>300)throw new IllegalStateException("client stamina did not clear");
    }
    static boolean denied(Mob mob){
        var e=new MobSpawnEvent.PositionCheck(mob,(net.minecraft.server.level.ServerLevel)mob.level(),MobSpawnType.NATURAL,null);
        NeoForge.EVENT_BUS.post(e);
        return e.getResult()==MobSpawnEvent.PositionCheck.Result.FAIL;
    }
}
