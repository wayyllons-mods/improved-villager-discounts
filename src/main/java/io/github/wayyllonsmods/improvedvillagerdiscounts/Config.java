package io.github.wayyllonsmods.improvedvillagerdiscounts;

import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;
import org.slf4j.Logger;

public final class Config {
	private static final Logger LOGGER = LogUtils.getLogger();
	private static final int DEFAULT_MAX_CURES = 3;
	private static final int DEFAULT_MAX_DISCOUNT = 75;
	private static final boolean DEFAULT_USE_LOWEST_PRICE = true;
	private static final String DEFAULT_FILE = """
		# Run /reload to apply changes.

		# How many cures of the same villager, counted across all players, reach the maximum discount.
		max_cures=%d

		# The permanent discount at that point, in percent of the base price (0 to 100).
		# Each cure adds an equal share: with 3 cures and 75, that is 25, 50, then 75.
		max_discount=%d

		# true: each trade uses whichever is cheaper, the percentage above or vanilla's flat discount for one cure.
		# false: always use the percentage, even where vanilla would be cheaper.
		use_lowest_price=%b
		""".formatted(DEFAULT_MAX_CURES, DEFAULT_MAX_DISCOUNT, DEFAULT_USE_LOWEST_PRICE);

	private static volatile int maxCures = DEFAULT_MAX_CURES;
	private static volatile int maxDiscount = DEFAULT_MAX_DISCOUNT;
	private static volatile boolean useLowestPrice = DEFAULT_USE_LOWEST_PRICE;

	private Config() {
	}

	public static int maxCures() {
		return maxCures;
	}

	/** Percent of the base price. */
	public static int maxDiscount() {
		return maxDiscount;
	}

	public static boolean useLowestPrice() {
		return useLowestPrice;
	}

	public static void load(Path gameDirectory) {
		Path file = gameDirectory.resolve("config").resolve("improved_villager_discounts.properties");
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

		maxCures = parseInt(properties, "max_cures", DEFAULT_MAX_CURES, 1, 1000);
		maxDiscount = parseInt(properties, "max_discount", DEFAULT_MAX_DISCOUNT, 0, 100);
		useLowestPrice = parseBoolean(properties, "use_lowest_price", DEFAULT_USE_LOWEST_PRICE);
		LOGGER.info("Loaded config: max_cures={}, max_discount={}, use_lowest_price={}", maxCures, maxDiscount, useLowestPrice);
	}

	private static int parseInt(Properties properties, String key, int defaultValue, int min, int max) {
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

	private static boolean parseBoolean(Properties properties, String key, boolean defaultValue) {
		String value = properties.getProperty(key);
		if (value == null) {
			return defaultValue;
		}

		return switch (value.trim().toLowerCase(Locale.ROOT)) {
			case "true" -> true;
			case "false" -> false;
			default -> {
				LOGGER.warn("Invalid {} '{}', it must be true or false. Using {}", key, value, defaultValue);
				yield defaultValue;
			}
		};
	}
}
