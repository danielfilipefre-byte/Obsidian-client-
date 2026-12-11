package com.obsidian.client.event;

import com.obsidian.client.hud.CpsCounter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class CpsCounterTest {
    @Test
    void countsOnlyClicksWithinTheTrailingSecond() {
        CpsCounter counter = new CpsCounter();
        long now = 5_000_000_000L;
        counter.recordLeftClick(now - 1_500_000_000L);
        counter.recordLeftClick(now - 900_000_000L);
        counter.recordLeftClick(now - 100_000_000L);

        assertEquals(2, counter.leftClicksPerSecond(now));
        assertEquals(0, counter.leftClicksPerSecond(now + 2_000_000_000L));
    }

    @Test
    void retainsTheNewestSamplesWithoutAllocatingAWindowCollection() {
        CpsCounter counter = new CpsCounter();
        long now = 8_000_000_000L;
        for (int index = 0; index < 80; index++) {
            counter.recordLeftClick(now - 1);
        }

        assertEquals(64, counter.leftClicksPerSecond(now));
    }
}
