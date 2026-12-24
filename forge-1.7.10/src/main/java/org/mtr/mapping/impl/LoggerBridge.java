package org.mtr.mapping.impl;

import org.apache.logging.log4j.Logger;

/**
 * The simulation core is redirected to these methods when the mod is built. Newer versions of Log4j have them in {@link Logger} itself.
 */
@SuppressWarnings("unused")
public final class LoggerBridge {

	private LoggerBridge() {
	}

	public static void debug(Logger logger, String message, Object parameter) {
		logger.debug(message, new Object[]{parameter});
	}

	public static void debug(Logger logger, String message, Object parameter1, Object parameter2) {
		logger.debug(message, new Object[]{parameter1, parameter2});
	}

	public static void info(Logger logger, String message, Object parameter) {
		logger.info(message, new Object[]{parameter});
	}

	public static void info(Logger logger, String message, Object parameter1, Object parameter2) {
		logger.info(message, new Object[]{parameter1, parameter2});
	}

	public static void info(Logger logger, String message, Object parameter1, Object parameter2, Object parameter3, Object parameter4, Object parameter5) {
		logger.info(message, new Object[]{parameter1, parameter2, parameter3, parameter4, parameter5});
	}

	public static void warn(Logger logger, String message, Object parameter) {
		logger.warn(message, new Object[]{parameter});
	}
}
