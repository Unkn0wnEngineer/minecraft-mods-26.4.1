package net.dplayend.mergeenchantments.test;

import net.dplayend.mergeenchantments.MergeConfig;
import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import net.minecraft.world.level.GameType;

import java.util.Set;

public class MergeEnchantmentsGameTest {
	private static void check(GameTestHelper helper, boolean condition, String message) {
		if (!condition) throw new GameTestAssertException(Component.literal(message), (int) helper.getTick());
	}

	private static Holder<Enchantment> ench(GameTestHelper helper, ResourceKey<Enchantment> key) {
		return helper.getLevel().registryAccess().lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(key);
	}

	private static ItemStack tool(GameTestHelper helper, Item item, ResourceKey<Enchantment> key, int level) {
		ItemStack stack = new ItemStack(item);
		stack.enchant(ench(helper, key), level);
		return stack;
	}

	private static ItemStack book(GameTestHelper helper, ResourceKey<Enchantment> key, int level) {
		ItemStack stack = new ItemStack(Items.ENCHANTED_BOOK);
		ItemEnchantments.Mutable stored = new ItemEnchantments.Mutable(ItemEnchantments.EMPTY);
		stored.set(ench(helper, key), level);
		stack.set(DataComponents.STORED_ENCHANTMENTS, stored.toImmutable());
		return stack;
	}

	/** Runs a real anvil (survival player with plenty of levels) and returns the result slot. */
	private static ItemStack anvil(GameTestHelper helper, ItemStack left, ItemStack right) {
		Player player = helper.makeMockPlayer(GameType.SURVIVAL);
		player.experienceLevel = 100;
		AnvilMenu menu = new AnvilMenu(1, player.getInventory());
		menu.getSlot(AnvilMenu.INPUT_SLOT).set(left);
		menu.getSlot(AnvilMenu.ADDITIONAL_SLOT).set(right);
		menu.createResult();
		return menu.getSlot(AnvilMenu.RESULT_SLOT).getItem();
	}

	private static int level(GameTestHelper helper, ItemStack stack, ResourceKey<Enchantment> key) {
		return EnchantmentHelper.getItemEnchantmentLevel(ench(helper, key), stack);
	}

	private static void pair(GameTestHelper helper, ResourceKey<Enchantment> a, ResourceKey<Enchantment> b) {
		check(helper, Enchantment.areCompatible(ench(helper, a), ench(helper, b)), a.identifier() + " should merge with " + b.identifier());
	}

	@GameTest
	public void allVanillaConflictGroupsMerge(GameTestHelper helper) {
		MergeConfig.setForTesting(false, Set.of());
		pair(helper, Enchantments.PROTECTION, Enchantments.FIRE_PROTECTION);
		pair(helper, Enchantments.BLAST_PROTECTION, Enchantments.PROJECTILE_PROTECTION);
		pair(helper, Enchantments.INFINITY, Enchantments.MENDING);
		pair(helper, Enchantments.MULTISHOT, Enchantments.PIERCING);
		pair(helper, Enchantments.SHARPNESS, Enchantments.SMITE);
		pair(helper, Enchantments.SMITE, Enchantments.BANE_OF_ARTHROPODS);
		pair(helper, Enchantments.DENSITY, Enchantments.BREACH);
		pair(helper, Enchantments.SILK_TOUCH, Enchantments.FORTUNE);
		pair(helper, Enchantments.FROST_WALKER, Enchantments.DEPTH_STRIDER);
		pair(helper, Enchantments.RIPTIDE, Enchantments.LOYALTY);
		pair(helper, Enchantments.RIPTIDE, Enchantments.CHANNELING);
		helper.succeed();
	}

	@GameTest
	public void anvilMergesSilkTouchAndFortune(GameTestHelper helper) {
		MergeConfig.setForTesting(false, Set.of());
		ItemStack result = anvil(helper, tool(helper, Items.DIAMOND_PICKAXE, Enchantments.SILK_TOUCH, 1), book(helper, Enchantments.FORTUNE, 3));
		check(helper, result.is(Items.DIAMOND_PICKAXE), "anvil gave no pickaxe");
		check(helper, level(helper, result, Enchantments.SILK_TOUCH) == 1, "silk touch missing");
		check(helper, level(helper, result, Enchantments.FORTUNE) == 3, "fortune missing");
		helper.succeed();
	}

	@GameTest
	public void anvilMergesInfinityAndMending(GameTestHelper helper) {
		MergeConfig.setForTesting(false, Set.of());
		ItemStack result = anvil(helper, tool(helper, Items.BOW, Enchantments.INFINITY, 1), book(helper, Enchantments.MENDING, 1));
		check(helper, level(helper, result, Enchantments.INFINITY) == 1 && level(helper, result, Enchantments.MENDING) == 1, "bow should have infinity and mending");
		helper.succeed();
	}

	@GameTest
	public void anvilMergesAllProtections(GameTestHelper helper) {
		MergeConfig.setForTesting(false, Set.of());
		ItemStack chest = tool(helper, Items.DIAMOND_CHESTPLATE, Enchantments.PROTECTION, 4);
		chest = anvil(helper, chest, book(helper, Enchantments.FIRE_PROTECTION, 4));
		chest = anvil(helper, chest, book(helper, Enchantments.BLAST_PROTECTION, 4));
		chest = anvil(helper, chest, book(helper, Enchantments.PROJECTILE_PROTECTION, 4));
		check(helper, level(helper, chest, Enchantments.PROTECTION) == 4, "protection missing");
		check(helper, level(helper, chest, Enchantments.FIRE_PROTECTION) == 4, "fire protection missing");
		check(helper, level(helper, chest, Enchantments.BLAST_PROTECTION) == 4, "blast protection missing");
		check(helper, level(helper, chest, Enchantments.PROJECTILE_PROTECTION) == 4, "projectile protection missing");
		helper.succeed();
	}

	@GameTest
	public void vanillaLevelUpStillWorks(GameTestHelper helper) {
		MergeConfig.setForTesting(false, Set.of());
		ItemStack result = anvil(helper, tool(helper, Items.IRON_SWORD, Enchantments.SHARPNESS, 1), book(helper, Enchantments.SHARPNESS, 1));
		check(helper, level(helper, result, Enchantments.SHARPNESS) == 2, "sharpness I + I should become II");
		helper.succeed();
	}

	@GameTest
	public void blackListBlocksPair(GameTestHelper helper) {
		try {
			MergeConfig.setForTesting(false, Set.of("minecraft:unbreaking=minecraft:mending"));
			check(helper, !Enchantment.areCompatible(ench(helper, Enchantments.MENDING), ench(helper, Enchantments.UNBREAKING)), "blacklisted pair should not merge (either order)");
			ItemStack result = anvil(helper, tool(helper, Items.DIAMOND_PICKAXE, Enchantments.UNBREAKING, 3), book(helper, Enchantments.MENDING, 1));
			check(helper, result.isEmpty(), "anvil should refuse a blacklisted pair");
			pair(helper, Enchantments.SILK_TOUCH, Enchantments.FORTUNE);
		} finally {
			MergeConfig.setForTesting(false, Set.of());
		}
		helper.succeed();
	}

	@GameTest
	public void combineEnchantmentsAllowsAnyItem(GameTestHelper helper) {
		try {
			MergeConfig.setForTesting(true, Set.of("minecraft:unbreaking=minecraft:mending"));
			ItemStack result = anvil(helper, new ItemStack(Items.GRASS_BLOCK), book(helper, Enchantments.SHARPNESS, 5));
			check(helper, level(helper, result, Enchantments.SHARPNESS) == 5, "grass block should take sharpness when combineEnchantments is true");
			check(helper, Enchantment.areCompatible(ench(helper, Enchantments.MENDING), ench(helper, Enchantments.UNBREAKING)), "blackList is ignored when combineEnchantments is true");
		} finally {
			MergeConfig.setForTesting(false, Set.of());
		}
		helper.succeed();
	}
}
