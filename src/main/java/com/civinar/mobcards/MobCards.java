package com.civinar.mobcards;

import com.civinar.mobcards.client.MobCardClientSetup;
import com.civinar.mobcards.loot.MobCardsLoot;
import com.mojang.logging.LogUtils;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

@Mod(MobCards.MOD_ID)
public final class MobCards {

    public static final String MOD_ID = "mobcards";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MOD_ID);
    public static final DeferredRegister<CreativeModeTab> CREATIVE_MODE_TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MOD_ID);
    public static final DeferredRegister<CriterionTrigger<?>> CRITERIA =
            DeferredRegister.create(Registries.TRIGGER_TYPE, MOD_ID);

    public static final DeferredItem<MobCardItem> MOB_CARD =
            ITEMS.register("mob_card", () -> new MobCardItem(new Item.Properties()));

    public static final DeferredHolder<CriterionTrigger<?>, MobCardTrigger> CARD_TRIGGER =
            CRITERIA.register("card_action", () -> MobCardTrigger.INSTANCE);

    public MobCards(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.SERVER, MobCardsConfig.SPEC);

        ITEMS.register(modBus);
        CREATIVE_MODE_TABS.register(modBus);
        CRITERIA.register(modBus);
        MobCardStarter.register(modBus);
        MobCardsLoot.register(modBus);

        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteract.class,
                MobCardEvents::onEntityInteract);
        NeoForge.EVENT_BUS.addListener(PlayerInteractEvent.EntityInteractSpecific.class,
                MobCardEvents::onEntityInteractSpecific);
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, MobCardStarter::onLogin);
        NeoForge.EVENT_BUS.addListener(VillagerTradesEvent.class, MobCardEvents::onVillagerTrades);

        CREATIVE_MODE_TABS.register("main", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.mobcards"))
                .icon(() -> new ItemStack(MOB_CARD.get()))
                .displayItems((parameters, output) -> {
                    output.accept(new ItemStack(MOB_CARD.get()));
                    output.accept(MobCardItem.sampleCard("minecraft:pig"));
                    output.accept(MobCardItem.sampleCard("minecraft:chicken"));
                })
                .build());

        if (FMLEnvironment.dist == Dist.CLIENT) {
            MobCardClientSetup.init(modBus);
        }
    }
}
