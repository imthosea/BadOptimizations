package me.thosea.badoptimizations.screen;

import me.thosea.badoptimizations.utils.BadVersionHacks;
import me.thosea.badoptimizations.vcommon.config.Config;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Paths;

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

		URI path = Config.FILE.normalize().toUri();
		if(Files.exists(Paths.get("/.flatpak-info")) && Files.exists(Paths.get("/usr/bin/xdg-open"))) {
			// due to what I think is a bug in SDL,
			// opening files (but not folders?) doesn't work in flatpak
			// hack for now
			try {
				Runtime.getRuntime().exec(new String[] {"/usr/bin/xdg-open", path.toString()});
				minecraft.setScreenAndShow(parent);
				return;
			} catch(IOException _) {}
		}
		BadVersionHacks.openUri(path);
		minecraft.setScreenAndShow(parent);
	}
}