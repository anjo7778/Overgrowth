package dev.sectorfall;

import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Only integrated, title-created arenas publish a prompt. No round data enters a save. */
@EventBusSubscriber(modid=Sectorfall.ID,value=Dist.CLIENT)
public final class ConquestRoundScreen extends Screen {
    final ConquestLaunch.Prompt view;
    private Conquest.Role selected;
    private ConquestRoundScreen(ConquestLaunch.Prompt view){
        super(Component.literal(switch(view.outcome()){
            case 1->"Victory"; case 2->"Defeat"; case 3->"Draw";
            default->view.waiting()?"Waiting for a safe spawn":"Choose your next class";
        }));
        this.view=view;selected=view.role();
    }
    @SubscribeEvent public static void tick(ClientTickEvent.Post e){
        var mc=Minecraft.getInstance();
        if(mc.getSingleplayerServer()==null || mc.player==null || mc.level==null || mc.getOverlay()!=null)return;
        var prompt=ConquestLaunch.prompt;
        if(prompt!=null && !prompt.user().equals(mc.player.getUUID()))return;
        if(mc.screen instanceof ConquestRoundScreen screen){
            if(screen.view!=prompt)mc.setScreen(prompt==null?null:new ConquestRoundScreen(prompt));
        }else if(prompt!=null && mc.screen==null && mc.player.isAlive())mc.setScreen(new ConquestRoundScreen(prompt));
    }
    @Override public boolean isPauseScreen(){return false;}
    @Override public boolean shouldCloseOnEsc(){return false;}
    private Component label(){
        return Component.literal(selected.name().toLowerCase(Locale.ROOT));
    }
    @Override protected void init(){
        int x=width/2,y=height/2;
        var role=Button.builder(label(),b->{
            var all=Conquest.Role.values();
            selected=all[(selected.ordinal()+1)%all.length];b.setMessage(label());
        }).bounds(x-110,y-17,220,20).build();
        role.active=!view.waiting();addRenderableWidget(role);
        var play=Button.builder(Component.literal(view.outcome()==0?"Deploy":"Rematch"),b->{
            var server=minecraft.getSingleplayerServer();
            var choice=selected;
            if(server!=null)server.execute(()->ConquestLaunch.select(server,view,choice));
        }).bounds(x-110,y+36,106,20).build();
        play.active=!view.waiting();addRenderableWidget(play);
        addRenderableWidget(Button.builder(Component.literal("Exit arena"),b->{
            if(minecraft.level!=null)minecraft.level.disconnect();
            minecraft.disconnect(new TitleScreen());
        }).bounds(x+4,y+36,106,20).build());
    }
    @Override public void renderBackground(GuiGraphics g,int mx,int my,float delta){
        int x=width/2,y=height/2;
        g.fillGradient(0,0,width,height,0xB0101F30,0xEF07101A);
        g.drawCenteredString(font,"S E C T O R F A L L    /    CONQUEST",x,y-89,0xFFA6E9FF);
        g.drawCenteredString(font,getTitle(),x,y-68,0xFFFFFFFF);
        g.drawCenteredString(font,"§bTroopers "+view.blue()+"    §fTickets    §6Droids "+view.orange(),x,y-48,0xFFFFFFFF);
        String info=view.waiting()?"Retrying each second at friendly sectors":switch(selected){
            case ASSAULT->"Assault deals 15% more combat damage.";
            case HEAVY->"Heavy takes 25% less combat damage.";
            case MARKSMAN->"Marksman deals 40% more at 24+ blocks.";
        };
        g.drawCenteredString(font,info,x,y+12,0xFFE2F1FF);
        g.drawCenteredString(font,view.size()+" per team  /  Seven sectors",x,y+68,0xFF9DB0C6);
    }
}
