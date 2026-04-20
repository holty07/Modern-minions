package com.holty07.modernminions.entity;

public enum MiningShape {
    STRIP("strip"),   // 1-wide 3-high straight corridor
    DOWN("down"),     // 4-high descending staircase (1 block down per step)
    ESCAPE("escape"), // 4-high ascending staircase (1 block up per step)
    SMART("smart");   // 64-block strip, then 3-block branch right, then done

    private final String id;

    MiningShape(String id) { this.id = id; }

    public String getTranslationKey() { return "shape.modernminions." + id; }
}
