package com.symbiote.client;

import com.symbiote.SymbioteManager;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.LivingEntityFeatureRendererRegistrationCallback;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtElement;
import net.minecraft.nbt.NbtList;
import net.minecraft.util.math.MathHelper;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class SymbioteClient implements ClientModInitializer {
    /** Состояние симбиота, полученное с сервера, для рендера на клиенте. */
    public static final Map<UUID, ClientSync> SYNC = new HashMap<>();

    public static class ClientSync {
        public String hostType;
        public int dna;
        public final Set<String> mutations = new LinkedHashSet<>();
        public String tintOverride;
    }

    @Override
    public void onInitializeClient() {
        ClientPlayNetworking.registerGlobalReceiver(SymbioteManager.SYNC_CHANNEL, (client, handler, buf, sender) -> {
            NbtCompound nbt = buf.readNbt();
            UUID playerId = handler.getPlayer().getUuid();
            client.execute(() -> {
                SYNC.remove(playerId);
                if (nbt != null && nbt.contains("host")) {
                    ClientSync s = new ClientSync();
                    s.hostType = nbt.getString("host");
                    s.dna = nbt.getInt("dna");
                    NbtList list = nbt.getList("mutations", NbtElement.STRING_TYPE);
                    for (int i = 0; i < list.size(); i++) {
                        s.mutations.add(list.getString(i));
                    }
                    if (nbt.contains("tint")) {
                        s.tintOverride = nbt.getString("tint");
                    }
                    SYNC.put(playerId, s);
                }
            });
        });

        // Навешиваем рендер мутаций на модель игрока.
        LivingEntityFeatureRendererRegistrationCallback.EVENT.register((entityType, entityRenderer, helper, context) -> {
            if (entityRenderer instanceof PlayerEntityRenderer) {
                @SuppressWarnings("unchecked")
                LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>> renderer =
                        (LivingEntityRenderer<AbstractClientPlayerEntity, PlayerEntityModel<AbstractClientPlayerEntity>>) entityRenderer;
                helper.register(new SymbioteFeatureRenderer(renderer));
            }
        });
    }

    public static int tintOf(ClientSync s) {
        if (s.tintOverride != null) {
            String hex = s.tintOverride.startsWith("#") ? s.tintOverride.substring(1) : s.tintOverride;
            try {
                return Integer.parseInt(hex, 16) & 0xFFFFFF;
            } catch (NumberFormatException e) {
                return com.symbiote.HostPalette.getColor(s.hostType);
            }
        }
        return com.symbiote.HostPalette.getColor(s.hostType);
    }

    public static float channel(int color, int shift) {
        return MathHelper.clamp(((color >> shift) & 0xFF) / 255.0F, 0.05F, 1.0F);
    }
}
