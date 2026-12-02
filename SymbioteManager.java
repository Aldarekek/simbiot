package com.symbiote;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributeModifier;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.mob.MobEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.registry.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.Vec3d;

import java.util.*;

public final class SymbioteManager {
    public static final Identifier SYNC_CHANNEL = new Identifier(SymbioteMod.MOD_ID, "sync");

    private static final UUID ARMS_UUID = UUID.fromString("7b6c2f4e-1111-4a2b-9c3d-555555555555");
    private static final int RANDOM_COST = 3;
    private static final int TARGETED_COST = 5;

    public static class Possession {
        public String hostType;
        public int dna;
        public final Set<String> mutations = new LinkedHashSet<>();
        public String tintOverride;
    }

    private SymbioteManager() {}

    private static SymbioteState state(ServerPlayerEntity player) {
        return SymbioteState.get(player.getServer());
    }

    public static boolean isPossessed(PlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return false;
        return SymbioteState.get(server).getData().containsKey(player.getUuid());
    }

    public static Possession get(PlayerEntity player) {
        MinecraftServer server = player.getServer();
        if (server == null) return null;
        return SymbioteState.get(server).getData().get(player.getUuid());
    }

    // ---------------- вселение и переселение ----------------

    public static boolean possess(ServerPlayerEntity player, MobEntity mob) {
        if (isPossessed(player)) return false;
        SymbioteState st = state(player);
        Possession pos = new Possession();
        pos.hostType = Registries.ENTITY_TYPE.getId(mob.getType()).toString();
        st.getData().put(player.getUuid(), pos);
        st.markDirty();
        mob.discard();

        int color = HostPalette.getColor(pos.hostType);
        player.sendMessage(Text.literal("Симбиот вселился в тело: " + HostPalette.shortName(pos.hostType)
                + ". Мутации окрасились в " + HostPalette.hex(color) + "."), false);
        updateAttributes(player);
        SymbioteNetworking.sendSync(player);
        return true;
    }

    public static void leave(ServerPlayerEntity player) {
        SymbioteState st = state(player);
        Possession pos = st.getData().remove(player.getUuid());
        if (pos == null) {
            player.sendMessage(Text.literal("Ты и так вне чужого тела."), false);
            return;
        }
        st.markDirty();

        Identifier id = Identifier.tryParse(pos.hostType);
        if (id != null) {
            EntityType<?> type = Registries.ENTITY_TYPE.get(id);
            if (type != null) {
                Entity body = type.create(player.getWorld());
                if (body != null) {
                    body.refreshPositionAndAngles(player.getX(), player.getY(), player.getZ(), player.getYaw(), 0.0F);
                    player.getWorld().spawnEntity(body);
                }
            }
        }
        clearModifiers(player);
        player.sendMessage(Text.literal("Ты покинул тело — рядом вырос новый носитель. Все мутации остались с симбиотом."), false);
        SymbioteNetworking.sendSync(player);
    }

    // ---------------- ДНК ----------------

    public static void onPlayerKill(ServerPlayerEntity player, LivingEntity victim) {
        Possession pos = get(player);
        if (pos == null || victim == player) return;
        int gain = 1 + player.getWorld().random.nextInt(3);
        pos.dna += gain;
        state(player).markDirty();
        player.sendMessage(Text.literal("+" + gain + " ДНК (" + pos.dna + " всего)"), true);
        SymbioteNetworking.sendSync(player);
    }

    // ---------------- мутации ----------------

    /** mutation == null — случайная мутация. Возвращает true при успехе. */
    public static boolean mutate(ServerPlayerEntity player, MutationType mutation) {
        Possession pos = get(player);
        if (pos == null) {
            player.sendMessage(Text.literal("Сначала вселитесь в моба: кликните симбиотом по существу."), false);
            return false;
        }
        MutationType target = mutation;
        int cost;
        if (target == null) {
            List<MutationType> missing = new ArrayList<>();
            for (MutationType m : MutationType.values()) {
                if (!pos.mutations.contains(m.id)) missing.add(m);
            }
            if (missing.isEmpty()) {
                player.sendMessage(Text.literal("Симбиот уже вырастил все возможные мутации."), false);
                return false;
            }
            target = missing.get(player.getWorld().random.nextInt(missing.size()));
            cost = RANDOM_COST;
        } else {
            cost = TARGETED_COST;
        }

        if (pos.mutations.contains(target.id)) {
            player.sendMessage(Text.literal("Мутация уже есть."), false);
            return false;
        }
        if (pos.dna < cost) {
            player.sendMessage(Text.literal("Не хватает ДНК: нужно " + cost + ", есть " + pos.dna + "."), false);
            return false;
        }
        pos.dna -= cost;
        pos.mutations.add(target.id);
        state(player).markDirty();

        player.sendMessage(Text.literal("Выросла мутация: " + target.title + "!"), false);
        updateAttributes(player);
        SymbioteNetworking.sendSync(player);
        return true;
    }

    public static void removeMutation(ServerPlayerEntity player, MutationType mutation) {
        Possession pos = get(player);
        if (pos == null || mutation == null) {
            player.sendMessage(Text.literal("Такой мутации нет."), false);
            return;
        }
        if (pos.mutations.remove(mutation.id)) {
            state(player).markDirty();
            player.sendMessage(Text.literal("Мутация удалена: " + mutation.title), false);
            updateAttributes(player);
            SymbioteNetworking.sendSync(player);
        } else {
            player.sendMessage(Text.literal("У тебя нет мутации " + mutation.id), false);
        }
    }

    // ---------------- окраска мутаций ----------------

    public static int currentTint(Possession pos) {
        if (pos.tintOverride != null) {
            try {
                String hex = pos.tintOverride.startsWith("#") ? pos.tintOverride.substring(1) : pos.tintOverride;
                return Integer.parseInt(hex, 16) & 0xFFFFFF;
            } catch (NumberFormatException ignored) {
            }
        }
        return HostPalette.getColor(pos.hostType);
    }

    public static void setTint(ServerPlayerEntity player, String hex) {
        Possession pos = get(player);
        if (pos == null) {
            player.sendMessage(Text.literal("Сначала вселитесь в моба."), false);
            return;
        }
        if (hex == null) {
            pos.tintOverride = null;
            state(player).markDirty();
            player.sendMessage(Text.literal("Цвет сброшен: теперь мутации автоматически подстраиваются под тело."), false);
        } else {
            String clean = hex.startsWith("#") ? hex.substring(1) : hex;
            if (!clean.matches("[0-9a-fA-F]{6}")) {
                player.sendMessage(Text.literal("Нужен цвет в формате #RRGGBB, например #FF00AA."), false);
                return;
            }
            pos.tintOverride = "#" + clean.toUpperCase(Locale.ROOT);
            state(player).markDirty();
            player.sendMessage(Text.literal("Мутации перекрашены в " + pos.tintOverride + "."), false);
        }
        SymbioteNetworking.sendSync(player);
    }

    public static void sendPalette(ServerPlayerEntity player) {
        Possession pos = get(player);
        if (pos == null) {
            player.sendMessage(Text.literal("Сначала вселитесь в моба."), false);
            return;
        }
        player.sendMessage(Text.literal("Цвет мутаций: " + HostPalette.hex(currentTint(pos))
                + (pos.tintOverride != null ? " (задан вручную)" : " (авто, под тело " + HostPalette.shortName(pos.hostType) + ")")
                + ". /symbiote palette #RRGGBB — свой цвет, /symbiote palette reset — авто."), false);
    }

    // ---------------- информационные команды ----------------

    public static void sendStatus(ServerPlayerEntity player) {
        Possession pos = get(player);
        if (pos == null) {
            player.sendMessage(Text.literal("Симбиот вне тела. Кликните симбиотом по мобу, чтобы вселиться."), false);
            return;
        }
        StringBuilder titles = new StringBuilder();
        for (String idStr : pos.mutations) {
            MutationType m = MutationType.byId(idStr);
            if (titles.length() > 0) titles.append(", ");
            titles.append(m == null ? idStr : m.title);
        }
        player.sendMessage(Text.literal("=== Симбиот ==="), false);
        player.sendMessage(Text.literal("Тело: " + HostPalette.shortName(pos.hostType)
                + " | Цвет: " + HostPalette.hex(currentTint(pos))), false);
        player.sendMessage(Text.literal("ДНК: " + pos.dna), false);
        player.sendMessage(Text.literal("Мутации (" + pos.mutations.size() + "): "
                + (titles.length() == 0 ? "нет" : titles.toString())), false);
    }

    public static void sendBody(ServerPlayerEntity player) {
        player.sendMessage(Text.literal("=== Пул мутаций ==="), false);
        Possession pos = get(player);
        for (MutationType m : MutationType.values()) {
            boolean grown = pos != null && pos.mutations.contains(m.id);
            player.sendMessage(Text.literal((grown ? "[+] " : "[ ] ") + m.title + " — " + m.cost + " ДНК"), false);
        }
    }

    // ---------------- тик: таланты тела и эффекты мутаций ----------------

    public static void tickServer(MinecraftServer server) {
        for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
            Possession pos = get(player);
            if (pos == null) continue;
            if (player.age % 40 == 0) {
                applyTalents(player, pos);
            }
        }
    }

    private static void applyTalents(ServerPlayerEntity p, Possession pos) {
        String h = pos.hostType;
        // таланты тела носителя
        if (h.contains("zombie") || h.contains("husk") || h.contains("zoglin") || h.contains("hoglin")) {
            effect(p, StatusEffects.STRENGTH, 1);
        }
        if (h.contains("spider") || h.contains("creeper")) {
            effect(p, StatusEffects.SPEED, 0);
        }
        if (h.contains("enderman") || h.contains("bat") || h.contains("parrot")) {
            effect(p, StatusEffects.NIGHT_VISION, 0);
        }
        if (h.contains("blaze") || h.contains("magma")) {
            effect(p, StatusEffects.FIRE_RESISTANCE, 0);
        }
        if (h.contains("fish") || h.contains("squid") || h.contains("dolphin")
                || h.contains("axolotl") || h.contains("guardian") || h.contains("drowned")) {
            effect(p, StatusEffects.WATER_BREATHING, 0);
        }
        if (h.contains("warden")) {
            effect(p, StatusEffects.RESISTANCE, 1);
        }
        if (h.contains("bee") || h.contains("parrot")) {
            effect(p, StatusEffects.SLOW_FALLING, 0);
        }

        // эффекты мутаций
        for (String idStr : pos.mutations) {
            MutationType m = MutationType.byId(idStr);
            if (m == null) continue;
            switch (m) {
                case SPIDER_LEGS -> {
                    effect(p, StatusEffects.JUMP_BOOST, 1);
                    effect(p, StatusEffects.SLOW_FALLING, 0);
                }
                case CHITIN_ARMOR -> effect(p, StatusEffects.RESISTANCE, 0);
                case PREDATOR_EYES -> effect(p, StatusEffects.NIGHT_VISION, 0);
                case GILLS -> effect(p, StatusEffects.WATER_BREATHING, 0);
                case FIRE_GLANDS -> effect(p, StatusEffects.FIRE_RESISTANCE, 0);
                case LONG_LEGS -> effect(p, StatusEffects.SPEED, 1);
                default -> {}
            }
        }
    }

    private static void effect(ServerPlayerEntity p, StatusEffect effect, int amplifier) {
        p.addStatusEffect(new StatusEffectInstance(effect, 80, amplifier, true, false, false));
    }

    // ---------------- модификатор урона лишних рук ----------------

    public static void updateAttributes(ServerPlayerEntity player) {
        Possession pos = get(player);
        AttributeInstance attr = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attr == null) return;
        clearModifiers(player);
        if (pos != null && pos.mutations.contains("extra_arms")) {
            attr.addPersistentModifier(new EntityAttributeModifier(
                    ARMS_UUID, "symbiote_extra_arms", 2.0, EntityAttributeModifier.Operation.ADDITION));
        }
    }

    public static void clearModifiers(ServerPlayerEntity player) {
        AttributeInstance attr = player.getAttributeInstance(EntityAttributes.GENERIC_ATTACK_DAMAGE);
        if (attr != null) {
            attr.removeModifier(ARMS_UUID);
        }
    }

    // ---------------- боевая логика: когти и щупальца ----------------

    public static boolean handleDamage(LivingEntity target, DamageSource source, float amount) {
        if (source.getAttacker() instanceof ServerPlayerEntity p) {
            Possession pos = get(p);
            if (pos != null && !target.getWorld().isClient) {
                if (pos.mutations.contains("poison_claws")) {
                    target.addStatusEffect(new StatusEffectInstance(StatusEffects.POISON, 100, 0));
                }
                if (pos.mutations.contains("tentacles")) {
                    Vec3d pull = p.getPos().subtract(target.getPos()).normalize().multiply(0.6);
                    target.addVelocity(pull.x, 0.25, pull.z);
                    target.velocityModified = true;
                }
            }
        }
        return true;
    }
}
