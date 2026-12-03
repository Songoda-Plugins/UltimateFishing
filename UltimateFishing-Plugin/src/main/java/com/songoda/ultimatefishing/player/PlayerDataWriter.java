package com.songoda.ultimatefishing.player;

import java.io.IOException;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class PlayerDataWriter {
    interface Save {
        void write(Map<UUID, Map<String, Integer>> counters) throws IOException;
    }

    private final Supplier<Map<UUID, Map<String, Integer>>> snapshot;
    private final Save save;
    private final Consumer<String> warn;
    private final AtomicBoolean dirty = new AtomicBoolean();

    PlayerDataWriter(Supplier<Map<UUID, Map<String, Integer>>> snapshot, Save save, Consumer<String> warn) {
        this.snapshot = snapshot;
        this.save = save;
        this.warn = warn;
    }

    void markDirty() {
        dirty.set(true);
    }

    synchronized void flush(boolean force) {
        // Clear before taking the snapshot so updates during I/O request another pass.
        if (!dirty.getAndSet(false) && !force) return;
        try {
            save.write(snapshot.get());
        } catch (IOException | RuntimeException exception) {
            dirty.set(true);
            warn.accept(exception.getMessage());
        }
    }
}
