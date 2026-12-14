package br.knocker;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeSpawnEggItem;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.event.entity.EntityAttributeCreationEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import software.bernie.geckolib.GeckoLib;

@Mod(KnockerMod.ID)
public class KnockerMod {
    public static final String ID = "knocker";
    static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(ForgeRegistries.ENTITY_TYPES, ID);
    static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, ID);
    static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, ID);

    public static final RegistryObject<EntityType<Knocker>> KNOCKER = ENTITIES.register("knocker",
            () -> EntityType.Builder.of(Knocker::new, MobCategory.MONSTER).sized(0.6f, 1.8f).clientTrackingRange(10).build("knocker"));
    public static final RegistryObject<Item> WHISPER = ITEMS.register("whisper",
            () -> new WhisperItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> EGG = ITEMS.register("knocker_spawn_egg",
            () -> new ForgeSpawnEggItem(KNOCKER, 0x111111, 0xAA0000, new Item.Properties()));

    public static final RegistryObject<SoundEvent> IDLE = sound("idle"), SPAWN = sound("spawn"), BREATH = sound("breath"),
            SCARE = sound("scare"), DOOR = sound("door"), WINDOW = sound("window");

    private static RegistryObject<SoundEvent> sound(String name) {
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(ID, name)));
    }

    public KnockerMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        GeckoLib.initialize();
        ENTITIES.register(bus);
        ITEMS.register(bus);
        SOUNDS.register(bus);
        bus.addListener((EntityAttributeCreationEvent e) -> e.put(KNOCKER.get(), Knocker.attributes().build()));
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.SPAWN_EGGS) e.accept(EGG);
            if (e.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) e.accept(WHISPER);
        });
    }
}
