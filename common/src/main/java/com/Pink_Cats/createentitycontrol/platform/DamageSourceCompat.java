package com.Pink_Cats.createentitycontrol.platform;

import com.pinkcats.torque.layer.TorqueLayer;
import net.minecraft.world.damagesource.DamageSource;

public final class DamageSourceCompat {
    private DamageSourceCompat() {}

    public static boolean isFire(DamageSource source) {
        return TorqueLayer.platform().world().isFireDamage(source);
    }
}
