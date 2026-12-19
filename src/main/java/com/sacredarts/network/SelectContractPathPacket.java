package com.sacredarts.network;

import com.sacredarts.adapter.CoreBridge;
import com.sacredarts.adapter.IronToJadeAdapter;
import com.sacredarts.aura.AuraType;
import com.sacredarts.core.model.Path;
import com.sacredarts.core.model.PathRegistry;
import com.sacredarts.core.model.SacredBeast;
import com.sacredarts.core.model.Stage;
import com.sacredarts.data.ModCapabilities;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.UUID;
import java.util.function.Supplier;

/** Client -> server: player chose a candidate Path when bonding a shared-aura sacred beast. */
public class SelectContractPathPacket {
    private final String chosenPathId;
    private final String beastSpecies;
    private final String auraId;
    private final String beastStageId;
    @Nullable private final UUID beastUuid;

    public SelectContractPathPacket(String chosenPathId, String beastSpecies, String auraId,
                                    String beastStageId, @Nullable UUID beastUuid) {
        this.chosenPathId = chosenPathId;
        this.beastSpecies = beastSpecies;
        this.auraId = auraId;
        this.beastStageId = beastStageId;
        this.beastUuid = beastUuid;
    }

    public SelectContractPathPacket(FriendlyByteBuf buf) {
        this.chosenPathId = buf.readUtf();
        this.beastSpecies = buf.readUtf();
        this.auraId = buf.readUtf();
        this.beastStageId = buf.readUtf();
        this.beastUuid = buf.readBoolean() ? buf.readUUID() : null;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(chosenPathId);
        buf.writeUtf(beastSpecies);
        buf.writeUtf(auraId);
        buf.writeUtf(beastStageId);
        buf.writeBoolean(beastUuid != null);
        if (beastUuid != null) buf.writeUUID(beastUuid);
    }

    public static void handle(SelectContractPathPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player == null) return;
            Path chosen = PathRegistry.byId(msg.chosenPathId);
            if (chosen == null) return;
            SacredBeast beast = new SacredBeast(
                    msg.beastSpecies,
                    "pure".equals(msg.auraId) ? null : CoreBridge.toCoreAura(AuraType.byId(msg.auraId)),
                    Stage.byId(msg.beastStageId));
            player.getCapability(ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                    IronToJadeAdapter.tryBeginContract(player, data, beast, chosen, msg.beastUuid));
        });
        ctx.get().setPacketHandled(true);
    }
}
