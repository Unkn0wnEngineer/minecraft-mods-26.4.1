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
		check(helper, trim.pattern().is(net.minecraft.resources.Identifier.withDefaultNamespace("coast")), "pattern should be coast");
		check(helper, trim.material().is(net.minecraft.resources.Identifier.withDefaultNamespace("gold")), "material should be gold");
		helper.succeed();
	}
}
