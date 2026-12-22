package dev.funstaff.tools.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.resources.ResourceLocation;

/** Текстура, которой рисуется пачка. */
public final class UiTexture {
	final int id;

	private UiTexture(AbstractTexture texture) {
		this.id = texture.getId();
	}

	static UiTexture atlas(NativeImage image) {
		DynamicTexture texture = new DynamicTexture(image);
		texture.setFilter(true, false);
		texture.setClamp(true);
		return new UiTexture(texture);
	}

	public static UiTexture skin(PlayerSkin skin) {
		return skin(skin.texture());
	}

	public static UiTexture defaultSkin() {
		return skin(DefaultPlayerSkin.getDefaultTexture());
	}

	private static UiTexture skin(ResourceLocation id) {
		return new UiTexture(Minecraft.getInstance().getTextureManager().getTexture(id));
	}
}
