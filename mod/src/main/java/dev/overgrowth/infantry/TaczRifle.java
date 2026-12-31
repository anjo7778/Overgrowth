package dev.overgrowth.infantry;

import dev.overgrowth.battle.FirstContact;
import dev.overgrowth.casualties.Trauma;
import dev.overgrowth.battle.SectorMoveGoal;

import com.mojang.logging.LogUtils;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import com.tacz.guns.api.item.gun.FireMode;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;

/** One server-side operator per soldier. TaCZ owns ballistics and saved ammo. */
final class TaczRifle {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("tacz", "m4a1");
    private ItemStack drawn;
    private long retryAt;
    private boolean warned;

    void prepare(Rifleman owner) {
        ItemStack stack = owner.getMainHandItem();
        long now = owner.mind().activeTicks();
        if (stack == drawn || now < retryAt) return;
        if (stack.isEmpty()) {
            stack = GunItemBuilder.create().setId(ID).setFireMode(FireMode.SEMI)
                    .setAmmoCount(29).setAmmoInBarrel(true).build(owner.registryAccess());
            if (!(stack.getItem() instanceof IGun gun)) {
                if (!warned) LogUtils.getLogger().warn("Cannot equip {}. Check TaCZ default pack.", ID);
                warned = true;
                retryAt = now + 100;
                return;
            }
            gun.setMaxDummyAmmoAmount(stack, 90);
            gun.setDummyAmmoAmount(stack, 90);
            owner.setItemInHand(InteractionHand.MAIN_HAND, stack);
        }
        if (!(stack.getItem() instanceof IGun gun) || !ID.equals(gun.getGunId(stack))) return;
        IGunOperator operator = IGunOperator.fromLivingEntity(owner);
        operator.initialData();
        operator.draw(owner::getMainHandItem); // TaCZ also refreshes the attachment cache here.
        drawn = stack;
    }

    void trigger(Rifleman owner, float pitch, float yaw) {
        if (!owner.isAlive() || !Trauma.canFire(owner) || SectorMoveGoal.withdrawing(owner)) return;
        if (drawn == null || drawn != owner.getMainHandItem() || drawn.isEmpty()) {
            FirstContact.recordFireCheck(owner, "NOT_EQUIPPED");
            return;
        }
        IGunOperator operator = IGunOperator.fromLivingEntity(owner);
        var outcome = operator.shoot(() -> pitch, () -> yaw);
        FirstContact.recordFireCheck(owner, outcome.name());
        switch (outcome) {
            case NO_AMMO -> operator.reload();
            case NEED_BOLT -> operator.bolt();
            case NOT_DRAW -> drawn = null;
            default -> { } // TaCZ enforces draw, reload and firing cooldowns.
        }
    }
}
