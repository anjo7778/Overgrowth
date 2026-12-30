package dev.sectorfall;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

final class Armory {
    private Armory() {}
    static ResourceLocation id(boolean droid) {
        var blaster = ResourceLocation.parse(droid ? "swb2:e5" : "swb2:dc15a");
        return TimelessAPI.getCommonGunIndex(blaster).isPresent() ? blaster : ResourceLocation.parse("tacz:aug");
    }
    static ItemStack issue(RegistryAccess access, boolean droid) {
        var id = id(droid);
        var data = TimelessAPI.getCommonGunIndex(id).orElseThrow(() ->
                new IllegalArgumentException("Missing " + id + ". Enable the TaCZ default pack or the SWB universal pack.")).getGunData();
        return GunItemBuilder.create().setId(id).setFireMode(data.getFireModeSet().getFirst())
                .setAmmoCount(data.getAmmoAmount()).setHeatData(data.hasHeatData()).build(access);
    }
    static ItemStack ammo(ItemStack stack, int count) {
        var gun = IGun.getIGunOrNull(stack);
        var data = TimelessAPI.getCommonGunIndex(gun.getGunId(stack)).orElseThrow().getGunData();
        return AmmoItemBuilder.create().setId(data.getAmmoId()).setCount(count).build();
    }
}
