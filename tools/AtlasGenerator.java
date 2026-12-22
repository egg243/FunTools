import java.awt.BasicStroke;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Area;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import javax.imageio.ImageIO;

/**
 * Собирает атлас SDF: два начертания Inter и иконки мода, под ними цветной логотип из аватарки.
 * Запуск из корня проекта: java tools/AtlasGenerator.java /usr/share/fonts/inter/Inter.ttc
 */
public class AtlasGenerator {
	static final int EM = 44;
	static final int SPREAD = 6;
	static final int SUPER = 8;
	static final int ICON = 48;
	static final int WIDTH = 1024;
	/** Квадрат вокруг букв FG на аватарке: x, y, сторона. */
	static final int[] LOGO_CROP = {80, 56, 352};
	static final int[] LOGO_SIZES = {16, 32, 64, 128};

	static final String CHARS = range(' ', '~') + range('А', 'я') + "ЁёІіЇїЄєҐґ«»—–…•№→←×°·©₽“”„’";

	record Tile(String key, int w, int h, byte[] sdf, float left, float top, float advance) {
	}

	static String range(char from, char to) {
		StringBuilder out = new StringBuilder();
		for (char c = from; c <= to; c++) out.append(c);
		return out.toString();
	}

	public static void main(String[] args) throws Exception {
		System.setProperty("java.awt.headless", "true");
		Font[] fonts = Font.createFonts(new File(args[0]));
		List<Tile> tiles = new ArrayList<>();
		float ascent = 0;
		String[] faces = {"Inter Medium", "Inter SemiBold"};
		for (int f = 0; f < faces.length; f++) {
			String face = faces[f];
			Font font = Arrays.stream(fonts).filter(x -> x.getFontName(Locale.ROOT).equals(face)).findFirst()
				.orElseThrow(() -> new IllegalStateException("Нет начертания " + face)).deriveFont((float) EM);
			FontRenderContext frc = new FontRenderContext(null, true, true);
			ascent = (float) font.createGlyphVector(frc, "H").getVisualBounds().getHeight();
			for (int i = 0; i < CHARS.length(); i++) {
				char c = CHARS.charAt(i);
				if (!font.canDisplay(c)) throw new IllegalStateException("Нет символа " + c);
				GlyphVector gv = font.createGlyphVector(frc, String.valueOf(c));
				tiles.add(tile("g " + f + " " + (int) c, gv.getOutline(), gv.getGlyphMetrics(0).getAdvanceX()));
			}
		}
		for (Map.Entry<String, Shape> e : icons().entrySet()) {
			Shape scaled = AffineTransform.getScaleInstance(ICON / 24.0, ICON / 24.0).createTransformedShape(e.getValue());
			tiles.add(tile("i " + e.getKey(), scaled, ICON));
		}

		List<Tile> order = new ArrayList<>(tiles);
		order.sort((a, b) -> b.h - a.h);
		Map<Tile, int[]> places = new LinkedHashMap<>();
		int x = 0, y = 0, row = 0;
		for (Tile t : order) {
			if (t.w == 0) continue;
			if (x + t.w + 1 > WIDTH) {
				x = 0;
				y += row + 1;
				row = 0;
			}
			places.put(t, new int[]{x, y});
			x += t.w + 1;
			row = Math.max(row, t.h);
		}
		int logoTop = y + row + 1;
		int height = (logoTop + LOGO_SIZES[LOGO_SIZES.length - 1] + 3) / 4 * 4;
		BufferedImage image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
		StringBuilder meta = new StringBuilder();
		meta.append("m ").append(WIDTH).append(' ').append(height).append(' ').append(EM).append(' ').append(SPREAD).append(' ')
			.append(ICON).append(' ').append(ascent).append('\n');
		for (Tile t : tiles) {
			int[] p = places.getOrDefault(t, new int[]{0, 0});
			for (int j = 0; j < t.h; j++) {
				for (int i = 0; i < t.w; i++) {
					image.setRGB(p[0] + i, p[1] + j, (t.sdf[j * t.w + i] & 255) * 0x010101);
				}
			}
			meta.append(t.key).append(' ').append(p[0]).append(' ').append(p[1]).append(' ').append(t.w).append(' ').append(t.h).append(' ')
				.append(t.left).append(' ').append(t.top).append(' ').append(t.advance).append('\n');
		}
		Path dir = Path.of("src/main/resources/assets/funstafftools/atlas");
		BufferedImage avatar = ImageIO.read(dir.resolveSibling("icon.png").toFile());
		int logoX = 0;
		for (int size : LOGO_SIZES) {
			drawLogo(avatar, image, logoX, logoTop, size);
			meta.append("l ").append(size).append(' ').append(logoX).append(' ').append(logoTop).append('\n');
			logoX += size + 1;
		}
		Files.createDirectories(dir);
		ImageIO.write(image, "png", dir.resolve("atlas.png").toFile());
		Files.writeString(dir.resolve("atlas.txt"), meta);
		System.out.println(tiles.size() + " элементов, " + WIDTH + "x" + height);
	}

	/** Уменьшает вырезанный квадрат усреднением по площади. */
	static void drawLogo(BufferedImage from, BufferedImage to, int left, int top, int size) {
		double step = (double) LOGO_CROP[2] / size;
		for (int j = 0; j < size; j++) {
			for (int i = 0; i < size; i++) {
				double x0 = LOGO_CROP[0] + i * step, y0 = LOGO_CROP[1] + j * step;
				double[] sum = new double[3];
				for (int y = (int) y0; y < y0 + step; y++) {
					for (int x = (int) x0; x < x0 + step; x++) {
						double part = (Math.min(x + 1, x0 + step) - Math.max(x, x0)) * (Math.min(y + 1, y0 + step) - Math.max(y, y0));
						int rgb = from.getRGB(x, y);
						for (int c = 0; c < 3; c++) sum[c] += part * (rgb >> 16 - c * 8 & 255);
					}
				}
				int rgb = 0;
				for (int c = 0; c < 3; c++) rgb = rgb << 8 | (int) Math.round(sum[c] / (step * step));
				to.setRGB(left + i, top + j, rgb);
			}
		}
	}

	static Tile tile(String key, Shape shape, float advance) {
		Rectangle2D b = shape.getBounds2D();
		if (b.isEmpty()) return new Tile(key, 0, 0, new byte[0], 0, 0, advance);
		int left = (int) Math.floor(b.getMinX()) - SPREAD, top = (int) Math.floor(b.getMinY()) - SPREAD;
		int w = (int) Math.ceil(b.getMaxX()) + SPREAD - left, h = (int) Math.ceil(b.getMaxY()) + SPREAD - top;
		int bw = w * SUPER, bh = h * SUPER;
		BufferedImage big = new BufferedImage(bw, bh, BufferedImage.TYPE_BYTE_GRAY);
		Graphics2D g = big.createGraphics();
		g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
		g.scale(SUPER, SUPER);
		g.translate(-left, -top);
		g.fill(shape);
		g.dispose();
		boolean[] in = new boolean[bw * bh];
		for (int j = 0; j < bh; j++) for (int i = 0; i < bw; i++) in[j * bw + i] = big.getRaster().getSample(i, j, 0) > 127;
		double[] outside = distance(in, bw, bh, true), inside = distance(in, bw, bh, false);
		byte[] sdf = new byte[w * h];
		for (int j = 0; j < h; j++) {
			for (int i = 0; i < w; i++) {
				double sum = 0;
				for (int dy = -1; dy <= 0; dy++) {
					for (int dx = -1; dx <= 0; dx++) {
						int at = (j * SUPER + SUPER / 2 + dy) * bw + i * SUPER + SUPER / 2 + dx;
						sum += in[at] ? Math.sqrt(inside[at]) - 0.5 : 0.5 - Math.sqrt(outside[at]);
					}
				}
				double d = sum / 4 / SUPER;
				sdf[j * w + i] = (byte) Math.round(Math.clamp(0.5 + d / (2.0 * SPREAD), 0.0, 1.0) * 255);
			}
		}
		return new Tile(key, w, h, sdf, left, top, advance);
	}

	/** Квадрат расстояния до ближайшей точки, где in == target. */
	static double[] distance(boolean[] in, int w, int h, boolean target) {
		double[] f = new double[w * h];
		for (int i = 0; i < f.length; i++) f[i] = in[i] == target ? 0 : 1e12;
		double[] line = new double[Math.max(w, h)];
		for (int x = 0; x < w; x++) {
			for (int y = 0; y < h; y++) line[y] = f[y * w + x];
			double[] d = transform(line, h);
			for (int y = 0; y < h; y++) f[y * w + x] = d[y];
		}
		for (int y = 0; y < h; y++) {
			System.arraycopy(f, y * w, line, 0, w);
			System.arraycopy(transform(line, w), 0, f, y * w, w);
		}
		return f;
	}

	static double[] transform(double[] f, int n) {
		double[] d = new double[n], z = new double[n + 1];
		int[] v = new int[n];
		int k = 0;
		z[0] = -1e20;
		z[1] = 1e20;
		for (int q = 1; q < n; q++) {
			double s = cross(f, q, v[k]);
			while (s <= z[k]) s = cross(f, q, v[--k]);
			v[++k] = q;
			z[k] = s;
			z[k + 1] = 1e20;
		}
		k = 0;
		for (int q = 0; q < n; q++) {
			while (z[k + 1] < q) k++;
			d[q] = (double) (q - v[k]) * (q - v[k]) + f[v[k]];
		}
		return d;
	}

	static double cross(double[] f, int q, int p) {
		return (f[q] + (double) q * q - f[p] - (double) p * p) / (2.0 * q - 2.0 * p);
	}

	// ---- Иконки на сетке 24x24 ----

	static final BasicStroke PEN = new BasicStroke(2, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);

	/** Команды: M x y, L x y, Q cx cy x y, C x1 y1 x2 y2 x y, Z. */
	static Path2D path(String d) {
		Path2D p = new Path2D.Double();
		String[] t = d.trim().split("[\\s,]+");
		int i = 0;
		while (i < t.length) {
			switch (t[i++]) {
				case "M" -> p.moveTo(n(t[i++]), n(t[i++]));
				case "L" -> p.lineTo(n(t[i++]), n(t[i++]));
				case "Q" -> p.quadTo(n(t[i++]), n(t[i++]), n(t[i++]), n(t[i++]));
				case "C" -> p.curveTo(n(t[i++]), n(t[i++]), n(t[i++]), n(t[i++]), n(t[i++]), n(t[i++]));
				case "Z" -> p.closePath();
				default -> throw new IllegalArgumentException(d);
			}
		}
		return p;
	}

	static double n(String s) {
		return Double.parseDouble(s);
	}

	static Area line(String d) {
		return new Area(PEN.createStrokedShape(path(d)));
	}

	static Area ring(double cx, double cy, double r) {
		return new Area(PEN.createStrokedShape(circle(cx, cy, r)));
	}

	static Shape circle(double cx, double cy, double r) {
		return new Ellipse2D.Double(cx - r, cy - r, r * 2, r * 2);
	}

	static Area box(double x, double y, double w, double h, double r) {
		return new Area(PEN.createStrokedShape(new RoundRectangle2D.Double(x, y, w, h, r * 2, r * 2)));
	}

	static Area arc(double cx, double cy, double r, double start, double extent) {
		return new Area(PEN.createStrokedShape(new Arc2D.Double(cx - r, cy - r, r * 2, r * 2, start, extent, Arc2D.OPEN)));
	}

	static Area join(Shape... shapes) {
		Area a = new Area();
		for (Shape s : shapes) a.add(new Area(s));
		return a;
	}

	static Area cut(Shape from, Shape... holes) {
		Area a = new Area(from);
		for (Shape s : holes) a.subtract(new Area(s));
		return a;
	}

	static Map<String, Shape> icons() {
		Map<String, Shape> m = new LinkedHashMap<>();
		String shield = "M 12 2.5 L 20 5.5 L 20 11.5 C 20 16.5 16.8 20 12 21.8 C 7.2 20 4 16.5 4 11.5 L 4 5.5 Z";
		m.put("shield", join(line(shield), line("M 8.5 12 L 11 14.5 L 15.5 9.5")));
		m.put("gavel", join(path("M 15.2 7.6 L 10.9 3.3 L 3.8 10.4 L 8.1 14.7 Z"), line("M 15.2 7.6 L 10.9 3.3 L 3.8 10.4 L 8.1 14.7 Z"), line("M 11.6 11.1 L 20 19.5"), line("M 3 21 L 12 21")));
		m.put("chat", join(line("M 5 4 L 19 4 Q 21 4 21 6 L 21 15 Q 21 17 19 17 L 11 17 L 6 21 L 6 17 L 5 17 Q 3 17 3 15 L 3 6 Q 3 4 5 4 Z"), line("M 8 9 L 16 9"), line("M 8 12.5 L 13 12.5")));
		m.put("server", join(box(3, 3.5, 18, 7, 2), box(3, 13.5, 18, 7, 2), circle(7, 7, 1.3), circle(7, 17, 1.3), line("M 12 7 L 17 7"), line("M 12 17 L 17 17")));
		m.put("layout", join(box(3, 3, 18, 18, 2.5), line("M 3 9 L 21 9"), line("M 10 9 L 10 21")));
		m.put("palette", join(line("M 12 3 C 6.5 3 3 7 3 12 C 3 17 7 21 12 21 C 14 21 14.5 19.5 13.8 18.2 C 13 16.6 14 15 16 15 L 18 15 C 20 15 21 13.8 21 11.8 C 21 6.6 17 3 12 3 Z"), circle(7.6, 12, 1.4), circle(10, 7.8, 1.4), circle(15, 7.8, 1.4)));
		m.put("search", join(ring(10.5, 10.5, 6.5), line("M 15.5 15.5 L 20.5 20.5")));
		m.put("star", path("M 12 2.2 L 15 8.6 L 22 9.5 L 16.9 14.3 L 18.2 21.3 L 12 17.9 L 5.8 21.3 L 7.1 14.3 L 2 9.5 L 9 8.6 Z"));
		String eye = "M 2 12 C 5 7 8.3 5 12 5 C 15.7 5 19 7 22 12 C 19 17 15.7 19 12 19 C 8.3 19 5 17 2 12 Z";
		m.put("eye", join(line(eye), ring(12, 12, 3)));
		Shape slash = new BasicStroke(6, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND).createStrokedShape(path("M 4 3.5 L 20 20.5"));
		m.put("eye_off", join(cut(join(line(eye), ring(12, 12, 3)), slash), line("M 4 3.5 L 20 20.5")));
		m.put("bell", join(line("M 6 10 C 6 6 8.5 3.5 12 3.5 C 15.5 3.5 18 6 18 10 C 18 14 19 15.5 20.5 17 L 3.5 17 C 5 15.5 6 14 6 10 Z"), line("M 10 20.5 Q 12 21.8 14 20.5")));
		m.put("clock", join(ring(12, 12, 9), line("M 12 7 L 12 12 L 15.5 14")));
		m.put("signal", join(line("M 4 20 L 4 16"), line("M 9.3 20 L 9.3 12"), line("M 14.6 20 L 14.6 8"), line("M 20 20 L 20 4")));
		m.put("gauge", join(arc(12, 14, 9, -20, 220), line("M 12 14 L 16 9"), circle(12, 14, 1.8)));
		m.put("target", join(ring(12, 12, 7), circle(12, 12, 1.8), line("M 12 2 L 12 6.5"), line("M 12 17.5 L 12 22"), line("M 2 12 L 6.5 12"), line("M 17.5 12 L 22 12")));
		m.put("swords", join(line("M 4 4 L 16 16"), line("M 20 4 L 8 16"), line("M 13.5 18.5 L 18.5 13.5"), line("M 10.5 18.5 L 5.5 13.5"), line("M 16.5 16.5 L 20 20"), line("M 7.5 16.5 L 4 20")));
		m.put("magnet", join(line("M 5 3.5 L 5 12 C 5 16.5 8 19.5 12 19.5 C 16 19.5 19 16.5 19 12 L 19 3.5 L 15 3.5 L 15 12 C 15 14.3 14 15.5 12 15.5 C 10 15.5 9 14.3 9 12 L 9 3.5 Z"), line("M 5 8 L 9 8"), line("M 15 8 L 19 8")));
		m.put("bolt", path("M 13.5 1.8 L 4 13.6 L 10.8 13.6 L 9.6 22.2 L 20 9.8 L 12.8 9.8 Z"));
		Area mic = join(box(9, 2.5, 6, 11.5, 3), arc(12, 11, 7, 180, 180), line("M 12 18 L 12 21.5"));
		m.put("mute", join(cut(mic, slash), line("M 4 3.5 L 20 20.5")));
		m.put("ban", join(ring(12, 12, 9), line("M 5.7 5.7 L 18.3 18.3")));
		m.put("file", join(line("M 6 2.5 L 14 2.5 L 19 7.5 L 19 21.5 L 6 21.5 Q 5 21.5 5 20.5 L 5 3.5 Q 5 2.5 6 2.5 Z"), line("M 9 12 L 15 12"), line("M 9 16 L 15 16")));
		m.put("keyboard", join(box(2, 5, 20, 14, 2.5), circle(6.5, 9.7, 1.1), circle(10.2, 9.7, 1.1), circle(13.8, 9.7, 1.1), circle(17.5, 9.7, 1.1), line("M 8 14.7 L 16 14.7")));
		m.put("back", line("M 14.5 5 L 7.5 12 L 14.5 19"));
		m.put("close", join(line("M 6 6 L 18 18"), line("M 18 6 L 6 18")));
		m.put("check", line("M 4.5 12.5 L 10 18 L 19.5 7"));
		m.put("plus", join(line("M 12 5 L 12 19"), line("M 5 12 L 19 12")));
		m.put("trash", join(line("M 4 6.5 L 20 6.5"), line("M 9 6.5 L 9 3.5 L 15 3.5 L 15 6.5"), line("M 6 6.5 L 7 20.5 L 17 20.5 L 18 6.5")));
		m.put("teleport", join(line("M 12 2.5 C 7.8 2.5 5 5.6 5 9.4 C 5 14 9 17 12 21.5 C 15 17 19 14 19 9.4 C 19 5.6 16.2 2.5 12 2.5 Z"), ring(12, 9.5, 2.5)));
		m.put("user", join(ring(12, 8, 4.2), line("M 4 20.5 C 4 16.5 7.5 14.8 12 14.8 C 16.5 14.8 20 16.5 20 20.5")));
		m.put("sliders", join(line("M 4 7 L 12 7"), line("M 18 7 L 20 7"), ring(15, 7, 2.5), line("M 4 17 L 6 17"), line("M 12 17 L 20 17"), ring(9, 17, 2.5)));
		m.put("move", join(line("M 12 2.5 L 12 21.5"), line("M 2.5 12 L 21.5 12"), line("M 9 5.5 L 12 2.5 L 15 5.5"), line("M 9 18.5 L 12 21.5 L 15 18.5"), line("M 5.5 9 L 2.5 12 L 5.5 15"), line("M 18.5 9 L 21.5 12 L 18.5 15")));
		return m;
	}
}
