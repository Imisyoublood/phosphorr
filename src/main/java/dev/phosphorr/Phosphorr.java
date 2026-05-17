package dev.phosphorr;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Shared mod metadata accessible to both client and (potential) server entrypoints.
 */
public final class Phosphorr {
    public static final String MOD_ID = "phosphorr";
    public static final String DISPLAY = "Phosphorr";
    public static final Logger LOG = LoggerFactory.getLogger(DISPLAY);

    private Phosphorr() {}
}
