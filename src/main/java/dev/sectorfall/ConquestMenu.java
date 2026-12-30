package dev.sectorfall;

import java.util.Locale;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.*;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ScreenEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

@EventBusSubscriber(modid=Sectorfall.ID,value=Dist.CLIENT)
public final class ConquestMenu extends Screen {
    private static final int[] SIZES={8,25,50,100};
    private final Screen back;
    private int count,index;
    private record Launch(String world,int size,Conquest.Role role){}
    private static volatile Launch pending;
    private ConquestMenu(Screen back){
        super(Component.literal("Sectorfall · Conquest"));
        this.back=back;
    }
    // Leave NeoForge, accessibility and other mods' title controls in place.
    @SubscribeEvent public static void title(ScreenEvent.Init.Post e){
        if(!(e.getScreen() instanceof TitleScreen home) || Minecraft.getInstance().isDemo())return;
        int x=home.width/2-100;
        e.addListener(Button.builder(Component.literal("§bSECTORFALL  §7/  §fConquest"),
            button->Minecraft.getInstance().setScreen(new ConquestMenu(home))).bounds(x,4,200,20).build());
    }
    private Component sizeLabel(){return Component.literal(SIZES[count]+" vs "+SIZES[count]);}
    private Component roleLabel(){return Component.literal(Conquest.Role.values()[index].name().toLowerCase(Locale.ROOT));}
    @Override protected void init(){
        int x=width/2, y=height/2;
        addRenderableWidget(Button.builder(sizeLabel(),b->{
            count=(count+1)%SIZES.length;b.setMessage(sizeLabel());
        }).bounds(x-136,y+7,132,20).build());
        addRenderableWidget(Button.builder(roleLabel(),b->{
            index=(index+1)%Conquest.Role.values().length;b.setMessage(roleLabel());
        }).bounds(x+4,y+7,132,20).build());
        addRenderableWidget(Button.builder(Component.literal("Create new arena"),b->{
            b.active=false;createArena();
        }).bounds(x-136,y+77,177,20).build());
        addRenderableWidget(Button.builder(Component.literal("Back"),b->onClose()).bounds(x+45,y+77,91,20).build());
    }
    @Override public void onClose(){minecraft.setScreen(back);}
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float delta){
        g.fillGradient(0,0,width,height,0xFF101F30,0xFF07101A);
        int x=width/2,y=height/2;
        for(int i=-6;i<=6;i++)g.fill(x+i*22,y-76,x+i*22+1,y-17,0xFF1F3547);
        for(int i=0;i<4;i++)g.fill(x-132,y-76+19*i,x+133,y-75+19*i,0xFF1F3547);
        g.drawCenteredString(font,"S E C T O R F A L L    /    CONQUEST",x,y-105,0xFFA6E9FF);
        g.drawCenteredString(font,"Hold more sectors to drain enemy tickets.",x,y-91,0xFFBDCAD8);
        for(int i=0;i<7;i++){
            int px=x+Conquest.GRID[i][0]*5/2,py=y-46+Conquest.GRID[i][1]*2/3;
            int color=i<3?0xFF54D6FF:i>3?0xFFFF9F51:0xFFF1F4FA;
            g.fill(px-8,py-8,px+8,py+8,color);
            g.fill(px-7,py-7,px+7,py+7,0xFF142737);
            g.drawCenteredString(font,String.valueOf((char)('A'+i)),px,py-4,color);
        }
        g.drawCenteredString(font,"TEAM SIZE",x-70,y-6,0xFF8FC8E6);
        g.drawCenteredString(font,"INFANTRY CLASS",x+70,y-6,0xFF8FC8E6);
        String info=switch(index){
            case 0->"Assault deals 15% more combat damage.";
            case 1->"Heavy takes 25% less combat damage.";
            default->"Marksman deals 40% more at 24+ blocks.";
        };
        g.drawCenteredString(font,info,x,y+33,0xFFE2F1FF);
        g.drawCenteredString(font,"New flat Survival world · Commands enabled",x,y+49,0xFF9DB0C6);
        g.drawCenteredString(font,"Keep inventory on · Rounds end on world exit",x,y+60,0xFF9DB0C6);
    }
    private void createArena(){
        String name="Sectorfall-"+UUID.randomUUID().toString().substring(0,12);
        var rules=new GameRules();
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true,null);
        var settings=new LevelSettings(name,GameType.SURVIVAL,false,Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT);
        pending=new Launch(name,SIZES[count],Conquest.Role.values()[index]);
        minecraft.createWorldOpenFlows().createFreshLevel(name,settings,new WorldOptions(7262L,false,false),
            access->access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),this);
    }
    @SubscribeEvent public static void prepare(ServerTickEvent.Post event){
        var request=pending;
        if(request==null)return;
        var server=event.getServer();
        if(!server.isSingleplayer() || !server.getWorldData().getLevelName().equals(request.world) || server.getPlayerCount()!=1)return;
        var p=server.getPlayerList().getPlayers().getFirst();
        var level=server.overworld();
        var pos=p.blockPosition();
        if(p.tickCount<20)return;
        if(!p.onGround() || !level.hasChunksAt(pos.offset(-54,0,-40),pos.offset(54,0,40))){
            if(p.tickCount>600){
                pending=null;p.sendSystemMessage(Component.literal("Move to loaded, level ground and run /og conquest "+request.size));
            }
            return;
        }
        pending=null;
        try{
            var b=Battle.get(level);
            Conquest.start(b,pos,request.size);
            p.sendSystemMessage(Component.literal(b.round.deploy(p,request.role)));
        }catch(IllegalArgumentException|IllegalStateException ex){
            p.sendSystemMessage(Component.literal(ex.getMessage()));
        }
    }
}
