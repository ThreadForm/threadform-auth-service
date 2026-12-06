package com.threadform.auth;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.Iterator;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class ProfileImageValidator {

	private static final int MAX_IMAGE_BYTES = 1_048_576;
	private static final int MAX_IMAGE_DATA_URI_LENGTH = 1_400_000;
	private static final int MAX_IMAGE_DIMENSION = 2_048;
	private static final long MAX_IMAGE_PIXELS = 4_194_304L;
	private static final Pattern DATA_URI = Pattern.compile("^data:image/(png|jpeg);base64,([A-Za-z0-9+/]+={0,2})$");

	private ProfileImageValidator() {
	}

	static String validate(String image) {
		if (image == null || image.isBlank()) {
			return null;
		}
		if (image.length() > MAX_IMAGE_DATA_URI_LENGTH) {
			throw invalidImage();
		}
		Matcher matcher = DATA_URI.matcher(image);
		if (!matcher.matches()) {
			throw invalidImage();
		}

		byte[] bytes;
		try {
			bytes = Base64.getDecoder().decode(matcher.group(2));
		}
		catch (IllegalArgumentException exception) {
			throw invalidImage();
		}
		if (bytes.length == 0 || bytes.length > MAX_IMAGE_BYTES) {
			throw invalidImage();
		}

		String declaredFormat = matcher.group(1).toLowerCase(Locale.ROOT);
		try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(bytes))) {
			if (input == null) {
				throw invalidImage();
			}
			Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
			if (!readers.hasNext()) {
				throw invalidImage();
			}
			ImageReader reader = readers.next();
			try {
				reader.setInput(input, true, true);
				String actualFormat = reader.getFormatName().toLowerCase(Locale.ROOT);
				boolean matchingFormat = declaredFormat.equals("png")
						? actualFormat.equals("png")
						: actualFormat.equals("jpeg") || actualFormat.equals("jpg");
				int width = reader.getWidth(0);
				int height = reader.getHeight(0);
				if (!matchingFormat
						|| width < 1
						|| height < 1
						|| width > MAX_IMAGE_DIMENSION
						|| height > MAX_IMAGE_DIMENSION
						|| (long) width * height > MAX_IMAGE_PIXELS) {
					throw invalidImage();
				}
				BufferedImage decoded = reader.read(0);
				if (decoded == null) {
					throw invalidImage();
				}
			}
			finally {
				reader.dispose();
			}
		}
		catch (IOException exception) {
			throw invalidImage();
		}
		return image;
	}

	private static ResponseStatusException invalidImage() {
		return new ResponseStatusException(
				HttpStatus.BAD_REQUEST,
				"Profile image must be a valid JPEG or PNG no larger than 1 MB and 2048 × 2048 pixels.");
	}
}
