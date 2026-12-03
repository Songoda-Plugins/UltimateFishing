package com.songoda.ultimatefishing.player;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

class PlayerDataWriterTest {
    @Test
    void retriesFailedBatchesWithoutAnotherCatch() {
        AtomicInteger attempts = new AtomicInteger();
        List<String> warnings = new ArrayList<>();
        var writer = new PlayerDataWriter(Map::of, counters -> {
            if (attempts.incrementAndGet() == 1) throw new IOException("disk full");
        }, warnings::add);
        writer.markDirty();
        writer.markDirty();
        writer.flush(false);
        writer.flush(false);
        writer.flush(false);
        assertEquals(2, attempts.get());
        assertEquals(List.of("disk full"), warnings);
    }

    @Test
    void resetDuringWriteIsIncludedInTheFinalFlush() throws Exception {
        UUID id = UUID.randomUUID();
        AtomicInteger catches = new AtomicInteger(4);
        CountDownLatch writing = new CountDownLatch(1);
        CountDownLatch resume = new CountDownLatch(1);
        List<Map<UUID, Map<String, Integer>>> writes = new ArrayList<>();
        var writer = new PlayerDataWriter(() -> catches.get() == 0 ? Map.of()
                : Map.of(id, Map.of("Rare", catches.get())), counters -> {
            writes.add(counters);
            if (writes.size() == 1) {
                writing.countDown();
                try {
                    assertTrue(resume.await(5, TimeUnit.SECONDS));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                    throw new IOException(exception);
                }
            }
        }, message -> fail(message));
        var executor = Executors.newFixedThreadPool(2);
        try {
            writer.markDirty();
            var first = executor.submit(() -> writer.flush(false));
            assertTrue(writing.await(5, TimeUnit.SECONDS));
            catches.set(0);
            writer.markDirty();
            var last = executor.submit(() -> writer.flush(true));
            resume.countDown();
            first.get(5, TimeUnit.SECONDS);
            last.get(5, TimeUnit.SECONDS);
            writer.flush(false);
            assertEquals(List.of(Map.of(id, Map.of("Rare", 4)), Map.of()), writes);
        } finally {
            resume.countDown();
            executor.shutdownNow();
        }
    }
}
