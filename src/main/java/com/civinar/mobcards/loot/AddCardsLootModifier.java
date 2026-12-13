package com.civinar.mobcards.loot;

import com.civinar.mobcards.MobCards;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.neoforged.neoforge.common.loot.IGlobalLootModifier;
import net.neoforged.neoforge.common.loot.LootModifier;

/**
 * Adds 1-2 empty cards to a chest roll with the given probability. Applied through
 * the global loot modifier json so the vanilla table itself stays untouched.
 */
public class AddCardsLootModifier extends LootModifier {

    public static final MapCodec<AddCardsLootModifier> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            IGlobalLootModifier.LOOT_CONDITIONS_CODEC.fieldOf("conditions").forGetter(modifier -> modifier.conditions),
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(modifier -> modifier.chance),
            Codec.intRange(1, 64).fieldOf("min").forGetter(modifier -> modifier.min),
            Codec.intRange(1, 64).fieldOf("max").forGetter(modifier -> modifier.max)
    ).apply(instance, AddCardsLootModifier::new));

    private final float chance;
    private final int min;
    private final int max;

    public AddCardsLootModifier(LootItemCondition[] conditions, float chance, int min, int max) {
        super(conditions);
        this.chance = chance;
        this.min = min;
        this.max = max;
    }

    @Override
    public MapCodec<? extends IGlobalLootModifier> codec() {
        return CODEC;
    }

    @Override
    protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> generatedLoot, LootContext context) {
        if (context.getRandom().nextFloat() < this.chance) {
            int added = this.min + context.getRandom().nextInt(this.max - this.min + 1);
            generatedLoot.add(new ItemStack(MobCards.MOB_CARD.get(), added));
        }
        return generatedLoot;
    }
}
