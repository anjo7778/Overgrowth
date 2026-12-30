package dev.sectorfall;

/** Disabled unless the development client is sampling. Times are per subsystem and may overlap. */
final class Meter {
    static volatile boolean sampling, tuned=true;
    static volatile boolean tierCache;
    static long quads,near,mid,far;
    static long targeting,paths,effects,bullets,models,checks,draws;
    static void reset(){
        quads=near=mid=far=0;
        targeting=paths=effects=bullets=models=checks=draws=0;
    }
}
