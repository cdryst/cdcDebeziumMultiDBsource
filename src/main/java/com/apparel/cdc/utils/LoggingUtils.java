package com.apparel.cdc.utils;

import org.slf4j.Logger;

/**
 * Centralized logging utility that provides optimized logging methods
 * with single log level checks to avoid repeated isDebugEnabled() calls.
 */
public final class LoggingUtils {

    private LoggingUtils() {
        // Utility class - prevent instantiation
    }

    /**
     * Log debug message with single level check
     */
    public static void debug(final Logger logger, final String message, final Object... args) {
        if (logger.isDebugEnabled()) {
            logger.debug(message, args);
        }
    }

    /**
     * Log debug message with single level check and throwable
     */
    public static void debug(final Logger logger, final String message, final Throwable throwable, Object... args) {
        if (logger.isDebugEnabled()) {
            logger.debug(message, throwable);
        }
    }

    /**
     * Log info message with single level check
     */
    public static void info(final Logger logger, final String message, final Object... args) {
        if (logger.isInfoEnabled()) {
            logger.info(message, args);
        }
    }

    /**
     * Log warn message with single level check
     */
    public static void warn(final Logger logger, final String message, final Object... args) {
        if (logger.isWarnEnabled()) {
            logger.warn(message, args);
        }
    }

    /**
     * Log warn message with single level check and throwable
     */
    public static void warn(final Logger logger, final String message, final Throwable throwable, Object... args) {
        if (logger.isWarnEnabled()) {
            logger.warn(message, throwable);
        }
    }

    /**
     * Log error message with single level check
     */
    public static void error(final Logger logger, final String message, final Object... args) {
        if (logger.isErrorEnabled()) {
            logger.error(message, args);
        }
    }
}
