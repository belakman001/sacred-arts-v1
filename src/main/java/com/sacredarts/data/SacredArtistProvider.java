package com.sacredarts.data;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.common.capabilities.ICapabilitySerializable;
import net.minecraftforge.common.util.LazyOptional;

/**
 * Capability provider attaching a SacredArtist to every player.
 * Implements ICapabilitySerializable so player data persists across saves/reloads,
 * and lazily re-wraps the backend if invalidated so PlayerEvent.Clone + reviveCaps() works.
 */
public class SacredArtistProvider implements ICapabilitySerializable<CompoundTag> {
    private final SacredArtist backend = new SacredArtist();
    private LazyOptional<ISacredArtist> optional = LazyOptional.of(() -> backend);

    @Override
    public <T> LazyOptional<T> getCapability(Capability<T> cap, Direction side) {
        if (cap == ModCapabilities.SACRED_ARTIST) {
            if (!optional.isPresent()) {
                optional = LazyOptional.of(() -> backend);
            }
            return optional.cast();
        }
        return LazyOptional.empty();
    }

    public void invalidate() {
        optional.invalidate();
    }

    @Override
    public CompoundTag serializeNBT() {
        return backend.serializeNBT();
    }

    @Override
    public void deserializeNBT(CompoundTag tag) {
        backend.deserializeNBT(tag);
    }
}
