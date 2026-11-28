package com.sacredarts.network;

import com.sacredarts.data.IronBody;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Legacy Iron Body selection packet (kept registered for protocol stability). */
public class SelectIronBodyPacket {
    private final IronBody body;

    public SelectIronBodyPacket(IronBody body) {
        this.body = body;
    }

    public SelectIronBodyPacket(FriendlyByteBuf buf) {
        this.body = IronBody.byId(buf.readUtf());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(body.getId());
    }

    public static void handle(SelectIronBodyPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().setPacketHandled(true);
    }
}
