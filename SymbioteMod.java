package com.symbiote;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Identifier;

public class SymbioteMod implements ModInitializer {
    public static final String MOD_ID = "symbiote";

    public static final Item SYMBIOTE = new SymbioteItem(new Item.Settings().maxCount(1));

    @Override
    public void onInitialize() {
        Registry.register(Registries.ITEM, new Identifier(MOD_ID, "symbiote"), SYMBIOTE);

        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
                SymbioteCommands.register(dispatcher));

        ServerTickEvents.END_SERVER_TICK.register(SymbioteManager::tickServer);

        // При входе игрока на сервер отправляем клиенту состояние симбиота.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) ->
                SymbioteNetworking.sendSync(handler.player));

        ServerLivingEntityEvents.AFTER_DEATH.register(SymbioteMod::onDeath);

        // Ядовитые когти и щупальца работают через событие урона.
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(SymbioteManager::handleDamage);
    }

    private static void onDeath(LivingEntity entity, DamageSource source) {
        if (source.getAttacker() instanceof ServerPlayerEntity player) {
            SymbioteManager.onPlayerKill(player, entity);
        }
    }
}
