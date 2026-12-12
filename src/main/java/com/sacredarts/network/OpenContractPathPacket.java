package com.sacredarts.network;

import com.sacredarts.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;

/**
 * Server -> client: opens Path selection when a pathless artist bonds a sacred beast
 * whose aura matches multiple candidate Paths (e.g. Water -> Raging Sky or Frozen Blade).
 */
public class OpenContractPathPacket {
    private final String beastSpecies;
    private final String auraId;
    private final String beastStageId;
    @Nullable private final UUID beastUuid;
    private final List<String> candidateIds;
    private final List<String> candidateNames;

    public OpenContractPathPacket(String beastSpecies, String auraId, String beastStageId,
                                  @Nullable UUID beastUuid, List<String> candidateIds, List<String> candidateNames) {
        this.beastSpecies = beastSpecies;
        this.auraId = auraId;
        this.beastStageId = beastStageId;
        this.beastUuid = beastUuid;
        this.candidateIds = candidateIds;
        this.candidateNames = candidateNames;
    }

    public OpenContractPathPacket(FriendlyByteBuf buf) {
        this.beastSpecies = buf.readUtf();
        this.auraId = buf.readUtf();
        this.beastStageId = buf.readUtf();
        this.beastUuid = buf.readBoolean() ? buf.readUUID() : null;
        int n = buf.readVarInt();
        this.candidateIds = new ArrayList<>(n);
        this.candidateNames = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            candidateIds.add(buf.readUtf());
            candidateNames.add(buf.readUtf());
        }
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeUtf(beastSpecies);
        buf.writeUtf(auraId);
        buf.writeUtf(beastStageId);
        buf.writeBoolean(beastUuid != null);
        if (beastUuid != null) buf.writeUUID(beastUuid);
        buf.writeVarInt(candidateIds.size());
        for (int i = 0; i < candidateIds.size(); i++) {
            buf.writeUtf(candidateIds.get(i));
            buf.writeUtf(candidateNames.get(i));
        }
    }

    public static void handle(OpenContractPathPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> ClientPacketHandler.openContractPathScreen(msg));
        ctx.get().setPacketHandled(true);
    }

    public String getBeastSpecies() { return beastSpecies; }
    public String getAuraId() { return auraId; }
    public String getBeastStageId() { return beastStageId; }
    @Nullable public UUID getBeastUuid() { return beastUuid; }
    public List<String> getCandidateIds() { return candidateIds; }
    public List<String> getCandidateNames() { return candidateNames; }
}
