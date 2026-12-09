package net.vanguard.neoforge;

import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.components.debug.DebugScreenEntry;
import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AppendDebugScreenProfilesEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.registries.RegisterEvent;
import net.vanguard.Vanguard;
import net.vanguard.config.VanguardConfigScreen;
import net.vanguard.debug.VanguardDebugEntry;

@Mod(value = Vanguard.MOD_ID, dist = Dist.CLIENT)
public final class VanguardNeoForge {
    private static final Identifier DEBUG_ENTRY_ID =
            Identifier.fromNamespaceAndPath(Vanguard.MOD_ID, "entity_culling");
    private static final ResourceKey<DebugScreenEntry> DEBUG_ENTRY =
            ResourceKey.create(ClientRegistries.DEBUG_SCREEN_ENTRY, DEBUG_ENTRY_ID);

    public VanguardNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Vanguard.init();
        modEventBus.addListener(VanguardNeoForge::registerDebugEntry);
        modEventBus.addListener(VanguardNeoForge::appendDebugProfiles);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (container, modListScreen) -> VanguardConfigScreen.create(modListScreen));
    }

    private static void registerDebugEntry(RegisterEvent event) {
        event.register(ClientRegistries.DEBUG_SCREEN_ENTRY, DEBUG_ENTRY_ID, VanguardDebugEntry::new);
    }

    private static void appendDebugProfiles(AppendDebugScreenProfilesEvent event) {
        event.includeInProfile(DEBUG_ENTRY, DebugScreenProfile.DEFAULT, DebugScreenEntryStatus.IN_OVERLAY);
        event.includeInProfile(DEBUG_ENTRY, DebugScreenProfile.PERFORMANCE, DebugScreenEntryStatus.IN_OVERLAY);
    }
}
