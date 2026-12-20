package net.dplayend.mergeenchantments;

import net.fabricmc.api.ModInitializer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MergeEnchantments implements ModInitializer {
	public static final String MOD_ID = "merge_enchantments";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		MergeConfig.load();
		LOGGER.info("Merge Enchantments loaded (combineEnchantments={}, blackList={} pairs)",
			MergeConfig.combineEnchantments(), MergeConfig.blackListSize());
	}
}
