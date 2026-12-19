package com.sacredarts.network;

import com.sacredarts.SacredArts;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** 1.20.1-style simple channel (NetworkRegistry, not the newer ChannelBuilder API). */
public class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SacredArts.MODID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, CastTechniquePacket.class,
                CastTechniquePacket::encode,
                CastTechniquePacket::new,
                CastTechniquePacket::handle);
        CHANNEL.registerMessage(id++, CyclePacket.class,
                CyclePacket::encode,
                CyclePacket::new,
                CyclePacket::handle);
        CHANNEL.registerMessage(id++, SelectIronBodyPacket.class,
                SelectIronBodyPacket::encode,
                SelectIronBodyPacket::new,
                SelectIronBodyPacket::handle);
        CHANNEL.registerMessage(id++, OpenIronBodyPacket.class,
                OpenIronBodyPacket::encode,
                OpenIronBodyPacket::new,
                OpenIronBodyPacket::handle);
        CHANNEL.registerMessage(id++, SyncDataPacket.class,
                SyncDataPacket::encode,
                SyncDataPacket::new,
                SyncDataPacket::handle);
        CHANNEL.registerMessage(id++, SelectPathPacket.class,
                SelectPathPacket::encode,
                SelectPathPacket::new,
                SelectPathPacket::handle);
        CHANNEL.registerMessage(id++, ToggleCopperSightPacket.class,
                ToggleCopperSightPacket::encode,
                ToggleCopperSightPacket::new,
                ToggleCopperSightPacket::handle);
        CHANNEL.registerMessage(id++, ToggleJadeSensePacket.class,
                ToggleJadeSensePacket::encode,
                ToggleJadeSensePacket::new,
                ToggleJadeSensePacket::handle);
        CHANNEL.registerMessage(id++, RequestSpiritScanPacket.class,
                RequestSpiritScanPacket::encode,
                RequestSpiritScanPacket::new,
                RequestSpiritScanPacket::handle);
        CHANNEL.registerMessage(id++, SpiritScanResultPacket.class,
                SpiritScanResultPacket::encode,
                SpiritScanResultPacket::new,
                SpiritScanResultPacket::handle);
        CHANNEL.registerMessage(id++, IronBodyActivePacket.class,
                IronBodyActivePacket::encode,
                IronBodyActivePacket::new,
                IronBodyActivePacket::handle);
        CHANNEL.registerMessage(id++, CompressPacket.class,
                CompressPacket::encode,
                CompressPacket::new,
                CompressPacket::handle);
        CHANNEL.registerMessage(id++, OpenContractPathPacket.class,
                OpenContractPathPacket::encode,
                OpenContractPathPacket::new,
                OpenContractPathPacket::handle);
        CHANNEL.registerMessage(id++, SelectContractPathPacket.class,
                SelectContractPathPacket::encode,
                SelectContractPathPacket::new,
                SelectContractPathPacket::handle);
    }

    /** Push the player's full sacred artist state to their client. */
    public static void syncPlayer(net.minecraft.server.level.ServerPlayer player) {
        player.getCapability(com.sacredarts.data.ModCapabilities.SACRED_ARTIST).ifPresent(data ->
                CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player),
                        new SyncDataPacket(data)));
    }
}
