package com.lostsun;

import net.fabricmc.fabric.api.itemgroup.v1.FabricItemGroup;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricEntityTypeBuilder;
import net.minecraft.entity.EntityDimensions;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.SpawnGroup;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

public class LostSunContent {
    public static final Item FLASHLIGHT = new FlashlightItem(new Item.Settings().maxCount(1));

    /** The visible star of an aggressive strobe. It is never saved to the world. */
    public static final EntityType<StrobeEntity> STROBE = FabricEntityTypeBuilder
            .<StrobeEntity>create(SpawnGroup.MISC, StrobeEntity::new)
            .dimensions(EntityDimensions.fixed(1.0F, 1.0F))
            .trackRangeBlocks(96)
            .trackedUpdateRate(1)
            .disableSaving()
            .disableSummon()
            .build();

    public static final EntityType<StrobeEntity> RED_STROBE = billboard(1.0F);
    public static final EntityType<StrobeEntity> DEMON = billboard(1.0F);

    public static final EntityType<StalkerEntity> STALKER = FabricEntityTypeBuilder
            .<StalkerEntity>create(SpawnGroup.MISC, StalkerEntity::new)
            .dimensions(EntityDimensions.fixed(0.6F, 1.95F))
            .trackRangeBlocks(96)
            .disableSaving()
            .disableSummon()
            .build();

    private static EntityType<StrobeEntity> billboard(float size) {
        return FabricEntityTypeBuilder.<StrobeEntity>create(SpawnGroup.MISC, StrobeEntity::new)
                .dimensions(EntityDimensions.fixed(size, size))
                .trackRangeBlocks(96)
                .trackedUpdateRate(1)
                .disableSaving()
                .disableSummon()
                .build();
    }

    public static void register() {
        Registry.register(Registries.ENTITY_TYPE, new Identifier("lostsun", "red_strobe"), RED_STROBE);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("lostsun", "demon"), DEMON);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("lostsun", "stalker"), STALKER);
        FabricDefaultAttributeRegistry.register(STALKER, StalkerEntity.createAttributes());
        Registry.register(Registries.ITEM, new Identifier("lostsun", "flashlight"), FLASHLIGHT);
        Registry.register(Registries.ENTITY_TYPE, new Identifier("lostsun", "strobe"), STROBE);
        Registry.register(Registries.ITEM_GROUP, new Identifier("lostsun", "items"), FabricItemGroup.builder()
                .displayName(Text.translatable("itemGroup.lostsun"))
                .icon(() -> new ItemStack(FLASHLIGHT))
                .entries((context, entries) -> entries.add(FLASHLIGHT))
                .build());
    }
}
