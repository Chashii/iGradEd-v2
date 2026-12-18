package com.igraded.web;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import jakarta.servlet.http.HttpServletRequest;

@Component
public class PublicUrl {

    private final String configured;

    public PublicUrl(@Value("${igraded.public-url:}") String configured) {
        this.configured = configured == null ? "" : configured.trim().replaceAll("/+$", "");
    }

    public String base(HttpServletRequest request) {
        if (!configured.isEmpty()) {
            return configured;
        }
        return ServletUriComponentsBuilder.fromContextPath(request).build().toUriString();
    }

    /** True when the address only works on this computer, so phones could not use the QR. */
    public static boolean isLocalOnly(String base) {
        String b = base.toLowerCase();
        return b.contains("://localhost") || b.contains("://127.") || b.contains("://[::1]");
    }
}
