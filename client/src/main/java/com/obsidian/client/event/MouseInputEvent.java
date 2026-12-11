package com.obsidian.client.event;

public final class MouseInputEvent implements ClientEvent {
    public static final int PRESS = 1;
    public static final MouseInputEvent INSTANCE = new MouseInputEvent();

    private int button;
    private int action;
    private long timeNanos;

    private MouseInputEvent() {
    }

    public MouseInputEvent update(int button, int action, long timeNanos) {
        this.button = button;
        this.action = action;
        this.timeNanos = timeNanos;
        return this;
    }

    public int button() {
        return button;
    }

    public int action() {
        return action;
    }

    public long timeNanos() {
        return timeNanos;
    }
}
