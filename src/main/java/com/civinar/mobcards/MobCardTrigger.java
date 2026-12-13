package com.civinar.mobcards;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.CriterionValidator;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.server.level.ServerPlayer;

import java.util.Optional;

/**
 * One trigger shared by the three card achievements; each advancement names the
 * action it listens for.
 */
public class MobCardTrigger extends SimpleCriterionTrigger<MobCardTrigger.TriggerInstance> {

    public static final MobCardTrigger INSTANCE = new MobCardTrigger();

    private MobCardTrigger() {
    }

    @Override
    public Codec<TriggerInstance> codec() {
        return TriggerInstance.CODEC;
    }

    public void trigger(ServerPlayer player, String action) {
        this.trigger(player, instance -> instance.matches(action));
    }

    public record TriggerInstance(Optional<ContextAwarePredicate> player, String action)
            implements SimpleCriterionTrigger.SimpleInstance {

        public static final Codec<TriggerInstance> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                ContextAwarePredicate.CODEC.optionalFieldOf("player").forGetter(TriggerInstance::player),
                Codec.STRING.fieldOf("action").forGetter(TriggerInstance::action)
        ).apply(instance, TriggerInstance::new));

        public boolean matches(String action) {
            return this.action.equals(action);
        }

        @Override
        public void validate(CriterionValidator validator) {
        }
    }
}
