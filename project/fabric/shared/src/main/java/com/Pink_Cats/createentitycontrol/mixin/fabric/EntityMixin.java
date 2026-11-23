package com.Pink_Cats.createentitycontrol.mixin.fabric;

import com.Pink_Cats.createentitycontrol.Config;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "lavaHurt", at = @At("HEAD"), cancellable = true, require = 0)
    private void createentitycontrol$blockMinecartLavaDamage(CallbackInfo ci) {
        if (Config.minecart_protection && (Object) this instanceof AbstractMinecart minecart) {
            minecart.clearFire();
            ci.cancel();
        }
    }
}
