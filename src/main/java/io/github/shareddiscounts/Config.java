package io.github.shareddiscounts;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;
import org.slf4j.Logger;

public final class Config {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int DEFAULT_MAX_CURES = 3;
	private static final int DEFAULT_MAX_DISCOUNT = 75;
	private static final String DEFAULT_FILE = """
		# Run /reload to apply changes.

		# How many cures of the same villager, counted across all players, reach the maximum discount.
		max_cures=%d

		# The permanent discount at that point, in percent of the base price (0 to 100).
		# Each cure adds an equal share: with 3 cures and 75, that is 25, 50, then 75.
		max_discount=%d
		""".formatted(DEFAULT_MAX_CURES, DEFAULT_MAX_DISCOUNT);

	private static volatile int maxCures = DEFAULT_MAX_CURES;
	private static volatile int maxDiscount = DEFAULT_MAX_DISCOUNT;

	private Config() {
	}

	public static int maxCures() {
		return maxCures;
	}

	/** Percent of the base price. */
	public static int maxDiscount() {
		return maxDiscount;
	}

	public static void load(Path gameDirectory) {
		Path file = gameDirectory.resolve("config").resolve("shared_discounts.properties");
		Properties properties = new Properties();

		try {
			if (Files.notExists(file)) {
				Files.createDirectories(file.getParent());
				Files.writeString(file, DEFAULT_FILE);
			}

			try (Reader reader = Files.newBufferedReader(file)) {
				properties.load(reader);
			}
		} catch (IOException | IllegalArgumentException e) {
			LOGGER.error("Could not read {}", file, e);
		}

		maxCures = parse(properties, "max_cures", DEFAULT_MAX_CURES, 1, 1000);
		maxDiscount = parse(properties, "max_discount", DEFAULT_MAX_DISCOUNT, 0, 100);
		LOGGER.info("Villager cures reach a {}% discount after {} cure(s)", maxDiscount, maxCures);
	}

	private static int parse(Properties properties, String key, int defaultValue, int min, int max) {
		String value = properties.getProperty(key);
		if (value == null) {
			return defaultValue;
		}

		try {
			int parsed = Integer.parseInt(value.trim());
			if (parsed >= min && parsed <= max) {
				return parsed;
			}
		} catch (NumberFormatException e) {
			// Reported below.
		}

		LOGGER.warn("Invalid {} '{}', it must be a whole number from {} to {}. Using {}", key, value, min, max, defaultValue);
		return defaultValue;
	}
}
