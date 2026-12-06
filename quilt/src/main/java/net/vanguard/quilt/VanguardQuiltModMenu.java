package net.vanguard.quilt;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.vanguard.config.VanguardConfigScreen;

public final class VanguardQuiltModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return VanguardConfigScreen::create;
    }
}
