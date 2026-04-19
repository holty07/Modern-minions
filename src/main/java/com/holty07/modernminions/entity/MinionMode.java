package com.holty07.modernminions.entity;

public enum MinionMode {
    FIGHT("fight"),
    CHOP("chop"),
    MINE("mine");

    private final String id;

    MinionMode(String id) {
        this.id = id;
    }

    public String getTranslationKey() {
        return "mode.modernminions." + id;
    }
}
