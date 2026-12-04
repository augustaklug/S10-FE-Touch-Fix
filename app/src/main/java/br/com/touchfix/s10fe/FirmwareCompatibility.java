package br.com.touchfix.s10fe;

/** Exact allowlist; CSC alone does not identify a compatible Binder implementation. */
final class FirmwareCompatibility {
    private FirmwareCompatibility() {}

    static boolean isSupported(String model, String incremental) {
        return "SM-X520".equalsIgnoreCase(model)
                && ("X520ZCSBCZK2".equals(incremental)
                    || "X520XXSBDZK3".equals(incremental));
    }
}
