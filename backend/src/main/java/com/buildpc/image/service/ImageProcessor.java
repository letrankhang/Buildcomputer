package com.buildpc.image.service;

import java.awt.Color;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Locale;
import java.util.Set;

import javax.imageio.ImageIO;

import net.coobird.thumbnailator.Thumbnails;
import org.springframework.stereotype.Component;

@Component
class ImageProcessor {

    record Sizes(byte[] large, byte[] medium, byte[] small) {
    }

    private static final Set<String> FORMATS = Set.of("jpeg", "png");
    private static final long MAX_PIXELS = 25_000_000;
    private static final int LARGE = 1600;
    private static final int MEDIUM = 800;
    private static final int SMALL = 400;

    Sizes process(byte[] file) {
        try {
            var longest = longestSide(file);
            var picture = onWhite(Thumbnails.of(new ByteArrayInputStream(file))
                    .size(Math.min(LARGE, longest), Math.min(LARGE, longest))
                    .asBufferedImage());
            return new Sizes(jpeg(picture, LARGE), jpeg(picture, MEDIUM), jpeg(picture, SMALL));
        } catch (IOException | IllegalArgumentException | IndexOutOfBoundsException e) {
            throw ImageException.notAnImage();
        }
    }

    // Why: a tiny file can unpack to gigabytes, so the size is read before the pixels.
    private static int longestSide(byte[] file) throws IOException {
        try (var input = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw ImageException.notAnImage();
            }
            var reader = readers.next();
            try {
                if (!FORMATS.contains(reader.getFormatName().toLowerCase(Locale.ROOT))) {
                    throw ImageException.notAnImage();
                }
                reader.setInput(input, true, true);
                var width = reader.getWidth(0);
                var height = reader.getHeight(0);
                if ((long) width * height > MAX_PIXELS) {
                    throw ImageException.tooLarge();
                }
                return Math.max(width, height);
            } finally {
                reader.dispose();
            }
        }
    }

    private static BufferedImage onWhite(BufferedImage image) {
        var result = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_RGB);
        var graphics = result.createGraphics();
        graphics.drawImage(image, 0, 0, Color.WHITE, null);
        graphics.dispose();
        return result;
    }

    private static byte[] jpeg(BufferedImage image, int limit) throws IOException {
        var side = Math.min(limit, Math.max(image.getWidth(), image.getHeight()));
        var output = new ByteArrayOutputStream();
        Thumbnails.of(image).size(side, side).outputFormat("jpg").outputQuality(0.85).toOutputStream(output);
        return output.toByteArray();
    }
}
