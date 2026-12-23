package net.vanguard.config;

import me.shedaniel.clothconfig2.api.ConfigBuilder;
import me.shedaniel.clothconfig2.api.ConfigCategory;
import me.shedaniel.clothconfig2.api.ConfigEntryBuilder;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Cloth Config screen exposing every {@link VanguardConfig} field. Values are read from the live
 * config and written back through the saving runnable, which clamps and persists to
 * {@code config/vanguard.json}.
 */
public final class VanguardConfigScreen {
    private VanguardConfigScreen() {
    }

    /** Builds the config screen; {@code parent} is restored when the player closes it. */
    public static Screen create(Screen parent) {
        VanguardConfig config = VanguardConfig.get();

        ConfigBuilder builder = ConfigBuilder.create()
                .setParentScreen(parent)
                .setTitle(Component.translatable("vanguard.config.title"))
                .setSavingRunnable(config::save);

        ConfigEntryBuilder entries = builder.entryBuilder();

        ConfigCategory general = builder.getOrCreateCategory(Component.translatable("vanguard.config.category.general"));
        general.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.enabled"), config.enabled)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("vanguard.config.enabled.tooltip"))
                .setSaveConsumer(value -> config.enabled = value)
                .build());
        general.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.debugLine"), config.debugLine)
                .setDefaultValue(true)
                .setTooltip(Component.translatable("vanguard.config.debugLine.tooltip"))
                .setSaveConsumer(value -> config.debugLine = value)
                .build());

        ConfigCategory predictive = builder.getOrCreateCategory(Component.translatable("vanguard.config.category.predictive"));
        predictive.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.predictiveCulling"), config.predictiveCulling)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.predictiveCulling = value)
                .build());
        predictive.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.predictionStrength"), config.predictionStrength)
                .setDefaultValue(1.0)
                .setMin(0.0).setMax(4.0)
                .setSaveConsumer(value -> config.predictionStrength = value)
                .build());
        predictive.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.maxPredictionOffset"), config.maxPredictionOffset)
                .setDefaultValue(6.0)
                .setMin(0.0).setMax(16.0)
                .setSaveConsumer(value -> config.maxPredictionOffset = value)
                .build());

        ConfigCategory occlusion = builder.getOrCreateCategory(Component.translatable("vanguard.config.category.occlusion"));
        occlusion.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.occlusionCulling"), config.occlusionCulling)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.occlusionCulling = value)
                .build());
        occlusion.addEntry(entries.startIntField(Component.translatable("vanguard.config.occlusionBudget"), config.occlusionBudget)
                .setDefaultValue(24)
                .setMin(0).setMax(128)
                .setSaveConsumer(value -> config.occlusionBudget = value)
                .build());
        occlusion.addEntry(entries.startIntField(Component.translatable("vanguard.config.occlusionCacheMillis"), config.occlusionCacheMillis)
                .setDefaultValue(120)
                .setMin(0).setMax(2000)
                .setSaveConsumer(value -> config.occlusionCacheMillis = value)
                .build());
        occlusion.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.occlusionMinDistance"), config.occlusionMinDistance)
                .setDefaultValue(4.0)
                .setMin(0.0).setMax(32.0)
                .setSaveConsumer(value -> config.occlusionMinDistance = value)
                .build());
        occlusion.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.occlusionMaxDistance"), config.occlusionMaxDistance)
                .setDefaultValue(96.0)
                .setMin(16.0).setMax(256.0)
                .setSaveConsumer(value -> config.occlusionMaxDistance = value)
                .build());
        occlusion.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.blockEntityOcclusion"), config.blockEntityOcclusion)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.blockEntityOcclusion = value)
                .build());
        occlusion.addEntry(entries.startIntField(Component.translatable("vanguard.config.blockEntityOcclusionBudget"), config.blockEntityOcclusionBudget)
                .setDefaultValue(32)
                .setMin(0).setMax(128)
                .setSaveConsumer(value -> config.blockEntityOcclusionBudget = value)
                .build());
        occlusion.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.blockEntityMaxDistance"), config.blockEntityMaxDistance)
                .setDefaultValue(0.0)
                .setMin(0.0).setMax(256.0)
                .setTooltip(Component.translatable("vanguard.config.blockEntityMaxDistance.tooltip"))
                .setSaveConsumer(value -> config.blockEntityMaxDistance = value)
                .build());

        ConfigCategory lod = builder.getOrCreateCategory(Component.translatable("vanguard.config.category.lod"));
        lod.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.foveatedLod"), config.foveatedLod)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.foveatedLod = value)
                .build());
        lod.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.lodNearDistance"), config.lodNearDistance)
                .setDefaultValue(24.0)
                .setMin(4.0).setMax(128.0)
                .setSaveConsumer(value -> config.lodNearDistance = value)
                .build());
        lod.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.lodFarDistance"), config.lodFarDistance)
                .setDefaultValue(64.0)
                .setMin(4.0).setMax(256.0)
                .setSaveConsumer(value -> config.lodFarDistance = value)
                .build());
        lod.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.lodFoveaRatio"), config.lodFoveaRatio)
                .setDefaultValue(0.7)
                .setMin(0.1).setMax(2.0)
                .setSaveConsumer(value -> config.lodFoveaRatio = value)
                .build());
        lod.addEntry(entries.startIntField(Component.translatable("vanguard.config.animationRefreshFrames"), config.animationRefreshFrames)
                .setDefaultValue(4)
                .setMin(2).setMax(20)
                .setSaveConsumer(value -> config.animationRefreshFrames = value)
                .build());
        lod.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.entityRenderDistance"), config.entityRenderDistance)
                .setDefaultValue(1.0)
                .setMin(0.25).setMax(1.0)
                .setTooltip(Component.translatable("vanguard.config.entityRenderDistance.tooltip"))
                .setSaveConsumer(value -> config.entityRenderDistance = value)
                .build());
        lod.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.entityMaxDistance"), config.entityMaxDistance)
                .setDefaultValue(0.0)
                .setMin(0.0).setMax(512.0)
                .setTooltip(Component.translatable("vanguard.config.entityMaxDistance.tooltip"))
                .setSaveConsumer(value -> config.entityMaxDistance = value)
                .build());
        lod.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.blockEntityLod"), config.blockEntityLod)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.blockEntityLod = value)
                .build());
        lod.addEntry(entries.startIntField(Component.translatable("vanguard.config.blockEntityRefreshFrames"), config.blockEntityRefreshFrames)
                .setDefaultValue(4)
                .setMin(2).setMax(20)
                .setSaveConsumer(value -> config.blockEntityRefreshFrames = value)
                .build());

        ConfigCategory particles = builder.getOrCreateCategory(Component.translatable("vanguard.config.category.particles"));
        particles.addEntry(entries.startBooleanToggle(Component.translatable("vanguard.config.particleCulling"), config.particleCulling)
                .setDefaultValue(true)
                .setSaveConsumer(value -> config.particleCulling = value)
                .build());
        particles.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.particleMinDistance"), config.particleMinDistance)
                .setDefaultValue(12.0)
                .setMin(0.0).setMax(64.0)
                .setSaveConsumer(value -> config.particleMinDistance = value)
                .build());
        particles.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.particleFovRatio"), config.particleFovRatio)
                .setDefaultValue(1.0)
                .setMin(0.1).setMax(3.0)
                .setSaveConsumer(value -> config.particleFovRatio = value)
                .build());
        particles.addEntry(entries.startDoubleField(Component.translatable("vanguard.config.particleMaxDistance"), config.particleMaxDistance)
                .setDefaultValue(0.0)
                .setMin(0.0).setMax(256.0)
                .setTooltip(Component.translatable("vanguard.config.particleMaxDistance.tooltip"))
                .setSaveConsumer(value -> config.particleMaxDistance = value)
                .build());

        return builder.build();
    }
}
