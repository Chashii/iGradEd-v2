package com.igraded.attendance;

import java.nio.charset.StandardCharsets;
import java.security.InvalidKeyException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;


public final class AttendanceToken {

    public static final int WINDOW_SECONDS = 20;

    private AttendanceToken() {
    }

    public static String current(String secret, Instant now) {
        return forWindow(secret, window(now));
    }

    public static boolean isValid(String secret, String token, Instant now) {
        if (secret == null || token == null || token.isEmpty()) {
            return false;
        }
        long w = window(now);
        byte[] given = token.getBytes(StandardCharsets.UTF_8);
        boolean a = MessageDigest.isEqual(given, forWindow(secret, w).getBytes(StandardCharsets.UTF_8));
        boolean b = MessageDigest.isEqual(given, forWindow(secret, w - 1).getBytes(StandardCharsets.UTF_8));
        return a | b;
    }

    public static int secondsLeft(Instant now) {
        return WINDOW_SECONDS - (int) (now.getEpochSecond() % WINDOW_SECONDS);
    }

    static long window(Instant now) {
        return now.getEpochSecond() / WINDOW_SECONDS;
    }

    static String forWindow(String secret, long window) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256"));
            byte[] sig = mac.doFinal(("attendance:" + window).getBytes(StandardCharsets.UTF_8));
            return Base64.getUrlEncoder().withoutPadding().encodeToString(sig).substring(0, 16);
        } catch (NoSuchAlgorithmException | InvalidKeyException e) {
            throw new IllegalStateException("HmacSHA256 is not available", e);
        }
    }
}
