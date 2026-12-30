package dev.sectorfall;

import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid=Sectorfall.ID,value=Dist.CLIENT)
public final class StaminaHud {
    @SubscribeEvent public static void draw(RenderGuiLayerEvent.Pre e){
        if(!VanillaGuiLayers.FOOD_LEVEL.equals(e.getName()))return;
        var mc=Minecraft.getInstance();
        var p=mc.player;
        if(p==null || p.isSpectator() || p.isCreative() || !p.getPersistentData().contains(CampaignRules.HUD))return;
        e.setCanceled(true);
        if(mc.options.hideGui)return;
        var g=e.getGuiGraphics();
        int value=p.getPersistentData().getInt(CampaignRules.HUD);
        int x=g.guiWidth()/2+10,y=g.guiHeight()-mc.gui.rightHeight;
        mc.gui.rightHeight+=10;
        g.fill(x,y,x+81,y+9,0xE5111820);
        int fill=(value&255)*79/CampaignRules.FULL;
        if(fill>0)g.fill(x+1,y+1,x+1+fill,y+8,value>=256?0xFFE58B3A:0xFF188E88);
        g.drawCenteredString(mc.font,value>=256?"Recover":"Stamina",x+40,y,0xFFFFFFFF);
    }
}
