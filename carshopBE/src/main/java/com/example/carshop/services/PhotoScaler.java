package com.example.carshop.services;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Optional;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import net.coobird.thumbnailator.Thumbnails;

/**
 * Makes a photo ready for visitors: a JPEG of a sensible size, turned the way it was taken, without
 * the data the phone adds (the place it was taken in).
 */
final class PhotoScaler {

  /** The longer side: a whole Full HD screen, for the zoomed gallery. */
  private static final int MAX_SIDE = 1920;
  /** More would take too much memory to open; phones take up to 50 million. */
  private static final long MAX_PIXELS = 64_000_000;

  private PhotoScaler() {
  }

  /** Empty when it is not an image that can be read, or it is too big. */
  static Optional<byte[]> scale(byte[] file) {
    try {
      int longerSide = longerSide(file);
      if (longerSide == 0) {
        return Optional.empty();
      }
      // a smaller photo keeps its size
      int side = Math.min(longerSide, MAX_SIDE);
      ByteArrayOutputStream jpeg = new ByteArrayOutputStream();
      Thumbnails.of(new ByteArrayInputStream(file)).size(side, side).addFilter(PhotoScaler::onWhite)
          .outputFormat("jpg").outputQuality(0.85).toOutputStream(jpeg);
      return Optional.of(jpeg.toByteArray());
    } catch (IOException | RuntimeException e) {
      // the readers throw both for damaged files
      return Optional.empty();
    }
  }

  /** Read from the header, before the whole image is opened; 0 when it cannot be opened. */
  private static int longerSide(byte[] file) throws IOException {
    try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(file))) {
      Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
      if (!readers.hasNext()) {
        return 0;
      }
      ImageReader reader = readers.next();
      try {
        reader.setInput(input);
        int width = reader.getWidth(0);
        int height = reader.getHeight(0);
        return (long) width * height > MAX_PIXELS ? 0 : Math.max(width, height);
      } finally {
        reader.dispose();
      }
    }
  }

  /** A JPEG has no transparency: without this it would turn black. */
  private static BufferedImage onWhite(BufferedImage image) {
    BufferedImage result = new BufferedImage(image.getWidth(), image.getHeight(),
        BufferedImage.TYPE_INT_RGB);
    Graphics2D graphics = result.createGraphics();
    graphics.drawImage(image, 0, 0, Color.WHITE, null);
    graphics.dispose();
    return result;
  }
}
