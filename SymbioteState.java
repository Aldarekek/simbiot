package com.symbiote;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.PersistentState;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Данные симбиотов переживают перезаход и перезапуск мира. */
public class SymbioteState extends PersistentState {
    private static final String KEY = "symbiote_data";

    private final Map<UUID, SymbioteManager.Possession> data = new HashMap<>();

    public static SymbioteState get(MinecraftServer server) {
        return server.getWorld(ServerWorld.OVERWORLD).getPersistentStateManager()
                .getOrCreate(SymbioteState::fromNbt, SymbioteState::new, KEY);
    }

    public Map<UUID, SymbioteManager.Possession> getData() {
        return data;
    }

    public static SymbioteState fromNbt(NbtCompound nbt) {
        SymbioteState state = new SymbioteState();
        NbtCompound root = nbt.getCompound("players");
        for (String key : root.getKeys()) {
            NbtCompound pc = root.getCompound(key);
            SymbioteManager.Possession p = new SymbioteManager.Possession();
            p.hostType = pc.getString("host");
            p.dna = pc.getInt("dna");
            NbtList list = pc.getList("mutations", NbtElement.STRING_TYPE);
            for (int i = 0; i < list.size(); i++) {
                p.mutations.add(list.getString(i));
            }
            if (pc.contains("tint")) {
                p.tintOverride = pc.getString("tint");
            }
            try {
                state.data.put(UUID.fromString(key), p);
            } catch (IllegalArgumentException ignored) {
            }
        }
        return state;
    }

    @Override
    public void writeNbt(NbtCompound nbt) {
        NbtCompound root = new NbtCompound();
        for (Map.Entry<UUID, SymbioteManager.Possession> e : data.entrySet()) {
            SymbioteManager.Possession p = e.getValue();
            NbtCompound pc = new NbtCompound();
            pc.putString("host", p.hostType);
            pc.putInt("dna", p.dna);
            NbtList list = new NbtList();
            for (String m : p.mutations) {
                list.add(NbtString.of(m));
            }
            pc.put("mutations", list);
            if (p.tintOverride != null) {
                pc.putString("tint", p.tintOverride);
            }
            root.put(e.getKey().toString(), pc);
        }
        nbt.put("players", root);
    }
}
