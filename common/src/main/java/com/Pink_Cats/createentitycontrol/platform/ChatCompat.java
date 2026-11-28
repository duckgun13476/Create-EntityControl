package com.Pink_Cats.createentitycontrol.platform;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;

public final class ChatCompat {
    private ChatCompat() {}

    public static MutableComponent literal(String message) {
        return Component.literal(message);
    }

    public static MutableComponent translatable(String key, Object... args) {
        return Component.translatable(key, args);
    }

    public static void sendSystemMessage(ServerPlayer player, Component message) {
        player.sendSystemMessage(message);
    }
}
