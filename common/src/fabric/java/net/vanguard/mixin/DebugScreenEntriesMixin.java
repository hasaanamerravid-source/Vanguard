package net.vanguard.mixin;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugScreenEntries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.core.Registry;
import net.minecraft.core.WritableRegistry;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.vanguard.Vanguard;
import net.vanguard.debug.VanguardDebugEntry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.HashMap;
import java.util.Map;

/**
 * Adds Vanguard's debug line to the client debug-entry registry and enables it
 * in the default and performance profiles. 26.4 registers debug entries through
 * {@code BuiltInClientRegistries.DEBUG_SCREEN_ENTRY}, so the entry is added at
 * the end of {@code DebugScreenEntries.bootstrap}.
 */
@Mixin(DebugScreenEntries.class)
public abstract class DebugScreenEntriesMixin {
    @Shadow
    @Final
    @Mutable
    public static Map<DebugScreenProfile, Map<ResourceKey<DebugScreenEntry>, DebugScreenEntryStatus>> PROFILES;

    @Inject(method = "bootstrap", at = @At("TAIL"))
    private static void vanguard$registerDebugEntry(WritableRegistry<DebugScreenEntry> registry, CallbackInfo ci) {
        ResourceKey<DebugScreenEntry> id = ResourceKey.create(
                ClientRegistries.DEBUG_SCREEN_ENTRY,
                Identifier.fromNamespaceAndPath(Vanguard.MOD_ID, "entity_culling"));
        Registry.register(registry, id, new VanguardDebugEntry());

        Map<ResourceKey<DebugScreenEntry>, DebugScreenEntryStatus> defaultProfile =
                new HashMap<>(PROFILES.get(DebugScreenProfile.DEFAULT));
        defaultProfile.put(id, DebugScreenEntryStatus.IN_OVERLAY);

        Map<ResourceKey<DebugScreenEntry>, DebugScreenEntryStatus> performanceProfile =
                new HashMap<>(PROFILES.get(DebugScreenProfile.PERFORMANCE));
        performanceProfile.put(id, DebugScreenEntryStatus.IN_OVERLAY);

        PROFILES = Map.of(
                DebugScreenProfile.DEFAULT, Map.copyOf(defaultProfile),
                DebugScreenProfile.PERFORMANCE, Map.copyOf(performanceProfile)
        );
    }
}
