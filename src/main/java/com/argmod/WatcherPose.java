package com.argmod;

public enum WatcherPose {
    STANDING_TILT("tilt", false),
    PEEK_LEFT("peek_left", false),
    PEEK_RIGHT("peek_right", false),
    CRAWLING("crawl", false),
    CEILING_CRAWL("ceiling_crawl", true),
    CEILING_HANG("ceiling_hang", true),
    HUNCHED_STARE("hunch", false),
    ARMS_UP("arms_up", false),
    CRAB_WALK("crab", false),
    SITTING("sit", false),
    LYING("lie", false),
    DOORWAY("doorway", false),
    KNEELING("kneel", false),
    BROKEN_NECK("broken_neck", false),
    CONTORTED("contorted", false),
    FETAL("fetal", false);

    public final String id;
    public final boolean ceiling;

    WatcherPose(String id, boolean ceiling) { this.id = id; this.ceiling = ceiling; }

    public static WatcherPose byId(String id) {
        for (WatcherPose p : values()) if (p.id.equalsIgnoreCase(id)) return p;
        return null;
    }

    public static WatcherPose byOrdinal(int i) {
        WatcherPose[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
