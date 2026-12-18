package com.igraded.web;

import org.springframework.http.CacheControl;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;

final class SvgResponse {

    private SvgResponse() {
    }

    static ResponseEntity<String> of(String svg) {
        return ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .contentType(MediaType.parseMediaType("image/svg+xml"))
                .body(svg);
    }
}
