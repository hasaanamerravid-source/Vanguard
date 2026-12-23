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

import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

/**
 * Adds Vanguard's debug line to the client debug-entry registry and enables it in the default and
 * performance profiles. Minecraft 26.4 registers debug entries through
 * {@code BuiltInClientRegistries.DEBUG_SCREEN_ENTRY}, so the entry is added at the end of
 * {@code DebugScreenEntries.bootstrap}.
 *
 * <p>Every existing profile is copied before the new entry is added. Rebuilding the profile map
 * from only DEFAULT and PERFORMANCE would silently discard any additional profiles.</p>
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

        Map<DebugScreenProfile, Map<ResourceKey<DebugScreenEntry>, DebugScreenEntryStatus>> updated =
                new EnumMap<>(DebugScreenProfile.class);
        PROFILES.forEach((profile, entries) -> updated.put(profile, new HashMap<>(entries)));
        updated.computeIfAbsent(DebugScreenProfile.DEFAULT, profile -> new HashMap<>())
                .put(id, DebugScreenEntryStatus.IN_OVERLAY);
        updated.computeIfAbsent(DebugScreenProfile.PERFORMANCE, profile -> new HashMap<>())
                .put(id, DebugScreenEntryStatus.IN_OVERLAY);

        Map<DebugScreenProfile, Map<ResourceKey<DebugScreenEntry>, DebugScreenEntryStatus>> immutable =
                new EnumMap<>(DebugScreenProfile.class);
        updated.forEach((profile, entries) -> immutable.put(profile, Map.copyOf(entries)));
        PROFILES = Collections.unmodifiableMap(immutable);
    }
}
