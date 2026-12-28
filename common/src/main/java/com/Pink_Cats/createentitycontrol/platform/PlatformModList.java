package com.Pink_Cats.createentitycontrol.platform;

import com.pinkcats.torque.layer.TorqueLayer;

public final class PlatformModList {
    private PlatformModList() {}

    public static boolean isLoaded(String modId) {
        return TorqueLayer.platform().environment().isModLoaded(modId);
    }
}
