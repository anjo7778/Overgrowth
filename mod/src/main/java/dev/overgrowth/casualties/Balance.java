package dev.overgrowth.casualties;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;

/** Timers advance only on actual server mob ticks. A medical down overrides temporary falls. */
public enum Balance {
    STEADY(0), BRACE(.10), STUMBLE(.48), FALLEN(1), RISING(.62);
    final double slow;
    Balance(double slow) { this.slow=slow; }
    static Balance read(CompoundTag t) {
        return switch(t.getString("balance")) {
            case "BRACE" -> BRACE;
            case "STUMBLE" -> STUMBLE;
            case "FALLEN" -> FALLEN;
            case "RISING" -> RISING;
            default -> STEADY;
        };
    }
    boolean prone() { return this==FALLEN || this==RISING; }
    private static void set(CompoundTag t,Balance state,int ticks) {
        if(state==STEADY) {
            t.remove("balance");
            t.remove("balanceTicks");
        } else {
            t.putString("balance",state.name());
            t.putInt("balanceTicks",ticks);
        }
    }
    static float supports(String species,CompoundTag t) {
        float count=0;
        for(var p:Anatomy.profiles.get(species)) if(Physiology.support(p.id()))
            count+=t.getBoolean("lost."+p.id())?1:t.getBoolean("tear."+p.id())?.45f:0;
        return count;
    }
    static void strike(Mob m,CompoundTag t,Impact impact) {
        if(!m.isAlive() || Trauma.disabled(Trauma.condition(t))) { set(t,STEADY,0); return; }
        var species=Trauma.profile(m);
        double mass=Physiology.of(species).mass();
        double leverage=.82+.38*impact.point().y/m.getBbHeight();
        double load=impact.impulse().length()*leverage*Math.sqrt(8/mass)
                *(m.onGround()?1:1.25)*(1+.28*supports(species,t));
        Balance next=load>=.34?FALLEN:load>=.17?STUMBLE:BRACE;
        Balance old=read(t);
        if(old.prone()) next=FALLEN;
        if(old==STUMBLE && next==BRACE) return;
        set(t,next,next==FALLEN?18:next==STUMBLE?9:5);
        if(next==STUMBLE || next==FALLEN) {
            Vec3 push=impact.impulse().scale(Math.min(.8,4/mass));
            m.push(push.x,0,push.z);
        }
    }
    static void tick(Mob m,CompoundTag t) {
        if(!t.contains("balance")) return;
        int ticks=t.getInt("balanceTicks");
        if(ticks>1 && !Trauma.disabled(Trauma.condition(t))) {
            t.putInt("balanceTicks",ticks-1);
            return;
        }
        if(read(t)==FALLEN && !Trauma.disabled(Trauma.condition(t))) {
            if(!m.onGround() && !m.isInWater() && !m.isNoGravity()) return;
            int duration=Physiology.of(Trauma.profile(m)).riseTicks()+(int)(6*supports(Trauma.profile(m),t));
            set(t,RISING,duration);
        } else set(t,STEADY,0);
        Trauma.apply(m);
        TraumaSync.send(m,Vec3.ZERO,0);
    }
}
