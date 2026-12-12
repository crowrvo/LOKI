package br.com.crowrvo.loki.hall.ui;

import br.com.crowrvo.loki.hall.domain.HallEntry;
import br.com.crowrvo.loki.hall.domain.HallFire;
import br.com.crowrvo.loki.hall.domain.HallScene;
import br.com.crowrvo.loki.hall.domain.MirrorGlass;
import br.com.crowrvo.loki.shared.ui.Theme;
import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import br.com.crowrvo.loki.shared.render.Textures;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class HallArt {
	private static final String HALL = "hall_bg", RIFT = "hall_rift_bg";
	private static final long FRAME_MS = 80;
	private static final Map<String, HallArt> INSTANCES = new HashMap<>();

	final HallScene scene;
	private final Identifier texture;
	private final String name;
	private final int[] px;
	private Identifier glass;
	private final List<Flame> flames = new ArrayList<>();
	private final List<int[]> stars;
	private final Map<String, int[]> petSizes = new HashMap<>();
	private long frameAt;

	private record Flame(HallScene.Fire fire, HallFire sim, Textures.Canvas texture, Identifier id) {}

	public static void backdrop(GuiGraphicsExtractor g, int w, int h, double t) {
		HallArt art = get();
		art.drawScene(g, art.scene.fit(0, 0, w, h), t, "", ItemStack.EMPTY, false);
	}

	static HallArt get() {
		return get(false);
	}

	static HallArt get(boolean rift) {
		return INSTANCES.computeIfAbsent(rift ? RIFT : HALL, HallArt::load);
	}

	private static HallArt load(String name) {
		var resources = Minecraft.getInstance().getResourceManager();
		String base = "textures/gui/hall/" + name;
		try (var in = resources.open(HallScreen.id(base + ".png")); NativeImage img = NativeImage.read(in);
				var map = resources.open(HallScreen.id(base + ".json"))) {
			HallScene scene = HallScene.parse(new String(map.readAllBytes(), StandardCharsets.UTF_8));
			int w = img.getWidth(), h = img.getHeight();
			int[] px = new int[w * h];
			for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) px[y * w + x] = img.getPixel(x, y);
			return new HallArt(name, scene, px);
		} catch (IOException e) {
			throw new IllegalStateException("could not read the hall scene", e);
		}
	}

	private HallArt(String name, HallScene scene, int[] px) {
		this.scene = scene;
		texture = HallScreen.id("hall/" + name);
		this.name = name;
		this.px = px;
		int i = 0;
		for (HallScene.Fire f : scene.fires()) {
			HallFire sim = new HallFire(f.rect().w(), f.rect().h(), scene.mask(px, f), scene.palette(px, f, 12), 31L * ++i);
			for (int k = 0; k < 30; k++) sim.step();
			Identifier id = HallScreen.id("hall/" + name + "_fire_" + i);
			Textures.Canvas tex = Textures.canvas(id, f.rect().w(), f.rect().h());
			flames.add(new Flame(f, sim, tex, id));
		}
		stars = scene.stars(px);
		scene.quench(px);
		if (scene.paintedPet()) scene.clearPet(px);
		NativeImage img = new NativeImage(scene.width(), scene.height(), false);
		for (int y = 0; y < scene.height(); y++) for (int x = 0; x < scene.width(); x++) img.setPixel(x, y, px[y * scene.width() + x]);
		Textures.put(texture, img);
		upload();
	}

	private void upload() {
		for (Flame f : flames) {
			NativeImage img = f.texture.pixels;
			for (int y = 0; y < f.sim.h; y++) for (int x = 0; x < f.sim.w; x++) img.setPixel(x, y, f.sim.color(x, y));
			f.texture.upload();
		}
	}

	private void tick() {
		long now = System.currentTimeMillis();
		if (now - frameAt < FRAME_MS) return;
		frameAt = now;
		for (Flame f : flames) f.sim.step();
		upload();
	}

	void drawScene(GuiGraphicsExtractor g, HallScene.Fit fit, double t, String pet, ItemStack petStack, boolean frozen) {
		if (Theme.menuMotion()) tick();
		int w = (int) Math.round(scene.width() * fit.scale()), h = (int) Math.round(scene.height() * fit.scale());
		g.blit(RenderPipelines.GUI_TEXTURED, texture, fit.x(), fit.y(), 0, 0, w, h, scene.width(), scene.height(), scene.width(), scene.height());
		stars(g, fit, t);
		for (Flame f : flames) {
			HallScene.Rect r = f.fire.rect();
			int fw = (int) Math.round(r.w() * fit.scale()), fh = (int) Math.round(r.h() * fit.scale());
			glow(g, fit, f, t);
			g.blit(RenderPipelines.GUI_TEXTURED, f.id, fit.sx(r.x()), fit.sy(r.y()), 0, 0, fw, fh, r.w(), r.h(), r.w(), r.h());
			embers(g, fit, f, t);
		}
		pet(g, fit, t, pet, petStack);
		if (frozen) g.fill(fit.x(), fit.y(), fit.x() + w, fit.y() + h, 0x7018243A);
	}

	private void glow(GuiGraphicsExtractor g, HallScene.Fit fit, Flame f, double t) {
		HallScene.Rect r = f.fire.rect();
		double flicker = 0.6 + 0.25 * Math.sin(t * 7.3 + r.x()) + 0.15 * Math.sin(t * 13.1 + r.y());
		int rgb = f.fire.kind() == HallScene.FireKind.PURPLE ? 0xB060FF : 0xFF9A30;
		for (int ring = 3; ring >= 1; ring--) {
			int pad = ring * 5;
			int alpha = (int) (flicker * 10 / ring);
			g.fill(fit.sx(r.x() - pad), fit.sy(r.y() - pad / 2.0), fit.sx(r.x() + r.w() + pad), fit.sy(r.y() + r.h() + 2), alpha << 24 | rgb);
		}
	}

	private void embers(GuiGraphicsExtractor g, HallScene.Fit fit, Flame f, double t) {
		HallScene.Rect r = f.fire.rect();
		int size = Math.max(1, (int) fit.scale());
		int color = f.fire.kind() == HallScene.FireKind.PURPLE ? 0xE0C890FF : 0xE0FFC060;
		for (int i = 0; i < 5; i++) {
			double life = (t * (0.35 + i * 0.07) + i * 0.29 + r.x() * 0.013) % 1.0;
			double x = r.x() + r.w() * (0.2 + 0.6 * ((i * 0.37 + Math.floor(t * (0.35 + i * 0.07) + i * 0.29)) * 0.618 % 1.0)) + Math.sin(t * 3 + i) * 2;
			double y = r.y() + r.h() * 0.4 - life * r.h() * 0.9;
			int a = (int) ((1 - life) * 224);
			if (a <= 0) continue;
			int sx = fit.sx(x), sy = fit.sy(y);
			g.fill(sx, sy, sx + size, sy + size, a << 24 | color & 0xFFFFFF);
		}
	}

	private void stars(GuiGraphicsExtractor g, HallScene.Fit fit, double t) {
		int size = Math.max(1, (int) fit.scale());
		for (int i = 0; i < stars.size(); i++) {
			double tw = Math.sin(t * (1.3 + i % 5 * 0.4) + i * 2.1);
			if (tw < 0.4) continue;
			int[] s = stars.get(i);
			int a = (int) ((tw - 0.4) / 0.6 * 200);
			g.fill(fit.sx(s[0]), fit.sy(s[1]), fit.sx(s[0]) + size, fit.sy(s[1]) + size, a << 24 | 0xFFFFFF);
		}
	}

	private void pet(GuiGraphicsExtractor g, HallScene.Fit fit, double t, String pet, ItemStack stack) {
		HallScene.Rect r = scene.pet();
		String sprite = pet.isEmpty() ? null : "hall/pet_" + pet;
		if (sprite != null && pet.equals("wolf") && t % 9 > 7.8) sprite = "hall/pet_wolf_up";
		int[] size = sprite == null ? null : size(sprite);
		if (size == null && stack.isEmpty()) return;
		double cx = r.x() + r.w() / 2.0, cy = r.y() + r.h() - 10.5;
		if (scene.paintedPet()) bed(g, fit, cx, cy - 0.5, r.w() / 2.0 + 5, 12.5);
		int breathe = (int) Math.round(Math.max(0, Math.sin(t * 2.2)) * 0.6 * fit.scale());
		if (size != null) {
			int w = (int) (size[0] * fit.scale()), h = (int) (size[1] * fit.scale());
			g.blitSprite(RenderPipelines.GUI_TEXTURED, HallScreen.id(sprite), fit.sx(cx) - w / 2, fit.sy(cy + 5) - h - breathe, w, h);
			return;
		}
		float k = (float) (15 * fit.scale() / 16);
		g.pose().pushMatrix();
		g.pose().translate(fit.sx(cx) - 8 * k, fit.sy(cy + 2) - 16 * k - breathe);
		g.pose().scale(k, k);
		g.item(stack, 0, 0);
		g.pose().popMatrix();
	}

	private static void bed(GuiGraphicsExtractor g, HallScene.Fit fit, double cx, double cy, double rx, double ry) {
		for (int y = (int) (cy - ry); y <= cy + ry; y++) {
			for (int x = (int) (cx - rx); x <= cx + rx; x++) {
				double dx = (x + 0.5 - cx) / rx, dy = (y + 0.5 - cy) / ry, d = dx * dx + dy * dy;
				if (d >= 1) continue;
				int color;
				if (d > 0.86) color = 0xFF24120A;
				else if (d > 0.52) {
					boolean weave = Math.floorMod(x + (y % 2 == 0 ? 0 : 2), 4) < 2;
					color = dy < 0 ? weave ? 0xFFB07A3A : 0xFF8C5A2A : weave ? 0xFF7A4A22 : 0xFF5E3618;
					if (d > 0.78 && dy > 0) color = 0xFF4A2A12;
				} else {
					double light = -dx * 0.3 - dy * 0.7;
					color = light > 0.35 ? 0xFFA8323C : light > -0.1 ? 0xFF8A2430 : light > -0.45 ? 0xFF6E1A24 : 0xFF521218;
				}
				pixel(g, fit, x, y, color);
			}
		}
	}

	private int[] size(String sprite) {
		int[] size = petSizes.computeIfAbsent(sprite, s -> {
			var id = HallScreen.id("textures/gui/sprites/" + s + ".png");
			try (var in = Minecraft.getInstance().getResourceManager().open(id); NativeImage img = NativeImage.read(in)) {
				return new int[] {img.getWidth(), img.getHeight()};
			} catch (IOException e) {
				return new int[0];
			}
		});
		return size.length == 2 ? size : null;
	}

	private static MirrorGlass mirrorGlass;

	private static MirrorGlass mirrorGlass() {
		if (mirrorGlass != null) return mirrorGlass;
		var id = HallScreen.id("textures/gui/sprites/hall/mirror.png");
		try (var in = Minecraft.getInstance().getResourceManager().open(id); NativeImage img = NativeImage.read(in)) {
			mirrorGlass = MirrorGlass.of(img.getWidth(), img.getHeight(), (x, y) -> img.getPixel(x, y) >>> 24 != 0);
		} catch (IOException e) {
			mirrorGlass = MirrorGlass.NONE;
		}
		return mirrorGlass;
	}

	private Identifier glass() {
		if (glass != null) return glass;
		MirrorGlass m = mirrorGlass();
		glass = HallScreen.id("hall/" + name + "_glass");
		int ch = 108, cw = Math.max(1, ch * m.w() / Math.max(1, m.h())), x0 = scene.width() / 2 - cw / 2, y0 = 18;
		NativeImage img = new NativeImage(Math.max(1, m.w()), Math.max(1, m.h()), true);
		for (int y = 0; y < m.h(); y++) {
			for (int x = 0; x < m.w(); x++) {
				int sx = x0 + (m.w() - 1 - x) * cw / m.w(), sy = y0 + y * ch / m.h();
				img.setPixel(x, y, m.glass(x, y) ? px[sy * scene.width() + sx] : 0);
			}
		}
		Textures.put(glass, img);
		return glass;
	}

	void looking(GuiGraphicsExtractor g, HallScene.Fit fit, HallScene.Rect r, HallArt beyond, double t) {
		MirrorGlass m = mirrorGlass();
		int gx = r.x() + m.x(), gy = r.y() + m.y();
		if (m.w() > 0) {
			int w = (int) Math.round(m.w() * fit.scale()), h = (int) Math.round(m.h() * fit.scale());
			g.blit(RenderPipelines.GUI_TEXTURED, beyond.glass(), fit.sx(gx), fit.sy(gy), 0, 0, w, h, m.w(), m.h(), m.w(), m.h());
		}
		int tint = beyond.scene.mirror() ? 0xFFE8C8 : 0xE0A8FF;
		for (int y = 0; y < m.h(); y++) {
			for (int x = 0; x < m.w(); x++) {
				if (!m.glass(x, y)) continue;
				double band = ((x + y * 0.6 - (Theme.menuMotion() ? t * 14 : 8)) % 34 + 34) % 34;
				if (band < 2.5) pixel(g, fit, gx + x, gy + y, 0x80000000 | tint);
				else if (m.rim(x, y)) pixel(g, fit, gx + x, gy + y, 0x50000000 | tint & 0x3F1F5F);
			}
		}
		sprite(g, "mirror", fit.sx(r.x()), fit.sy(r.y()), (int) Math.round(r.w() * fit.scale()), (int) Math.round(r.h() * fit.scale()));
	}

	void crossing(GuiGraphicsExtractor g, HallScene.Fit fit, HallScene.Rect r, double s) {
		if (s < 0 || s > 0.9 || !Theme.menuMotion()) return;
		MirrorGlass m = mirrorGlass();
		double cx = r.x() + (m.w() > 0 ? m.x() + m.w() / 2.0 : r.w() / 2.0), cy = r.y() + (m.h() > 0 ? m.y() + m.h() / 2.0 : r.h() / 2.0), k = s / 0.9;
		if (k < 0.35) g.fill(fit.x(), fit.y(), fit.sx(scene.width()), fit.sy(scene.height()), (int) ((0.35 - k) / 0.35 * 150) << 24 | 0x2A0A40);
		int alpha = (int) ((1 - k) * 220) << 24;
		for (double ring : new double[] {k * 380, k * 260}) {
			int steps = Math.max(24, (int) (ring * 6.3));
			for (int i = 0; i < steps; i++) {
				double a = i * Math.PI * 2 / steps;
				pixel(g, fit, (int) Math.round(cx + Math.cos(a) * ring), (int) Math.round(cy + Math.sin(a) * ring), alpha | 0xD080FF);
			}
		}
	}

	void highlight(GuiGraphicsExtractor g, HallScene.Fit fit, HallScene.Rect r, double t) {
		int x0 = fit.sx(r.x()), y0 = fit.sy(r.y()), x1 = fit.sx(r.x() + r.w()), y1 = fit.sy(r.y() + r.h());
		int a = (int) (28 + 14 * Math.sin(t * 5));
		g.fill(x0, y0, x1, y1, a << 24 | 0xFFE8A0);
		int len = Math.max(4, Math.min(x1 - x0, y1 - y0) / 4), c = 0xFFF2C94C;
		g.fill(x0, y0, x0 + len, y0 + 1, c);
		g.fill(x0, y0, x0 + 1, y0 + len, c);
		g.fill(x1 - len, y0, x1, y0 + 1, c);
		g.fill(x1 - 1, y0, x1, y0 + len, c);
		g.fill(x0, y1 - 1, x0 + len, y1, c);
		g.fill(x0, y1 - len, x0 + 1, y1, c);
		g.fill(x1 - len, y1 - 1, x1, y1, c);
		g.fill(x1 - 1, y1 - len, x1, y1, c);
	}

	void ring(GuiGraphicsExtractor g, HallScene.Fit fit, double fill, double t) {
		double cx = scene.medallionX(), cy = scene.medallionY(), r = scene.medallionR();
		int alpha = (int) (255 * (0.75 + 0.25 * Math.sin(t * 3)));
		for (int y = (int) (cy - r - 1); y <= cy + r + 1; y++) {
			for (int x = (int) (cx - r - 1); x <= cx + r + 1; x++) {
				double dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = Math.sqrt(dx * dx + dy * dy);
				if (d < r || d >= r + 1) continue;
				double f = (Math.atan2(dx, -dy) / (Math.PI * 2) + 1) % 1;
				pixel(g, fit, x, y, f < fill ? alpha << 24 | 0x6FCF2F : 0x70000000);
			}
		}
	}

	void mirror(GuiGraphicsExtractor g, HallScene.Fit fit, double t) {
		if (!scene.mirror()) return;
		double cx = scene.medallionX(), cy = scene.medallionY(), r = scene.medallionR();
		double sweep = (t / 7 % 1) * 3 - 1;
		for (int y = (int) (cy - r); y <= cy + r; y++) {
			for (int x = (int) (cx - r); x <= cx + r; x++) {
				double dx = x + 0.5 - cx, dy = y + 0.5 - cy, d = Math.sqrt(dx * dx + dy * dy);
				if (d >= r) continue;
				double v = 0.5 - dy / r * 0.5;
				int shade = (int) (34 + v * 40 - (d > r - 1.5 ? 18 : 0));
				pixel(g, fit, x, y, 0xFF000000 | (shade * 4 / 5) << 16 | (shade * 9 / 10) << 8 | Math.min(255, shade + 14));
			}
		}
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			int size = Math.max(8, (int) (r * 1.25 * fit.scale()) / 8 * 8);
			int fx = fit.sx(cx) - size / 2, fy = fit.sy(cy) - size / 2;
			PlayerFaceExtractor.extractRenderState(g, mc.player.getSkin(), fx, fy, size);
			g.fill(fx, fy, fx + size, fy + size, 0x283A5A80);
		}
		for (int y = (int) (cy - r); y <= cy + r; y++) {
			for (int x = (int) (cx - r); x <= cx + r; x++) {
				double dx = x + 0.5 - cx, dy = y + 0.5 - cy;
				if (Math.sqrt(dx * dx + dy * dy) >= r - 1) continue;
				double band = (dx + dy) / r - sweep * 2;
				if (Math.abs(band) < 0.12) pixel(g, fit, x, y, 0x50FFFFFF);
				else if (Math.abs(band + 0.4) < 0.06) pixel(g, fit, x, y, 0x30FFFFFF);
				else if (dx + dy < -r * 0.9 && dx + dy > -r * 1.05) pixel(g, fit, x, y, 0x28FFFFFF);
			}
		}
	}

	private static void pixel(GuiGraphicsExtractor g, HallScene.Fit fit, int x, int y, int color) {
		g.fill(fit.sx(x), fit.sy(y), fit.sx(x + 1), fit.sy(y + 1), color);
	}

	static void bannerTop(GuiGraphicsExtractor g, int x, int y, int w) {
		sprite(g, "banner_top_left", x, y, 17, 14);
		sprite(g, "banner_top_mid", x + 17, y, w - 34, 14);
		sprite(g, "banner_top_right", x + w - 17, y, 17, 14);
	}

	static void banner(GuiGraphicsExtractor g, int x, int y, int w, int h) {
		int top = 14, side = 17, bottom = 22, body = h - top - bottom, gem = 9, gx = x + (w - gem) / 2;
		sprite(g, "banner_top_left", x, y, side, top);
		sprite(g, "banner_top_mid", x + side, y, w - side * 2, top);
		sprite(g, "banner_top_right", x + w - side, y, side, top);
		sprite(g, "banner_left", x, y + top, side, body);
		sprite(g, "banner_cloth", x + side, y + top, w - side * 2, body);
		sprite(g, "banner_right", x + w - side, y + top, side, body);
		int by = y + h - bottom;
		sprite(g, "banner_bottom_left", x, by, 21, bottom);
		sprite(g, "banner_bottom_fill", x + 21, by, gx - x - 21, bottom);
		sprite(g, "banner_bottom_gem", gx, by, gem, bottom);
		sprite(g, "banner_bottom_fill", gx + gem, by, x + w - 20 - gx - gem, bottom);
		sprite(g, "banner_bottom_right", x + w - 20, by, 20, bottom);
	}

	static void sprite(GuiGraphicsExtractor g, String name, int x, int y, int w, int h) {
		Theme.glyph(g, "hall/" + name, x, y, w, h);
	}

	private static final int SMALL = 16, SMALL_HALL = 17, LARGE = 24;

	static void icon(GuiGraphicsExtractor g, HallEntry e, int cx, int cy) {
		boolean hall = e.icon.startsWith("hall/icon_");
		int size = hall ? SMALL_HALL : SMALL;
		Theme.glyph(g, hall ? "hall/icon_small_" + e.icon.substring(10) : e.icon, cx - size / 2, cy - size / 2, size);
	}

	static void bigIcon(GuiGraphicsExtractor g, HallEntry e, int cx, int cy) {
		if (!e.icon.startsWith("menu_")) {
			icon(g, e, cx, cy);
			return;
		}
		Theme.glyph(g, e.icon + "_large", cx - LARGE / 2, cy - LARGE / 2, LARGE);
	}
}
