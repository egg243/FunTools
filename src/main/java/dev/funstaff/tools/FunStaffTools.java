package dev.funstaff.tools;

import dev.funstaff.tools.chat.ChatHooks;
import dev.funstaff.tools.chat.CommandQueue;
import dev.funstaff.tools.chat.PlayerNames;
import dev.funstaff.tools.chat.VanishTracker;
import dev.funstaff.tools.config.ConfigStore;
import dev.funstaff.tools.detect.DetectorService;
import dev.funstaff.tools.hud.HudManager;
import dev.funstaff.tools.hud.Notifications;
import dev.funstaff.tools.punish.ReportWriter;
import dev.funstaff.tools.render.UiPipeline;
import java.nio.file.Path;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FunStaffTools implements ClientModInitializer {
	public static final String ID = "funstafftools";
	public static final Logger LOGGER = LoggerFactory.getLogger("FunStaffTools");

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

	/** Папка мода: настройки и отчёты. */
	public static Path directory() {
		return FabricLoader.getInstance().getConfigDir().resolve(ID);
	}

	@Override
	public void onInitializeClient() {
		UiPipeline.init();
		ConfigStore.load();
		HudManager.register();
		ChatHooks.register();
		ClientTickEvents.END_CLIENT_TICK.register(minecraft -> {
			ConfigStore.tick();
			CommandQueue.tick(minecraft);
			PlayerNames.tick(minecraft);
			DetectorService.INSTANCE.tick(minecraft);
		});
		ClientPlayConnectionEvents.JOIN.register((listener, sender, minecraft) -> {
			this.reset();
			VanishTracker.onJoin(minecraft.isLocalServer());
		});
		ClientPlayConnectionEvents.DISCONNECT.register((listener, minecraft) -> minecraft.execute(this::reset));
		ClientLifecycleEvents.CLIENT_STOPPING.register(minecraft -> {
			ConfigStore.flush();
			ReportWriter.shutdown();
		});
	}

	private void reset() {
		CommandQueue.clear();
		PlayerNames.clear();
		VanishTracker.reset();
		Notifications.clear();
		DetectorService.INSTANCE.clear();
	}
}
