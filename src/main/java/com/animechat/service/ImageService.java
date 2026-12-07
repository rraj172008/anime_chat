package com.animechat.service;

import com.animechat.exception.ApiException;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Iterator;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
public class ImageService {

    private static final Logger log = LoggerFactory.getLogger(ImageService.class);

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final int MIN_DIM = 128;
    private static final int MAX_DIM = 4096;
    private static final long MAX_PIXELS = 16_000_000L;
    private static final int OUTPUT_MAX_SIDE = 1000;
    private static final Pattern SAFE_NAME = Pattern.compile("^[0-9a-f]{32}\\.(jpg|png)$");

    private final Path dir;

    public ImageService(@Value("${app.upload-dir}") String uploadDir) {
        this.dir = Path.of(uploadDir).toAbsolutePath().normalize().resolve("characters");
    }

    @PostConstruct
    void init() throws IOException {
        Files.createDirectories(dir);
        log.info("Character images stored in {}", dir);
    }

    /** Validates, re-encodes and stores the image. Returns the generated filename. */
    public String store(MultipartFile file) {
        if (file == null || file.isEmpty()) throw bad("Choose an image file");
        if (file.getSize() > MAX_BYTES) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Image must be 2 MB or smaller");

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw bad("Could not read the uploaded file");
        }

        boolean png = isPng(bytes);
        if (!png && !isJpeg(bytes)) throw bad("Only JPEG and PNG images are allowed");

        BufferedImage source = decode(bytes, png);
        BufferedImage output = redraw(source, png && source.getColorModel().hasAlpha());

        String filename = UUID.randomUUID().toString().replace("-", "") + (png ? ".png" : ".jpg");
        Path target = dir.resolve(filename);
        try {
            if (png) {
                ImageIO.write(output, "png", target.toFile());
            } else {
                writeJpeg(output, target);
            }
        } catch (IOException e) {
            log.error("Failed to write image", e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not save the image");
        }
        return filename;
    }

    /** Returns the file path if the name is a valid stored image, otherwise null. */
    public Path resolve(String filename) {
        if (filename == null || !SAFE_NAME.matcher(filename).matches()) return null;
        Path p = dir.resolve(filename).normalize();
        if (!p.startsWith(dir) || !Files.isRegularFile(p)) return null;
        return p;
    }

    public void delete(String filename) {
        if (filename == null || !SAFE_NAME.matcher(filename).matches()) return;
        try {
            Files.deleteIfExists(dir.resolve(filename));
        } catch (IOException e) {
            log.warn("Could not delete image {}", filename, e);
        }
    }

    // ---- internals ----

    private static boolean isPng(byte[] b) {
        return b.length > 8 && (b[0] & 0xFF) == 0x89 && b[1] == 'P' && b[2] == 'N' && b[3] == 'G'
                && b[4] == 0x0D && b[5] == 0x0A && b[6] == 0x1A && b[7] == 0x0A;
    }

    private static boolean isJpeg(byte[] b) {
        return b.length > 3 && (b[0] & 0xFF) == 0xFF && (b[1] & 0xFF) == 0xD8 && (b[2] & 0xFF) == 0xFF;
    }

    private BufferedImage decode(byte[] bytes, boolean expectPng) {
        try (ImageInputStream in = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(in);
            if (!readers.hasNext()) throw bad("That file is not a valid image");
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                String format = reader.getFormatName().toLowerCase();
                if (expectPng ? !format.equals("png") : !format.equals("jpeg")) {
                    throw bad("That file is not a valid image");
                }
                int w = reader.getWidth(0);
                int h = reader.getHeight(0);
                if (w < MIN_DIM || h < MIN_DIM) throw bad("Image must be at least " + MIN_DIM + " x " + MIN_DIM + " pixels");
                if (w > MAX_DIM || h > MAX_DIM || (long) w * h > MAX_PIXELS) throw bad("Image dimensions are too large");
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (ApiException e) {
            throw e;
        } catch (IOException | RuntimeException e) {
            throw bad("Unsupported or corrupt image. Please use a standard RGB JPEG or PNG.");
        }
    }

    /** Draws onto a brand-new bitmap so no metadata or trailing data from the original survives. */
    private static BufferedImage redraw(BufferedImage src, boolean keepAlpha) {
        int w = src.getWidth(), h = src.getHeight();
        double scale = Math.min(1.0, (double) OUTPUT_MAX_SIDE / Math.max(w, h));
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));

        BufferedImage out = new BufferedImage(nw, nh, keepAlpha ? BufferedImage.TYPE_INT_ARGB : BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        try {
            if (!keepAlpha) {
                g.setColor(Color.WHITE);
                g.fillRect(0, 0, nw, nh);
            }
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.drawImage(src, 0, 0, nw, nh, null);
        } finally {
            g.dispose();
        }
        return out;
    }

    private static void writeJpeg(BufferedImage img, Path target) throws IOException {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        try (ImageOutputStream os = ImageIO.createImageOutputStream(target.toFile())) {
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.88f);
            writer.setOutput(os);
            writer.write(null, new IIOImage(img, null, null), param);   // null metadata = none written
        } finally {
            writer.dispose();
        }
    }

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}