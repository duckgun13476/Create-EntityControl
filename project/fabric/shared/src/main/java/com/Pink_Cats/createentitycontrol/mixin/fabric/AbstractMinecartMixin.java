package com.Pink_Cats.createentitycontrol.mixin.fabric;

import com.Pink_Cats.createentitycontrol.Config;
import com.Pink_Cats.createentitycontrol.platform.DamageSourceCompat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractMinecart.class)
public abstract class AbstractMinecartMixin {
    @Unique
    private DamageSource createentitycontrol$currentDamageSource;

    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void createentitycontrol$blockFireDamage(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir) {
        AbstractMinecart minecart = (AbstractMinecart) (Object) this;
        createentitycontrol$currentDamageSource = source;
        if (Config.minecart_protection && DamageSourceCompat.isFire(source)) {
            minecart.clearFire();
            cir.setReturnValue(false);
        }
    }

    @Redirect(
        method = "hurt",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/vehicle/AbstractMinecart;setDamage(F)V"),
        require = 0
    )
    private void createentitycontrol$quarterIncomingDamage(AbstractMinecart minecart, float damage) {
        if (!Config.minecart_protection) {
            minecart.setDamage(damage);
            return;
        }
        float currentDamage = minecart.getDamage();
        boolean playerAttack = createentitycontrol$currentDamageSource != null
            && createentitycontrol$currentDamageSource.getEntity() instanceof Player;
        float adjustedDamage = playerAttack ? damage : currentDamage + (damage - currentDamage) * 0.25F;
        minecart.setDamage(adjustedDamage);
    }
}
