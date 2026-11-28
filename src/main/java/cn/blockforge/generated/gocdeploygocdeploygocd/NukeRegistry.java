package cn.blockforge.generated.gocdeploygocdeploygocd;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class NukeRegistry {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(GeneratedMod.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(GeneratedMod.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, GeneratedMod.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, GeneratedMod.MOD_ID);
    public static final DeferredBlock<NukeBlock> NUKE = BLOCKS.registerBlock("goc_nuke", NukeBlock::new);
    public static final DeferredItem<BlockItem> NUKE_ITEM = ITEMS.registerSimpleBlockItem("goc_nuke", NUKE);
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<NukeBlockEntity>> NUKE_ENTITY =
            ENTITIES.register("goc_nuke", () -> new BlockEntityType<>(NukeBlockEntity::new, NUKE.get()));
    public static final DeferredHolder<MenuType<?>, MenuType<NukeMenu>> NUKE_MENU =
            MENUS.register("goc_nuke", () -> IMenuTypeExtension.create(NukeMenu::new));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ENTITIES.register(bus);
        MENUS.register(bus);
        bus.addListener(BuildCreativeModeTabContentsEvent.class, NukeRegistry::creativeTab);
    }

    private static void creativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.REDSTONE_BLOCKS)) event.accept(NUKE_ITEM.toStack());
    }

    private NukeRegistry() { }
}
