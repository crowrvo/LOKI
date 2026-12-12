package br.com.crowrvo.loki.shared.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureResources;
import net.minecraft.resources.Identifier;

import java.util.HashMap;
import java.util.Map;

public final class Textures {
	public static final class Canvas {
		private final TextureResources resources;
		public final NativeImage pixels;

		private Canvas(TextureResources resources, NativeImage pixels) {
			this.resources = resources;
			this.pixels = pixels;
		}

		public void upload() {
			pixels.writeToGpuTexture(RenderSystem.getDevice().createCommandEncoder(), resources.texture());
		}
	}

	private static final Map<Identifier, TextureResources> OWNED = new HashMap<>();
	private static final Map<Identifier, NativeImage> PIXELS = new HashMap<>();

	public static void put(Identifier id, NativeImage image) {
		try (image) {
			own(id, TextureResources.from2dImage(id::toString, image));
		}
	}

	public static Canvas canvas(Identifier id, int width, int height) {
		NativeImage pixels = new NativeImage(width, height, true);
		TextureResources resources = TextureResources.from2dImage(id::toString, pixels);
		own(id, resources);
		PIXELS.put(id, pixels);
		return new Canvas(resources, pixels);
	}

	public static void release(Identifier id) {
		TextureResources old = OWNED.remove(id);
		if (old == null) return;
		Minecraft.getInstance().getTextureManager().release(id);
		old.close();
		NativeImage pixels = PIXELS.remove(id);
		if (pixels != null) pixels.close();
	}

	private static void own(Identifier id, TextureResources resources) {
		release(id);
		OWNED.put(id, resources);
		Minecraft.getInstance().getTextureManager().registerProvider(id, new ExternalTextureProvider(resources));
	}

	private Textures() {}
}
