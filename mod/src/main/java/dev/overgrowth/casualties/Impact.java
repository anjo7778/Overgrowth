package dev.overgrowth.casualties;

import com.tacz.guns.api.item.IGun;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.*;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.*;
import net.minecraft.world.item.*;
import net.minecraft.world.phys.Vec3;
import java.util.*;

/** Point is relative to feet, rotated back into the victim's frame. Impulse is world-space. */
public record Impact(Vec3 point, Vec3 direction, Vec3 impulse, String weapon, Kind kind, float damage) {
    public enum Kind { BLUNT, GRAZE, PENETRATION, CUT, BLAST }
    static Impact resolve(Mob m,DamageSource s,float damage) {
        var d=s.getDirectEntity();
        var box=m.getBoundingBox();
        var direct=d!=null && d!=s.getEntity();
        Vec3 direction=Trauma.impulse(m,s).normalize();
        if(direction.lengthSqr()<1e-6) direction=new Vec3(0,-1,0);
        Vec3 center=box.getCenter();
        Vec3 origin=direct?d.position():center;
        // Bullet integrations can still report the beginning of a long movement step.
        Vec3 closest=origin.add(direction.scale(center.subtract(origin).dot(direction)));
        Vec3 ray=direction.scale(2+m.getBbHeight()+m.getBbWidth());
        Vec3 start=closest.subtract(ray),end=closest.add(ray);
        Vec3 entry=box.clip(start,end).orElse(center);
        Vec3 exit=box.clip(end,start).orElse(center);
        boolean projectile=s.is(DamageTypeTags.IS_PROJECTILE) || direct;
        ItemStack item=s.getEntity() instanceof LivingEntity attacker?attacker.getMainHandItem():ItemStack.EMPTY;
        String weapon=item.isEmpty()?s.getMsgId():item.getItem() instanceof IGun gun?
                gun.getGunId(item).toString():BuiltInRegistries.ITEM.getKey(item.getItem()).toString();
        Kind kind;
        if(s.is(DamageTypeTags.IS_EXPLOSION)) kind=Kind.BLAST;
        else if(projectile) kind=entry.distanceTo(exit)<.26*m.getBbWidth() || damage<1?
                Kind.GRAZE:Kind.PENETRATION;
        else if(item.getItem() instanceof SwordItem || item.getItem() instanceof AxeItem) kind=Kind.CUT;
        else kind=Kind.BLUNT;
        Vec3 local=entry.subtract(m.position()).yRot((float)Math.toRadians(m.yBodyRot));
        if(!direct && s.getSourcePosition()==null) local=new Vec3(0,m.getBbHeight()*.5,.16);
        double force=Math.min(.55,(.06+damage*.025)*(kind==Kind.BLAST?1.8:kind==Kind.GRAZE?.3:1));
        return new Impact(local,direction,direction.scale(force),weapon,kind,damage);
    }

    float tissue(Mob m,boolean organ) {
        float factor=switch(kind) {
            case GRAZE -> .18f;
            case CUT -> organ?.7f:1.35f;
            case PENETRATION -> organ?1.2f:.88f;
            case BLAST -> 1.3f;
            case BLUNT -> .8f;
        };
        // Local tissue budget only. Vanilla has already applied armor to health.
        if(organ) factor*=1-Math.min(.7f,m.getArmorValue()*.03f);
        return damage*factor;
    }
    private static void put(CompoundTag tag,String id,Vec3 vector) {
        tag.putFloat(id+"X",(float)vector.x);
        tag.putFloat(id+"Y",(float)vector.y);
        tag.putFloat(id+"Z",(float)vector.z);
    }
    static Vec3 get(CompoundTag tag,String id) {
        return new Vec3(tag.getFloat(id+"X"),tag.getFloat(id+"Y"),tag.getFloat(id+"Z"));
    }
    void save(CompoundTag t,String part,Collection<String> affected,long tick) {
        var record=new CompoundTag();
        put(record,"point",point);
        put(record,"direction",direction);
        put(record,"push",impulse);
        record.putString("weapon",weapon);
        record.putString("kind",kind.name());
        record.putString("part",part);
        record.putFloat("damage",damage);
        record.putLong("tick",tick);
        ListTag names=new ListTag();
        for(String id:affected) names.add(StringTag.valueOf(id));
        record.put("affected",names);
        ListTag history=t.getList("history",Tag.TAG_COMPOUND);
        while(history.size()>=8) history.remove(0);
        history.add(record);
        t.put("history",history);
    }
    static CompoundTag latest(CompoundTag t) {
        ListTag history=t.getList("history",Tag.TAG_COMPOUND);
        return history.isEmpty()?new CompoundTag():history.getCompound(history.size()-1);
    }
    static Kind kind(CompoundTag t) {
        return switch(t.getString("kind")) {
            case "GRAZE" -> Kind.GRAZE;
            case "PENETRATION" -> Kind.PENETRATION;
            case "CUT" -> Kind.CUT;
            case "BLAST" -> Kind.BLAST;
            default -> Kind.BLUNT;
        };
    }
}
