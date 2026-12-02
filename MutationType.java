package com.symbiote;

import java.util.Arrays;

public enum MutationType {
    EXTRA_ARMS("extra_arms", 5, "Лишние руки"),
    TENTACLES("tentacles", 5, "Щупальца"),
    SPIDER_LEGS("spider_legs", 6, "Паучьи ноги"),
    POISON_CLAWS("poison_claws", 4, "Ядовитые когти"),
    CHITIN_ARMOR("chitin_armor", 4, "Хитиновая броня"),
    PREDATOR_EYES("predator_eyes", 3, "Глаза хищника"),
    GILLS("gills", 3, "Жабры"),
    FIRE_GLANDS("fire_glands", 4, "Огненные железы"),
    LONG_LEGS("long_legs", 3, "Длинные ноги");

    public final String id;
    public final int cost;
    public final String title;

    MutationType(String id, int cost, String title) {
        this.id = id;
        this.cost = cost;
        this.title = title;
    }

    public static MutationType byId(String id) {
        return Arrays.stream(values()).filter(m -> m.id.equals(id)).findFirst().orElse(null);
    }
}
