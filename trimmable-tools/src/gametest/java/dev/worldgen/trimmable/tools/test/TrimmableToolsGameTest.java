package dev.worldgen.trimmable.tools.test;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.component.DataComponents;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.SmithingMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.equipment.trim.ArmorTrim;
import net.minecraft.world.level.GameType;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;

import java.util.List;

public class TrimmableToolsGameTest {
	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) throw new GameTestAssertException(Component.literal(message), (int) helper.getTick());
	}

	private static final List<Item> TOOLS = List.of(
		Items.WOODEN_SWORD, Items.STONE_PICKAXE, Items.COPPER_AXE, Items.IRON_SHOVEL, Items.GOLDEN_HOE,
		Items.DIAMOND_SWORD, Items.NETHERITE_PICKAXE
	);

	@GameTest
	public void toolsAreTrimmable(GameTestHelper helper) {
		for (Item item : TOOLS) {
			check(helper, new ItemStack(item).is(ItemTags.TRIMMABLE_ARMOR), item + " should be in #minecraft:trimmable_armor");
		}
		check(helper, new ItemStack(Items.DIAMOND_CHESTPLATE).is(ItemTags.TRIMMABLE_ARMOR), "armor must stay trimmable");
		helper.succeed();
	}

	/** Uses a real smithing table menu: template + tool + material gives a trimmed tool. */
	@GameTest
	public void smithingTableTrimsATool(GameTestHelper helper) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		SmithingMenu menu = new SmithingMenu(1, player.getInventory());
		menu.getSlot(SmithingMenu.TEMPLATE_SLOT).set(new ItemStack(Items.COAST_ARMOR_TRIM_SMITHING_TEMPLATE));
		menu.getSlot(SmithingMenu.BASE_SLOT).set(new ItemStack(Items.DIAMOND_SWORD));
		menu.getSlot(SmithingMenu.ADDITIONAL_SLOT).set(new ItemStack(Items.GOLD_INGOT));
		menu.createResult();
		ItemStack result = menu.getSlot(SmithingMenu.RESULT_SLOT).getItem();
		check(helper, result.is(Items.DIAMOND_SWORD), "smithing table should output a diamond sword, got " + result);
		ArmorTrim trim = result.get(DataComponents.TRIM);
		check(helper, trim != null, "sword should carry a trim");
		check(helper, trim.pattern().is(Identifier.withDefaultNamespace("coast")), "pattern should be coast");
		check(helper, trim.material().is(Identifier.withDefaultNamespace("gold")), "material should be gold");
		helper.succeed();
	}

	/** Trial chamber mobs: the melee equipment table still loads and hands out copper-trimmed swords. */
	@GameTest
	public void trialChamberSwordsGetCopperTrims(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ResourceKey<LootTable> key = ResourceKey.create(Registries.LOOT_TABLE, Identifier.withDefaultNamespace("equipment/trial_chamber_melee"));
		LootTable table = level.getServer().reloadableRegistries().getLootTable(key);
		check(helper, table != LootTable.EMPTY, "equipment/trial_chamber_melee failed to load");
		var zombie = helper.spawn(EntityType.ZOMBIE, 1, 2, 1);
		int swords = 0;
		int trimmed = 0;
		for (int i = 0; i < 40; i++) {
			LootParams params = new LootParams.Builder(level)
				.withParameter(LootContextParams.ORIGIN, zombie.position())
				.withParameter(LootContextParams.THIS_ENTITY, zombie)
				.create(LootContextParamSets.EQUIPMENT);
			for (ItemStack stack : table.getRandomItems(params)) {
				if (!stack.is(ItemTags.SWORDS)) continue;
				swords++;
				ArmorTrim trim = stack.get(DataComponents.TRIM);
				if (trim != null && trim.material().is(Identifier.withDefaultNamespace("copper"))) trimmed++;
			}
		}
		zombie.discard();
		check(helper, swords > 0, "the table rolled no swords");
		check(helper, trimmed == swords, trimmed + " of " + swords + " swords were copper-trimmed, expected all");
		helper.succeed();
	}
}
