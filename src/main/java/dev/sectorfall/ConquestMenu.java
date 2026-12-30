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

@EventBusSubscriber(modid=Sectorfall.ID,value=Dist.CLIENT)
public final class ConquestMenu extends Screen {
    private static final int[] SIZES={SectorfallField.DEFAULT_TEAM_SIZE,100,8,25};
    private final Screen back;
    private int count,index;
    private ConquestSettings.Length length=ConquestSettings.Length.STANDARD;
    private Button lengths;
    private Component scoringLabel(){return Component.literal(length.description(SIZES[count]));}
    private Conquest.Brain brain=Conquest.Brain.RC12;
    private Component brainLabel(){
        return Component.literal(brain==Conquest.Brain.RC12?"AI · RC12":"AI · Coordinated");
    }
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
            count=(count+1)%SIZES.length;b.setMessage(sizeLabel());lengths.setMessage(scoringLabel());
        }).bounds(x-136,y+7,132,20).build());
        addRenderableWidget(Button.builder(roleLabel(),b->{
            index=(index+1)%Conquest.Role.values().length;b.setMessage(roleLabel());
        }).bounds(x+4,y+7,132,20).build());
        addRenderableWidget(Button.builder(brainLabel(),b->{
            brain=brain==Conquest.Brain.RC12?Conquest.Brain.COORDINATED:Conquest.Brain.RC12;
            b.setMessage(brainLabel());
        }).bounds(x-136,y+47,132,20).build());
        lengths=addRenderableWidget(Button.builder(scoringLabel(),b->{
            var choices=ConquestSettings.Length.values();
            length=choices[(length.ordinal()+1)%choices.length];b.setMessage(scoringLabel());
        }).bounds(x+4,y+47,132,20).build());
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
        for(int i=0;i<SectorfallField.COUNT;i++){
            var point=SectorfallField.OPENING.points().get(i);
            int px=x+point.x()*5/2,py=y-46+point.z()*2/3;
            int color=point.initialOwner()==1?0xFF54D6FF:point.initialOwner()==2?0xFFFF9F51:0xFFF1F4FA;
            g.fill(px-8,py-8,px+8,py+8,color);
            g.fill(px-7,py-7,px+7,py+7,0xFF142737);
            g.drawCenteredString(font,point.id(),px,py-4,color);
        }
        g.drawCenteredString(font,"INCLUDING YOU",x-70,y-6,0xFF8FC8E6);
        g.drawCenteredString(font,"INFANTRY CLASS",x+70,y-6,0xFF8FC8E6);
        String info=switch(index){
            case 0->"Assault deals 15% more combat damage.";
            case 1->"Heavy takes 25% less combat damage.";
            default->"Marksman deals 40% more at 24+ blocks.";
        };
        g.drawCenteredString(font,info,x,y+33,0xFFE2F1FF);
        g.drawCenteredString(font,"Flat Survival · Commands on · Keep inventory",x,y+102,0xFF9DB0C6);
    }
    ConquestSettings selectedSettings(){return ConquestSettings.forLength(SIZES[count],length);}
    private void createArena(){
        String name="Sectorfall-"+UUID.randomUUID().toString().substring(0,12);
        var rules=new GameRules();
        rules.getRule(GameRules.RULE_KEEPINVENTORY).set(true,null);
        var settings=new LevelSettings(name,GameType.SURVIVAL,false,Difficulty.NORMAL,true,rules,WorldDataConfiguration.DEFAULT);
        ConquestLaunch.request(name,selectedSettings(),Conquest.Role.values()[index],brain);
        minecraft.createWorldOpenFlows().createFreshLevel(name,settings,new WorldOptions(7262L,false,false),
            access->access.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(),this);
    }
}
