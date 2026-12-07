package com.kalos.backend.util;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;

/** Décodage d'un corps application/x-www-form-urlencoded (clés conservées telles quelles, ex. "data[invoice][token]"). */
public final class FormBodyParser {

    private FormBodyParser() {
    }

    public static Map<String, String> parse(String rawBody) {
        Map<String, String> result = new LinkedHashMap<>();
        if (rawBody == null || rawBody.isBlank()) {
            return result;
        }
        for (String pair : rawBody.split("&")) {
            int idx = pair.indexOf('=');
            if (idx < 0) {
                continue;
            }
            result.put(URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8),
                    URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8));
        }
        return result;
    }
}