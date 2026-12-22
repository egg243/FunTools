package dev.funstaff.tools.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.PlayerSkin;

/** Текстура, которой рисуется пачка. */
public final class UiTexture {
	final TextureSetup setup;

	private UiTexture(AbstractTexture texture, FilterMode filter) {
		this.setup = TextureSetup.singleTexture(texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(filter));
	}

	static UiTexture atlas(NativeImage image) {
		return new UiTexture(new DynamicTexture(() -> "FunStaffTools atlas", image), FilterMode.LINEAR);
	}

	public static UiTexture skin(PlayerSkin skin) {
		return skin(skin.body().texturePath());
	}

	public static UiTexture defaultSkin() {
		return skin(DefaultPlayerSkin.getDefaultTexture());
	}

	private static UiTexture skin(Identifier id) {
		return new UiTexture(Minecraft.getInstance().getTextureManager().getTexture(id), FilterMode.NEAREST);
	}
}
