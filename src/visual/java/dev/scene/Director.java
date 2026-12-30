package dev.scene;

import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/** Opt-in camera for a disposable flat world. No access to existing saves or art files. */
@Mod(value="scene_director",dist=Dist.CLIENT)
public final class Director {
    private static final String WORLD="Scene-"+UUID.randomUUID();
    private static volatile boolean ready,done;
    private static volatile String photo;
    private static volatile int pose=-1;
    private int title,age;
    private Mob left,right;
    private boolean warned;
    public Director(){
        if(Boolean.getBoolean("profile.fresh")){new Profile();return;}
        if(!Boolean.getBoolean("scene.fresh"))return;
        NeoForge.EVENT_BUS.addListener(this::client);
        NeoForge.EVENT_BUS.addListener(this::server);
        NeoForge.EVENT_BUS.addListener(this::frame);
        System.out.println("SCENE enabled");
    }
    private void client(ClientTickEvent.Post e){
        Minecraft mc=Minecraft.getInstance();
        if(done){
            if(mc.level!=null)mc.level.disconnect();
            mc.disconnect(); mc.stop();return;
        }
        if(mc.screen instanceof TitleScreen && mc.getOverlay()==null && ++title==20){
            var settings=new LevelSettings(WORLD,GameType.CREATIVE,false,Difficulty.PEACEFUL,true,new GameRules(),WorldDataConfiguration.DEFAULT);
            mc.createWorldOpenFlows().createFreshLevel(WORLD,settings,new WorldOptions(7262L,false,false),
                a->a.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),mc.screen);
        }
        if(mc.level==null || mc.player==null || mc.getOverlay()!=null || mc.screen!=null)return;
        mc.options.hideGui=true;
        ready=true;
        int i=pose;
        if(i<0)return;
        for(var entity:mc.level.entitiesForRendering())if(entity instanceof Mob m && unit(m)){
            m.yBodyRot=m.yBodyRotO=0;
            m.yHeadRot=m.yHeadRotO=i==10?34:i==11?-28:0;
            m.setXRot(i==10?-19:i==11?18:0);
            m.xRotO=m.getXRot();
            if(!warned)try{
                // Pose inputs on this project's client entities only. Never used for the live scene.
                float aiming=i<2?0:i==2?.5f:1;
                float moving=i>=12&&i<=17?(i<15?.42f:1):0;
                set(m,"aimWeight",aiming);set(m,"prevAim",aiming);
                set(m,"pace",moving);set(m,"prevPace",moving);
                set(m,"shotWeight",i==8?1:0);set(m,"prevShot",i==8?1:0);
                set(m,"serviceWeight",i==9?1:0);set(m,"prevService",i==9?1:0);
                set(m,"strideDistance",moving>0?(i-12)*5:0);
                set(m,"stepTravel",0);
            }catch(ReflectiveOperationException | RuntimeException problem){
                warned=true;System.out.println("SCENE staging unavailable "+problem.getClass().getSimpleName());
            }
        }
    }
    private static boolean unit(Mob m){return m.getType().getDescriptionId().startsWith("entity.sectorfall.");}
    private static void set(Mob m,String name,float value)throws ReflectiveOperationException{
        var field=m.getClass().getDeclaredField(name);
        field.setAccessible(true); field.setFloat(m,value);
    }
    private void frame(RenderFrameEvent.Post e){
        String name=photo;
        if(name==null)return;
        var mc=Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory,"view-"+name+".png",mc.getMainRenderTarget(),
            c->System.out.println("SCENE shot "+name));
        photo=null;
    }
    private static void command(ServerPlayer p,String order){
        p.server.getCommands().performPrefixedCommand(p.createCommandSourceStack().withPermission(4)
            .withPosition(new Vec3(.5,-60,.5)).withRotation(net.minecraft.world.phys.Vec2.ZERO),"og "+order);
    }
    private static void camera(ServerPlayer p,double x,double z,double eye,double distance,float angle,float pitch){
        double r=Math.toRadians(angle);
        p.teleportTo(p.server.overworld(),x+Math.sin(r)*distance,eye-p.getEyeHeight(),z+Math.cos(r)*distance,180-angle,pitch);
    }
    private void place(ServerPlayer p){
        command(p,"battle 1 1");command(p,"pause");
        for(var entity:p.server.overworld().getAllEntities())if(entity instanceof Mob m && unit(m) && m.isAlive()){
            boolean bot=m.getType().getDescriptionId().endsWith(".droid");
            if(bot)right=m;else left=m;
            m.setNoAi(true);m.teleportTo(bot?1.35:-1.35,-60,10);
            m.setYRot(0);m.setYBodyRot(0);m.setYHeadRot(0);m.setXRot(0);
        }
    }
    private static final String[] VIEWS={"idle","rear","raising","aim","left-side","left-front","right-side","right-front",
        "recoil","service","look-up","look-down","walk-a","walk-b","walk-c","run-a","run-b","run-c",
        "near-detail","mid-detail","far-detail","distant","return-mid","return-near","opposite-a","opposite-b"};
    private void scene(ServerPlayer p,int i){
        pose=i;
        if(i==1)camera(p,0,10,-58.9,2.7,180,0);
        else if(i==4||i==5||i==6||i==7||i>=24){
            boolean a=i==4||i==5||i==24;
            float angle=i>=24?(a?74:-74):(a?-1:1)*(i%2==0?91:46);
            camera(p,a?-1.35:1.35,10,-58.48,i>=24?1.55:1.4,angle,4);
        }else if(i>=18 && i<=23){
            double[] distances={23,25,47,49,46,22};
            camera(p,0,10,-58.95,distances[i-18],0,0);
        }else camera(p,0,10,-58.95,2.6,0,0);
    }
    private void server(ServerTickEvent.Post e){
        var s=e.getServer();
        if(!ready || done || !WORLD.equals(s.getWorldData().getLevelName()) || s.getPlayerCount()!=1 || photo!=null)return;
        ServerPlayer p=s.getPlayerList().getPlayers().getFirst();
        int t=++age;
        var level=s.overworld();
        if(t==1){
            p.setGameMode(GameType.SPECTATOR);
            camera(p,0,10,-58.95,2.6,0,0);
            level.setDayTime(5000);
            level.getGameRules().getRule(GameRules.RULE_DOMOBSPAWNING).set(false,s);
            level.getGameRules().getRule(GameRules.RULE_DAYLIGHT).set(false,s);
        }
        if(t==55){
            place(p);
            if(left==null || right==null){System.out.println("SCENE missing deployment");done=true;return;}
        }
        if(t<85)return;
        int frame=t-85,index=frame/14;
        if(index<VIEWS.length){
            if(frame%14==0)scene(p,index);
            if(frame%14==11)photo=VIEWS[index];
            return;
        }
        int k=frame-VIEWS.length*14;
        if(k==0){
            pose=-1;camera(p,0,10,-58.8,3.1,0,4);
            command(p,"lifetime 8");command(p,"resume");
        }
        if(k==15 || k==35){
            float damage=k==15?4:1000;
            for(Mob m:List.of(left,right))m.hurt(level.damageSources().generic(),damage);
        }
        if(k==19||k==39||k==44||k==54||k==70)photo="damage-"+k;
        if(k==82){
            command(p,"clear");command(p,"effects off");place(p);command(p,"resume");
        }
        if(k==102)for(Mob m:List.of(left,right))m.hurt(level.damageSources().generic(),1000);
        if(k==124)photo="intact";
        if(k==140){
            command(p,"clear");command(p,"effects on");
            camera(p,.5,25.5,-54.5,15,0,15);
            command(p,"city 4 4");
        }
        if(k==170||k==215||k==265||k==340||k==420||k==520)photo="city-"+k;
        if(k==550){
            command(p,"clear");camera(p,0,10,-58.6,6,0,8);
            command(p,"battle 1 1");
            for(var entity:level.getAllEntities())if(entity instanceof Mob m && unit(m) && m.isAlive()){
                boolean bot=m.getType().getDescriptionId().endsWith(".droid");
                m.teleportTo(bot?4:-4,-60,10);
            }
        }
        if(k>=570 && k<=670 && k%5==0)photo="live-"+k;
        if(k==705)command(p,"clear");
        if(k==730)photo="clear";
        if(k==770){System.out.println("SCENE finished");done=true;}
    }
}
