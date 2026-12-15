package com.stilllife;

import com.stilllife.entity.StillLifeEntity;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.SpawnPlacements;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.level.levelgen.Heightmap;

public class StillLifeMod implements ModInitializer {
    public static final String MOD_ID = "stilllife";

    public static final EntityType<StillLifeEntity> STILL_LIFE_PLAYER = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            id("still_life_player"),
            EntityType.Builder.of(StillLifeEntity::new, MobCategory.MONSTER)
                    .sized(0.6F, 1.8F)
                    .fireImmune()
                    .clientTrackingRange(10)
                    .build("still_life_player"));

    public static final Item STILL_LIFE_SPAWN_EGG = Registry.register(
            BuiltInRegistries.ITEM,
            id("still_life_player_spawn_egg"),
            new SpawnEggItem(STILL_LIFE_PLAYER, 0x3B2A1E, 0x00AAAA, new Item.Properties()));

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }

    @Override
    public void onInitialize() {
        FabricDefaultAttributeRegistry.register(STILL_LIFE_PLAYER, StillLifeEntity.createAttributes());

        SpawnPlacements.register(STILL_LIFE_PLAYER, SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Monster::checkMonsterSpawnRules);

        // Aparición natural muy rara en el Overworld (peso bajo). Bórralo si solo lo quieres con huevo.
        BiomeModifications.addSpawn(BiomeSelectors.foundInOverworld(), MobCategory.MONSTER,
                STILL_LIFE_PLAYER, 2, 1, 1);

        ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS)
                .register(entries -> entries.accept(STILL_LIFE_SPAWN_EGG));
    }
}
