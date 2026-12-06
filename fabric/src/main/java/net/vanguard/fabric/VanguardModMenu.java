package net.vanguard.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.vanguard.config.VanguardConfigScreen;

/**
 * ModMenu entrypoint. ModMenu only instantiates this when it is installed; Cloth
 * Config is a hard dependency of Vanguard, so the screen it builds always exists.
 */
public final class VanguardModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return VanguardConfigScreen::create;
    }
}
