package ksu.chat.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.logging.LogUtils;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.Logger;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.concurrent.atomic.AtomicInteger;

/** Полноэкранный просмотр фотографии, полученной из Telegram. */
public class PhotoScreen extends Screen {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final AtomicInteger TEXTURE_SEQ = new AtomicInteger(0);

    private final byte[] imageData;
    private DynamicTexture dynamicTexture;
    private ResourceLocation textureLocation;
    private int imageWidth;
    private int imageHeight;
    private boolean loaded = false;

    public static void open(byte[] data) {
        Minecraft.getInstance().setScreen(new PhotoScreen(data));
    }

    public PhotoScreen(byte[] imageData) {
        super(Component.literal("Фото"));
        this.imageData = imageData;
    }

    @Override
    protected void init() {
        super.init();
        loadTexture();
    }

    private void loadTexture() {
        try {
            BufferedImage bimg = ImageIO.read(new ByteArrayInputStream(imageData));
            if (bimg == null) {
                LOGGER.warn("[KsuChat] ImageIO вернул null");
                return;
            }

            ByteArrayOutputStream pngOut = new ByteArrayOutputStream();
            ImageIO.write(bimg, "png", pngOut);
            NativeImage nativeImage = NativeImage.read(new ByteArrayInputStream(pngOut.toByteArray()));
            imageWidth = nativeImage.getWidth();
            imageHeight = nativeImage.getHeight();

            if (textureLocation != null) {
                Minecraft.getInstance().getTextureManager().release(textureLocation);
            }
            dynamicTexture = new DynamicTexture(nativeImage);
            textureLocation = ResourceLocation.fromNamespaceAndPath("ksuchat", "photo_" + TEXTURE_SEQ.getAndIncrement());
            Minecraft.getInstance().getTextureManager().register(textureLocation, dynamicTexture);
            loaded = true;
            LOGGER.info("[KsuChat] Фото загружено: {}x{}", imageWidth, imageHeight);
        } catch (Exception e) {
            LOGGER.warn("[KsuChat] Ошибка загрузки фото: {}", e.getMessage(), e);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, this.width, this.height, 0xFF000000);

        if (loaded && dynamicTexture != null) {
            int maxW = (int) (this.width * 0.9);
            int maxH = (int) (this.height * 0.9);
            float scale = Math.min((float) maxW / imageWidth, (float) maxH / imageHeight);
            int drawW = (int) (imageWidth * scale);
            int drawH = (int) (imageHeight * scale);
            int x = (this.width - drawW) / 2;
            int y = (this.height - drawH) / 2;

            graphics.pose().pushPose();
            graphics.pose().translate(x, y, 0);
            graphics.pose().scale(scale, scale, 1);
            RenderSystem.enableBlend();
            graphics.blit(textureLocation, 0, 0, 0, 0, imageWidth, imageHeight, imageWidth, imageHeight);
            graphics.pose().popPose();
        } else {
            graphics.drawCenteredString(this.font, "Загрузка...", this.width / 2, this.height / 2, 0xFFFFFF);
        }

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return true;
    }

    @Override
    public void onClose() {
        if (textureLocation != null) {
            Minecraft.getInstance().getTextureManager().release(textureLocation);
            textureLocation = null;
        }
        dynamicTexture = null;
        super.onClose();
    }
}
