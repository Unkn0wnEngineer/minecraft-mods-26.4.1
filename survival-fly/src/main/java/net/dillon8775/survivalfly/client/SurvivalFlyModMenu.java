package net.dillon8775.survivalfly.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

/** Adds the settings screen to Mod Menu's Configure button. Only loaded when Mod Menu is installed. */
public class SurvivalFlyModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return SurvivalFlyScreen::new;
	}
}
