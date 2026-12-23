package com.animechat.service;

import com.animechat.exception.ApiException;
import com.cloudinary.Cloudinary;
import com.cloudinary.utils.ObjectUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class ImageService {

    private static final Logger log = LoggerFactory.getLogger(ImageService.class);

    private static final long MAX_BYTES = 2L * 1024 * 1024;
    private static final int MIN_DIM = 128;
    private static final int MAX_DIM = 4096;
    private static final long MAX_PIXELS = 16_000_000L;
    private static final int OUTPUT_MAX_SIDE = 1000;

    public static final String CHARACTER_FOLDER = "anime_chat/characters";
    public static final String AVATAR_FOLDER = "anime_chat/avatars";

    private static final String CLOUD_HOST = "https://res.cloudinary.com/";
    private static final Pattern PUBLIC_ID = Pattern.compile("/upload/(?:v\\d+/)?(.+)\\.[A-Za-z0-9]+$");

    private final Cloudinary cloudinary;

    public ImageService(Cloudinary cloudinary) {
        this.cloudinary = cloudinary;
    }

    /** Character pictures (unchanged behaviour). */
    public String store(MultipartFile file) {
        return store(file, CHARACTER_FOLDER);
    }

    /** Validates, re-encodes and uploads the image into the given Cloudinary folder. Returns the https URL. */
    public String store(MultipartFile file, String folder) {
        if (file == null || file.isEmpty()) throw bad("Choose an image file");
        if (file.getSize() > MAX_BYTES) throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "Image must be 2 MB or smaller");

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException e) {
            throw bad("Could not read the uploaded file");
        }
        return storeBytes(bytes, folder);
    }

    /** Same checks and clean-up for a picture that is already in memory (used for generated story art). */
    public String storeBytes(byte[] bytes, String folder) {

        boolean png = isPng(bytes);
        if (!png && !isJpeg(bytes)) throw bad("Only JPEG and PNG images are allowed");

        BufferedImage source = decode(bytes, png);
        BufferedImage output = redraw(source, png && source.getColorModel().hasAlpha());

        byte[] data;
        try {
            data = encode(output, png);
        } catch (IOException e) {
            log.error("Failed to encode image", e);
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Could not process the image");
        }

        String url;
        try {
            Map<?, ?> result = cloudinary.uploader().upload(data, ObjectUtils.asMap(
                    "public_id", folder + "/" + UUID.randomUUID().toString().replace("-", ""),
                    "resource_type", "image"));
            Object secure = result.get("secure_url");
            url = secure == null ? null : secure.toString();
        } catch (IOException | RuntimeException e) {
            log.error("Cloudinary upload failed", e);
            url = null;
        }
        if (url == null) throw new ApiException(HttpStatus.BAD_GATEWAY, "Could not upload the image. Please try again.");
        return url;
    }

    /** Deletes an image from Cloudinary. Ignores null values and anything that is not a Cloudinary URL. */
    public void delete(String imageUrl) {
        if (imageUrl == null || !imageUrl.startsWith(CLOUD_HOST)) return;
        Matcher m = PUBLIC_ID.matcher(imageUrl);
        if (!m.find()) return;
        try {
            cloudinary.uploader().destroy(m.group(1),
                    ObjectUtils.asMap("resource_type", "image", "invalidate", true));
        } catch (IOException | RuntimeException e) {
            log.warn("Could not delete image {}", imageUrl, e);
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

    private static byte[] encode(BufferedImage img, boolean png) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        if (png) {
            ImageIO.write(img, "png", out);
        } else {
            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            try (ImageOutputStream os = ImageIO.createImageOutputStream(out)) {
                ImageWriteParam param = writer.getDefaultWriteParam();
                param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
                param.setCompressionQuality(0.88f);
                writer.setOutput(os);
                writer.write(null, new IIOImage(img, null, null), param);
            } finally {
                writer.dispose();
            }
        }
        return out.toByteArray();
    }

    private static ApiException bad(String message) {
        return new ApiException(HttpStatus.BAD_REQUEST, message);
    }
}
