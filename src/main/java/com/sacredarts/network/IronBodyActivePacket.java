package com.sacredarts.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Legacy F-key Iron Body active packet (kept registered for protocol stability). */
public class IronBodyActivePacket {
    public IronBodyActivePacket() {}

    public IronBodyActivePacket(FriendlyByteBuf buf) {}

    public void encode(FriendlyByteBuf buf) {}

    public static void handle(IronBodyActivePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
    }
}
