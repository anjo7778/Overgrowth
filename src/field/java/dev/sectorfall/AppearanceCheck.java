package dev.sectorfall;

import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.EquipmentSlot;
import static dev.sectorfall.FieldTest.*;

/** Hosted, generated materials only. Never request or inspect a player skin. */
final class AppearanceCheck {
    static void client(Minecraft mc, FieldRenderer renderer, Fighter first, Rig rig){
        var second=Sectorfall.TROOPER.get().create(mc.level);
        Object playerRenderer=mc.getEntityRenderDispatcher().getRenderer(mc.player);
        Object secondRenderer=mc.getEntityRenderDispatcher().getRenderer(second);
        check(playerRenderer!=renderer && !(playerRenderer instanceof FieldRenderer),"player renderer replaced");
        check(secondRenderer==renderer && first!=second && rig.layered && rig.skinApplied,"NPC shared setup");
        var pose=(FieldRenderer.Pose)renderer.getModel();
        check(rig.texture.equals(renderer.getTextureLocation(first)) && rig.texture.equals(renderer.getTextureLocation(second)),
                "NPC atlas mismatch");
        check(first.gear()==Fighter.FULL && second.gear()==Fighter.FULL,"default cosmetic armor");
        first.gear(Fighter.BODY);
        visible(pose,first,Fighter.BODY);
        visible(pose,second,Fighter.FULL);
        first.gear(Fighter.BODY|Fighter.ARMOR);
        visible(pose,first,5);
        visible(pose,second,Fighter.FULL);
        first.gear(Fighter.FULL);
        visible(pose,first,Fighter.FULL);
        check(Rig.load(Path.of("fixture-missing"),false)==null && Rig.load(Path.of("fixture-invalid"),false)==null,
                "missing or invalid rig did not fall back");
        check(FieldRenderer.fallback(false).getPath().equals("textures/entity/player/wide/steve.png")
                && !rig.texture.equals(FieldRenderer.fallback(false)),"fallback texture");
        log("PASS NPC shared generated base, independent helmet and armor, separate player renderer, missing and invalid fallback");
    }
    static void visible(FieldRenderer.Pose pose,Fighter f,int expected){
        pose.setupAnim(f,0,0,0,0,0);
        var r=pose.rig;
        int layers=0;
        for(var bone:r.parts.values())for(var face:bone.faces)if(face.visible(r.mask,r.cutoff))layers|=face.layer();
        check(layers==expected,"layer leakage "+layers);
    }
    static void deployed(Battle b){
        for(var f:b.troops)check(f.gear()==Fighter.FULL && f.getItemBySlot(EquipmentSlot.HEAD).isEmpty()
            && f.getItemBySlot(EquipmentSlot.CHEST).isEmpty(),"appearance tied to vanilla armor");
        log("PASS Conquest troopers full visual mask with empty vanilla head and chest slots");
    }
}
