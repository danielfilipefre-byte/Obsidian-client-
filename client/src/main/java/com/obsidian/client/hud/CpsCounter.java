package com.obsidian.client.hud;

public final class CpsCounter {
    private static final int CAPACITY = 64;
    private final long[] clicks = new long[CAPACITY];
    private int next;

    public void recordLeftClick(long timeNanos) {
        clicks[next] = timeNanos;
        next = (next + 1) % clicks.length;
    }

    public int leftClicksPerSecond(long nowNanos) {
        long cutoff = nowNanos - 1_000_000_000L;
        int count = 0;
        for (long time : clicks) {
            if (time > cutoff && time <= nowNanos) {
                count++;
            }
        }
        return count;
    }
}
