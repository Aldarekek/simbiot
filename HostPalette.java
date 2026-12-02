package com.symbiote;

import java.util.Map;

/**
 * Палитра симбиота: при вселении мутации перекрашиваются под тело носителя.
 * Каждый тип моба задаёт свой оттенок, по умолчанию — фирменный фиолетовый.
 */
public final class HostPalette {
    private static final Map<String, Integer> COLORS = Map.ofEntries(
            Map.entry("minecraft:creeper", 0x53A94A),
            Map.entry("minecraft:zombie", 0x4E7A5E),
            Map.entry("minecraft:husk", 0x8A7A55),
            Map.entry("minecraft:drowned", 0x3F6E5C),
            Map.entry("minecraft:zombie_villager", 0x4E7A5E),
            Map.entry("minecraft:skeleton", 0xC9C9C9),
            Map.entry("minecraft:stray", 0x8FB6C9),
            Map.entry("minecraft:wither_skeleton", 0x3A3A3A),
            Map.entry("minecraft:spider", 0x3B2E33),
            Map.entry("minecraft:cave_spider", 0x0F5C5C),
            Map.entry("minecraft:enderman", 0x1A1A1A),
            Map.entry("minecraft:blaze", 0xF09A2C),
            Map.entry("minecraft:magma_cube", 0xD96A1E),
            Map.entry("minecraft:slime", 0x77C55F),
            Map.entry("minecraft:witch", 0x6B4E71),
            Map.entry("minecraft:villager", 0x9A6B4F),
            Map.entry("minecraft:piglin", 0xE0A45C),
            Map.entry("minecraft:warden", 0x0F4A4A),
            Map.entry("minecraft:pillager", 0x5C6B4A),
            Map.entry("minecraft:vindicator", 0x4A5C6B),
            Map.entry("minecraft:axolotl", 0xF6C4E1),
            Map.entry("minecraft:dolphin", 0x6E8FA3),
            Map.entry("minecraft:squid", 0x22314F),
            Map.entry("minecraft:bee", 0xE9B23C),
            Map.entry("minecraft:parrot", 0xD42A2A)
    );

    public static final int DEFAULT = 0x8A2BE2;

    private HostPalette() {}

    /** Цвет мутаций для тела носителя. */
    public static int getColor(String hostType) {
        return COLORS.getOrDefault(hostType, DEFAULT);
    }

    /** Проверка, есть ли у моба собственный оттенок. */
    public static boolean hasColor(String hostType) {
        return COLORS.containsKey(hostType);
    }

    public static String hex(int color) {
        return String.format("#%06X", color & 0xFFFFFF);
    }

    public static String shortName(String hostType) {
        int i = hostType.indexOf(':');
        return i < 0 ? hostType : hostType.substring(i + 1);
    }
}
