package com.civinar.mobcards.loot;

import com.civinar.mobcards.MobCards;
import com.mojang.serialization.MapCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

public final class MobCardsLoot {

    public static final DeferredRegister<MapCodec<? extends IGlobalLootModifier>> SERIALIZERS =
            DeferredRegister.create(NeoForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS, MobCards.MOD_ID);

    static {
        SERIALIZERS.register("add_cards", () ->
                (MapCodec<? extends IGlobalLootModifier>) AddCardsLootModifier.CODEC);
    }

    private MobCardsLoot() {
    }

    public static void register(IEventBus modBus) {
        SERIALIZERS.register(modBus);
    }
}
