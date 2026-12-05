package com.sacredarts.network;

import com.sacredarts.data.ISacredArtist;
import com.sacredarts.data.ModCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: cycling mode changed (0 = none, 1 = internal, 2 = external). */
public class CyclePacket {
    private final ISacredArtist.CycleMode mode;

    public CyclePacket(ISacredArtist.CycleMode mode) {
        this.mode = mode == null ? ISacredArtist.CycleMode.NONE : mode;
    }

    public CyclePacket(FriendlyByteBuf buf) {
        int ord = buf.readVarInt();
        ISacredArtist.CycleMode[] values = ISacredArtist.CycleMode.values();
        this.mode = (ord >= 0 && ord < values.length) ? values[ord] : ISacredArtist.CycleMode.NONE;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(mode.ordinal());
    }

    public static void handle(CyclePacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(d -> d.setCycleMode(msg.mode));
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
