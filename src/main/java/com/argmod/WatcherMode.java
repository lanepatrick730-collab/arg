package com.argmod;

public enum WatcherMode {
    IDLE("idle"),     // stays where it is, just poses
    STALK("stalk"),   // walks toward you, freezes while you look at it
    CHASE("chase"),   // walks toward you fast, never freezes
    FROZEN("frozen"); // completely still, no head tracking

    public final String id;
    WatcherMode(String id) { this.id = id; }

    public static WatcherMode byId(String id) {
        for (WatcherMode m : values()) if (m.id.equalsIgnoreCase(id)) return m;
        return null;
    }

    public static WatcherMode byOrdinal(int i) {
        WatcherMode[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
