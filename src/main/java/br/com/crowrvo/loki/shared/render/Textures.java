package br.com.crowrvo.loki.shared.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;

public final class Textures {
	public static final class Canvas {
		private final DynamicTexture texture;
		public final NativeImage pixels;

		private Canvas(DynamicTexture texture) {
			this.texture = texture;
			this.pixels = texture.getPixels();
		}

		public void upload() {
			texture.upload();
		}
	}

	public static void put(Identifier id, NativeImage image) {
		Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
	}

	public static Canvas canvas(Identifier id, int width, int height) {
		DynamicTexture texture = new DynamicTexture(id::toString, width, height, true);
		Minecraft.getInstance().getTextureManager().register(id, texture);
		return new Canvas(texture);
	}

	public static void release(Identifier id) {
		Minecraft.getInstance().getTextureManager().release(id);
	}

	private Textures() {}
}
