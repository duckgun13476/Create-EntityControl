package com.Pink_Cats.createentitycontrol.client;

import com.Pink_Cats.createentitycontrol.network.ClusterBlockedSyncPacket;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;

public class CreateEntityControlClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(ClusterBlockedSyncPacket.TYPE,
                (packet, context) -> context.client().execute(() -> ClusterBlockedSyncPacket.handle(packet)));
        HudRenderCallback.EVENT.register((graphics, tickDelta) -> ClusterBlockedOverlay.render(graphics));
    }
}
