package com.sacredarts.network;

import com.sacredarts.adapter.ScaleAdapter;
import com.sacredarts.data.ModCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: self-compression key held/released (TBD placeholder keybind). */
public class CompressPacket {
    private final boolean held;

    public CompressPacket(boolean held) {
        this.held = held;
    }

    public CompressPacket(FriendlyByteBuf buf) {
        this.held = buf.readBoolean();
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(held);
    }

    public static void handle(CompressPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                        ScaleAdapter.setCompressing(player, data, msg.held));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
