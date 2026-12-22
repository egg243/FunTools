package dev.funstaff.tools.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.renderer.texture.DynamicTexture;

/** Атлас SDF с двумя начертаниями Inter и иконками. Собирается программой tools/AtlasGenerator.java. */
final class Atlas {
	static final int MEDIUM = 0;
	static final int SEMIBOLD = 1;
	private static final String ROOT = "/assets/funstafftools/atlas/";
	private static final int CHARS = 0x2200;

	/** Размеры в пикселях атласа, u/v уже нормированы. */
	record Glyph(float u0, float v0, float u1, float v1, float w, float h, float left, float top, float advance) {
	}

	private final Glyph[][] glyphs = new Glyph[2][CHARS];
	private final Glyph[] icons = new Glyph[Icon.values().length];
	private final DynamicTexture texture;
	final TextureSetup setup;
	float em;
	float iconSize;
	float capHeight;

	Atlas() {
		try (InputStream image = open("atlas.png");
			BufferedReader meta = new BufferedReader(new InputStreamReader(open("atlas.txt"), StandardCharsets.UTF_8))) {
			this.parse(meta);
			this.texture = new DynamicTexture(() -> "FunStaffTools atlas", NativeImage.read(image));
		} catch (IOException e) {
			throw new IllegalStateException("Не удалось прочитать атлас FunStaffTools", e);
		}
		this.setup = TextureSetup.singleTexture(this.texture.getTextureView(), RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
	}

	private static InputStream open(String name) throws IOException {
		InputStream in = Atlas.class.getResourceAsStream(ROOT + name);
		if (in == null) {
			throw new IOException("Нет ресурса " + ROOT + name);
		}
		return in;
	}

	private void parse(BufferedReader meta) throws IOException {
		float width = 1;
		float height = 1;
		for (String line = meta.readLine(); line != null; line = meta.readLine()) {
			String[] p = line.split(" ");
			switch (p[0]) {
				case "m" -> {
					width = Float.parseFloat(p[1]);
					height = Float.parseFloat(p[2]);
					this.em = Float.parseFloat(p[3]);
					this.iconSize = Float.parseFloat(p[5]);
					this.capHeight = Float.parseFloat(p[6]);
				}
				case "g" -> this.glyphs[Integer.parseInt(p[1])][Integer.parseInt(p[2])] = glyph(p, 3, width, height);
				case "i" -> this.icons[Icon.valueOf(p[1].toUpperCase(Locale.ROOT)).ordinal()] = glyph(p, 2, width, height);
				default -> throw new IOException("Неизвестная строка атласа: " + line);
			}
		}
	}

	private static Glyph glyph(String[] p, int at, float width, float height) {
		float x = Float.parseFloat(p[at]);
		float y = Float.parseFloat(p[at + 1]);
		float w = Float.parseFloat(p[at + 2]);
		float h = Float.parseFloat(p[at + 3]);
		return new Glyph(x / width, y / height, (x + w) / width, (y + h) / height, w, h, Float.parseFloat(p[at + 4]), Float.parseFloat(p[at + 5]), Float.parseFloat(p[at + 6]));
	}

	Glyph glyph(int face, char c) {
		Glyph glyph = c < CHARS ? this.glyphs[face][c] : null;
		return glyph != null ? glyph : this.glyphs[face]['?'];
	}

	Glyph icon(Icon icon) {
		return this.icons[icon.ordinal()];
	}
}
