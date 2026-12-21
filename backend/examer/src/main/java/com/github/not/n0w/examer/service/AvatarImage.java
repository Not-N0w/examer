package com.github.not.n0w.examer.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.MemoryCacheImageInputStream;
import javax.imageio.stream.MemoryCacheImageOutputStream;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;

final class AvatarImage {
    private static final int SIZE = 256;

    static byte[] read(MultipartFile file) {
        if (file.getSize() > 5 * 1024 * 1024) {
            throw new ResponseStatusException(HttpStatus.valueOf(413));
        }
        try (var stream = file.getInputStream(); var input = new MemoryCacheImageInputStream(stream)) {
            var readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) throw invalidImage();
            ImageReader reader = readers.next();
            try {
                String format = reader.getFormatName();
                if (!format.equalsIgnoreCase("png") && !format.equalsIgnoreCase("jpeg")) {
                    throw invalidImage();
                }
                reader.setInput(input);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > 8192 || height > 8192 || (long) width * height > 20_000_000) {
                    throw invalidImage();
                }
                int side = Math.min(width, height);
                var params = reader.getDefaultReadParam();
                params.setSourceRegion(new java.awt.Rectangle((width - side) / 2, (height - side) / 2, side, side));
                int scale = Math.max(1, side / SIZE);
                params.setSourceSubsampling(scale, scale, 0, 0);
                return resize(reader.read(0, params));
            } finally {
                reader.dispose();
            }
        } catch (IOException | IllegalArgumentException e) {
            throw invalidImage();
        }
    }

    private static byte[] resize(BufferedImage source) throws IOException {
        var avatar = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
        var graphics = avatar.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, SIZE, SIZE, null);
        } finally {
            graphics.dispose();
        }
        var result = new ByteArrayOutputStream();
        try (var output = new MemoryCacheImageOutputStream(result)) {
            ImageIO.write(avatar, "png", output);
        }
        return result.toByteArray();
    }

    private static ResponseStatusException invalidImage() {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, "Expected a PNG or JPEG image");
    }
}
