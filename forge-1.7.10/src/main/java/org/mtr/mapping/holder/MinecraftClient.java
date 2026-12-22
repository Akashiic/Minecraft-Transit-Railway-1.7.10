package org.mtr.mapping.holder;

import net.minecraft.client.Minecraft;
import org.mtr.mapping.render.FrameTimer;
import org.mtr.mapping.tool.DummyClass;
import org.mtr.mapping.tool.HolderBase;

import javax.annotation.Nullable;
import java.io.File;

public final class MinecraftClient extends HolderBase<Minecraft> {

	public MinecraftClient(Minecraft data) {
		super(data);
	}

	public static MinecraftClient getInstance() {
		return new MinecraftClient(Minecraft.getMinecraft());
	}

	/**
	 * Runs immediately if called from the client thread.
	 */
	public void execute(Runnable runnable) {
		data.func_152344_a(() -> {
			try {
				runnable.run();
			} catch (Exception e) {
				DummyClass.logException(e);
			}
		});
	}

	@Nullable
	public HitResult getCrosshairTargetMapped() {
		return data.objectMouseOver == null ? null : new HitResult(data.objectMouseOver);
	}

	@Nullable
	public Screen getCurrentScreenMapped() {
		return data.currentScreen == null ? null : new Screen(data.currentScreen);
	}

	public GameRenderer getGameRendererMapped() {
		return new GameRenderer(data.entityRenderer);
	}

	/**
	 * @return the time since the last frame in ticks
	 */
	public float getLastFrameDuration() {
		return FrameTimer.getLastFrameDuration();
	}

	@Nullable
	public ClientPlayNetworkHandler getNetworkHandler() {
		return data.getNetHandler() == null ? null : new ClientPlayNetworkHandler(data.getNetHandler());
	}

	public GameOptions getOptionsMapped() {
		return new GameOptions(data.gameSettings);
	}

	@Nullable
	public ClientPlayerEntity getPlayerMapped() {
		return data.thePlayer == null ? null : new ClientPlayerEntity(data.thePlayer);
	}

	public File getRunDirectoryMapped() {
		return data.mcDataDir;
	}

	public SoundManager getSoundManager() {
		return new SoundManager(data.getSoundHandler());
	}

	public TextureManager getTextureManager() {
		return new TextureManager(data.getTextureManager());
	}

	public Window getWindow() {
		return new Window(data);
	}

	@Nullable
	public ClientWorld getWorldMapped() {
		return data.theWorld == null ? null : new ClientWorld(data.theWorld);
	}

	public boolean isPaused() {
		return data.isGamePaused();
	}

	public boolean isRunning() {
		return data.running;
	}

	public void openScreen(@Nullable Screen screen) {
		data.displayGuiScreen(screen == null ? null : screen.data);
	}
}
