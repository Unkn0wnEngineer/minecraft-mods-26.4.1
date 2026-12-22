package net.dillon8775.survivalfly.client;

import net.dillon8775.survivalfly.SurvivalFly;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/** Survival Fly settings. Opens from Mod Menu or the "Survival Fly Settings" key. */
public class SurvivalFlyScreen extends Screen {
	private final @Nullable Screen parent;

	public SurvivalFlyScreen(@Nullable Screen parent) {
		super(Component.translatable("survivalfly.settings.title"));
		this.parent = parent;
	}

	private static Component scrollLabel() {
		return Component.translatable("survivalfly.settings.scroll",
				Component.translatable("survivalfly.settings.scroll." + SurvivalFlyConfig.speedScroll.name().toLowerCase(java.util.Locale.ROOT)));
	}

	private static Component ctrlAltLabel() {
		return Component.translatable("survivalfly.settings.ctrl_alt",
				Component.translatable(SurvivalFlyConfig.requireCtrlAlt ? "options.on" : "options.off"));
	}

	private static Component speedLabel() {
		return Component.translatable("survivalfly.settings.speed", SurvivalFly.percent(SurvivalFlyConfig.flightSpeed));
	}

	@Override
	protected void init() {
		int x = this.width / 2 - 120;
		int y = this.height / 4;
		this.addRenderableWidget(Button.builder(scrollLabel(), b -> {
			SurvivalFlyConfig.speedScroll = SurvivalFlyConfig.speedScroll.next();
			SurvivalFlyConfig.save();
			b.setMessage(scrollLabel());
		}).pos(x, y).size(240, 20).tooltip(Tooltip.create(Component.translatable("survivalfly.settings.scroll.tooltip"))).build());
		this.addRenderableWidget(Button.builder(ctrlAltLabel(), b -> {
			SurvivalFlyConfig.requireCtrlAlt = !SurvivalFlyConfig.requireCtrlAlt;
			SurvivalFlyConfig.save();
			b.setMessage(ctrlAltLabel());
		}).pos(x, y + 24).size(240, 20).tooltip(Tooltip.create(Component.translatable("survivalfly.settings.ctrl_alt.tooltip"))).build());
		this.addRenderableWidget(Button.builder(speedLabel(), b -> {
			SurvivalFlyClient.setSpeed(this.minecraft, SurvivalFly.DEFAULT_SPEED);
			b.setMessage(speedLabel());
		}).pos(x, y + 48).size(240, 20).tooltip(Tooltip.create(Component.translatable("survivalfly.settings.speed.tooltip"))).build());
		this.addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> this.onClose())
				.pos(this.width / 2 - 100, this.height - 32).size(200, 20).build());
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics) {
		this.extractBackground(graphics);
		super.extractRenderState(graphics);
		String title = this.title.getString();
		graphics.text(this.font, title, (this.width - this.font.width(title)) / 2, 20, -1);
		String hint = Component.translatable("survivalfly.settings.keys_hint").getString();
		graphics.text(this.font, hint, (this.width - this.font.width(hint)) / 2, this.height / 4 + 80, 0xFFA0A0A0);
	}

	@Override
	public void onClose() {
		this.minecraft.gui.setScreen(this.parent);
	}
}
