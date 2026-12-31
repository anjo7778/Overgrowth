package dev.overgrowth.casualties;

import java.util.Map;
import net.minecraft.nbt.CompoundTag;

/** Relative mass and sap tints from full rigs. Human values are gameplay defaults. */
record Physiology(double mass, int tint, int riseTicks) {
    private static final Map<String,Physiology> species=Map.of(
        "rifleman", new Physiology(8,0xff870e19,10),
        "rattlepod", new Physiology(15.128,0xffc62f40,15),
        "brambleback", new Physiology(8.229,0xffdc7a26,11),
        "dewcradle", new Physiology(6.642,0xffa4ead8,10),
        "gutmaw", new Physiology(21.155,0xffc23347,18),
        "ironbark", new Physiology(32.953,0xffe0457e,23),
        "sunveil", new Physiology(13.280,0xffc62f40,14),
        "thornmaw", new Physiology(11.189,0xffc3d63a,13));
    static Physiology of(String id) { return species.get(id); }

    // Paths collapse intermediate joints that cannot independently detach.
    static final Map<String,Map<String,String>> parents=Map.of(
        "rattlepod", Map.ofEntries(
                Map.entry("stem_plate", "stem"),
                Map.entry("pressure_sac", "stem"),
                Map.entry("feed_vein_main", "stem"),
                Map.entry("feed_vein_left", "stem"),
                Map.entry("feed_vein_right", "stem"),
                Map.entry("pod_main", "stem"),
                Map.entry("lid_main", "pod_main"),
                Map.entry("seed_chamber_main", "pod_main"),
                Map.entry("stalk_left", "stem"),
                Map.entry("pod_left", "stalk_left"),
                Map.entry("lid_left", "pod_left"),
                Map.entry("seed_chamber_left", "pod_left"),
                Map.entry("stalk_right", "stem"),
                Map.entry("pod_right", "stalk_right"),
                Map.entry("lid_right", "pod_right"),
                Map.entry("seed_chamber_right", "pod_right"),
                Map.entry("arm_low_left", "stem"),
                Map.entry("arm_low_left_tip", "arm_low_left"),
                Map.entry("arm_low_right", "stem"),
                Map.entry("arm_low_right_tip", "arm_low_right"),
                Map.entry("arm_high_left", "stem"),
                Map.entry("arm_high_left_tip", "arm_high_left"),
                Map.entry("arm_high_right", "stem"),
                Map.entry("arm_high_right_tip", "arm_high_right")),
        "brambleback", Map.ofEntries(
                Map.entry("launcher", "spine_2"),
                Map.entry("bract_left", "launcher"),
                Map.entry("bract_right", "launcher"),
                Map.entry("bract_top", "launcher"),
                Map.entry("bract_bottom", "launcher"),
                Map.entry("sap_bladder", "spine_2"),
                Map.entry("quill_2_mid", "spine_2"),
                Map.entry("quill_2_left", "spine_2"),
                Map.entry("quill_2_right", "spine_2"),
                Map.entry("quill_3_mid", "spine_2"),
                Map.entry("quill_3_left", "spine_2"),
                Map.entry("quill_3_right", "spine_2"),
                Map.entry("quill_4_mid", "spine_2"),
                Map.entry("leaf_high_left", "spine_2"),
                Map.entry("leaf_high_right", "spine_2"),
                Map.entry("quill_cane_left", "cane_left_1"),
                Map.entry("leaf_cane_left", "cane_left_1"),
                Map.entry("quill_cane_right", "cane_right_1"),
                Map.entry("leaf_cane_right", "cane_right_1")),
        "dewcradle", Map.ofEntries(
                Map.entry("canopy", "mast_1"),
                Map.entry("frond_1", "canopy"),
                Map.entry("frond_2", "canopy"),
                Map.entry("frond_3", "canopy"),
                Map.entry("frond_4", "canopy"),
                Map.entry("frond_5", "canopy"),
                Map.entry("pod_a", "canopy"),
                Map.entry("pod_b", "canopy"),
                Map.entry("pod_c", "canopy")),
        "gutmaw", Map.ofEntries(
                Map.entry("jaw_lobe_left", "head"),
                Map.entry("teeth_left", "jaw_lobe_left"),
                Map.entry("jaw_lobe_right", "head"),
                Map.entry("teeth_right", "jaw_lobe_right"),
                Map.entry("tongue_1", "head")),
        "ironbark", Map.ofEntries(
                Map.entry("brow_left", "head"),
                Map.entry("brow_right", "head"),
                Map.entry("jaw", "head"),
                Map.entry("plate_crown", "head"),
                Map.entry("sprig", "head"),
                Map.entry("plate_forearm_right", "arm_right_lower"),
                Map.entry("shield", "arm_left_lower"),
                Map.entry("shield_plate_top_outer", "shield"),
                Map.entry("shield_plate_top_inner", "shield"),
                Map.entry("shield_plate_low_outer", "shield"),
                Map.entry("shield_plate_low_inner", "shield"),
                Map.entry("leaf_shoulder_left", "plate_shoulder_left"),
                Map.entry("leaf_shoulder_right", "plate_shoulder_right")),
        "sunveil", Map.ofEntries(
                Map.entry("stem_plate", "stem"),
                Map.entry("vein_left", "stem"),
                Map.entry("vein_right", "stem"),
                Map.entry("head", "stem"),
                Map.entry("balm_reservoir", "head"),
                Map.entry("seed_shield", "head"),
                Map.entry("petal_01", "head"),
                Map.entry("petal_02", "head"),
                Map.entry("petal_03", "head"),
                Map.entry("petal_04", "head"),
                Map.entry("petal_05", "head"),
                Map.entry("petal_06", "head"),
                Map.entry("petal_07", "head"),
                Map.entry("petal_08", "head"),
                Map.entry("petal_09", "head"),
                Map.entry("petal_10", "head"),
                Map.entry("petal_11", "head"),
                Map.entry("petal_12", "head"),
                Map.entry("mantle_1", "head"),
                Map.entry("mantle_2", "head"),
                Map.entry("mantle_3", "head"),
                Map.entry("mantle_4", "head"),
                Map.entry("mantle_5", "head"),
                Map.entry("mantle_6", "head"),
                Map.entry("arm_low_left", "stem"),
                Map.entry("arm_low_left_tip", "arm_low_left"),
                Map.entry("arm_low_right", "stem"),
                Map.entry("arm_low_right_tip", "arm_low_right"),
                Map.entry("arm_high_left", "stem"),
                Map.entry("arm_high_left_tip", "arm_high_left"),
                Map.entry("arm_high_right", "stem"),
                Map.entry("arm_high_right_tip", "arm_high_right")),
        "thornmaw", Map.ofEntries(
                Map.entry("jaw_upper", "head"),
                Map.entry("jaw_lower_left", "head"),
                Map.entry("jaw_lower_right", "head"),
                Map.entry("brow_left", "head"),
                Map.entry("brow_right", "head"),
                Map.entry("throat_sac", "head")));
    static boolean disconnected(String species,String id,CompoundTag t) {
        var tree=parents.get(species);
        if(tree==null) return false;
        for(String parent=tree.get(id);parent!=null;parent=tree.get(parent))
            if(t.getBoolean("lost."+parent)) return true;
        return false;
    }
    static boolean support(String id) {
        return id.endsWith("_leg") || id.startsWith("leg_") || id.startsWith("claw_")
                || id.startsWith("root_") || id.startsWith("grip_") || id.startsWith("stilt_");
    }
    static String cover(String part,boolean left,CompoundTag t) {
        return switch(part) {
            case "heartwood" -> left?"plate_chest_left":"plate_chest_right";
            case "stomach" -> "throat_plate";
            case "pressure_sac" -> "stem_plate";
            case "balm_reservoir" -> {
                int missing=0;
                for(int i=1;i<=12;i++) if(t.getBoolean("lost.petal_"+(i<10?"0":"")+i)) missing++;
                yield missing>=3?"":left?"petal_09":"petal_03";
            }
            default -> "";
        };
    }
}
