package com.symbiote;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.server.network.ServerPlayerEntity;

public final class SymbioteNetworking {
    private SymbioteNetworking() {}

    public static void sendSync(ServerPlayerEntity player) {
        NbtCompound nbt = new NbtCompound();
        SymbioteManager.Possession pos = SymbioteManager.get(player);
        if (pos != null) {
            nbt.putString("host", pos.hostType);
            nbt.putInt("dna", pos.dna);
            NbtList list = new NbtList();
            for (String m : pos.mutations) {
                list.add(NbtString.of(m));
            }
            nbt.put("mutations", list);
            if (pos.tintOverride != null) {
                nbt.putString("tint", pos.tintOverride);
            }
        }
        PacketByteBuf buf = PacketByteBufs.create();
        buf.writeNbt(nbt);
        ServerPlayNetworking.send(player, SymbioteManager.SYNC_CHANNEL, buf);
    }
}
