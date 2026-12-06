package net.vanguard.neoforge;

import net.minecraft.client.gui.components.debug.DebugScreenEntryStatus;
import net.minecraft.client.gui.components.debug.DebugScreenProfile;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.event.RegisterDebugEntriesEvent;
import net.vanguard.Vanguard;
import net.vanguard.config.VanguardConfigScreen;
import net.vanguard.debug.VanguardDebugEntry;

@Mod(value = Vanguard.MOD_ID, dist = Dist.CLIENT)
public final class VanguardNeoForge {
    public VanguardNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Vanguard.init();
        modEventBus.addListener(VanguardNeoForge::registerDebugEntries);
        modContainer.registerExtensionPoint(IConfigScreenFactory.class,
                (IConfigScreenFactory) (container, modListScreen) -> VanguardConfigScreen.create(modListScreen));
    }

    private static void registerDebugEntries(RegisterDebugEntriesEvent event) {
        Identifier id = Identifier.fromNamespaceAndPath(Vanguard.MOD_ID, "entity_culling");
        event.register(id, new VanguardDebugEntry());
        event.includeInProfile(id, DebugScreenProfile.DEFAULT, DebugScreenEntryStatus.IN_OVERLAY);
        event.includeInProfile(id, DebugScreenProfile.PERFORMANCE, DebugScreenEntryStatus.IN_OVERLAY);
    }
}
