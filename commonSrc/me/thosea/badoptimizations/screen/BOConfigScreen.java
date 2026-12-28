package me.thosea.badoptimizations.screen;

import me.thosea.badoptimizations.vcommon.config.Config;
import net.minecraft.Util;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.nio.file.Files;

// Opens the config file and exits, generates one if not there
@SuppressWarnings("unused")
public final class BOConfigScreen extends Screen {
	private final Screen parent;

	public BOConfigScreen(Screen parent) {
		super(Component.empty());
		this.parent = parent;
	}

	@Override
	protected void init() {
		if(!Files.exists(Config.FILE)) {
			Config.writeConfig(Config.generateConfig(/*values*/ null));
		}
		Util.getPlatform().openUri(Config.FILE.normalize().toUri());
		assert minecraft != null;
		minecraft.setScreen(parent);
	}
}