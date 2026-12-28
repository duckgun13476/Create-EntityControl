package com.Pink_Cats.createentitycontrol.platform;

import com.pinkcats.torque.layer.TorqueLayer;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class ChatCompat {
    private ChatCompat() {}

    public static MutableComponent literal(String message) {
        return TorqueLayer.platform().chat().literal(message, MutableComponent.class);
    }

    public static MutableComponent translatable(String key, Object... args) {
        return TorqueLayer.platform().chat().translatable(key, MutableComponent.class, args);
    }

    public static void sendSystemMessage(ServerPlayer player, Component message) {
        TorqueLayer.platform().chat().sendSystemMessage(player, message);
    }
}
