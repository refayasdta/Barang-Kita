package com.barangkita.barang_kita.security;

public class ShippingRateLimitException extends RuntimeException {

    private final String code;
    private final long retryAfterSeconds;

    public ShippingRateLimitException(String code, String message, long retryAfterSeconds) {
        super(message);
        this.code = code;
        this.retryAfterSeconds = Math.max(1L, retryAfterSeconds);
    }

    public String getCode() {
        return code;
    }

    public long getRetryAfterSeconds() {
        return retryAfterSeconds;
    }
}
