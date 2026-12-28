package com.Pink_Cats.createentitycontrol.mixin;

import com.Pink_Cats.createentitycontrol.Config;
import com.Pink_Cats.createentitycontrol.platform.DamageSourceCompat;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.VehicleEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// Minecraft 1.21.1 implements hurt on the common base of boats and minecarts.
@Mixin(VehicleEntity.class)
public abstract class VehicleEntityMixin {
    @Inject(method = "hurt", at = @At("HEAD"), cancellable = true)
    private void createentitycontrol$blockFireDamage(DamageSource source, float amount,
                                                      CallbackInfoReturnable<Boolean> cir) {
        if (Config.minecart_protection && (Object) this instanceof AbstractMinecart cart
                && DamageSourceCompat.isFire(source)) {
            cart.clearFire();
            cir.setReturnValue(false);
        }
    }

    @Redirect(method = "hurt", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/entity/vehicle/VehicleEntity;setDamage(F)V"), require = 1, allow = 1)
    private void createentitycontrol$quarterIncomingDamage(VehicleEntity vehicle, float damage,
                                                           DamageSource source, float amount) {
        if (Config.minecart_protection && vehicle instanceof AbstractMinecart
                && !(source.getEntity() instanceof Player)) {
            float previous = vehicle.getDamage();
            damage = previous + (damage - previous) * 0.25F;
        }
        vehicle.setDamage(damage);
    }
}
