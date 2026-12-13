package com.soa.course_service.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.util.UriUtils;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.HexFormat;

@Component
public class MediaLinks {
    private final SecretKeySpec key;

    public MediaLinks(@Value("${INTERNAL_SECRET}") String secret) {
        key = new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), "HmacSHA256");
    }

    // Keep the segment names relative to their signed playlist directory for native HLS clients.
    public String sign(String path) {
        if (path == null) return null;
        String[] parts = path.split("/", -1);
        if (parts.length == 4 && parts[1].equals("hls") && validName(parts[2]) && validName(parts[3])) {
            return prefix("hls", parts[2]) + "/" + UriUtils.encodePathSegment(parts[3], StandardCharsets.UTF_8);
        }
        if (parts.length == 3 && parts[1].equals("exercises") && validName(parts[2])) {
            return prefix("exercises", parts[2]);
        }
        return path;
    }

    private String prefix(String kind, String asset) {
        long expires = Instant.now().plusSeconds(3 * 3600).getEpochSecond();
        return "/" + kind + "/" + expires + "/" + mac(kind, asset, expires) + "/"
                + UriUtils.encodePathSegment(asset, StandardCharsets.UTF_8);
    }

    public boolean permits(String kind, String asset, long expires, String proof) {
        return validName(asset) && expires > Instant.now().getEpochSecond()
                && MessageDigest.isEqual(mac(kind, asset, expires).getBytes(StandardCharsets.US_ASCII),
                                         proof.getBytes(StandardCharsets.US_ASCII));
    }

    public boolean validName(String name) {
        return !name.isBlank() && !name.equals(".") && !name.equals("..")
                && !name.contains("/") && !name.contains("\\") && name.chars().noneMatch(Character::isISOControl);
    }

    private String mac(String kind, String asset, long expires) {
        try {
            Mac hmac = Mac.getInstance("HmacSHA256");
            hmac.init(key);
            String scope = kind + "/" + asset + "\n" + expires;
            return HexFormat.of().formatHex(hmac.doFinal(scope.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Không thể ký đường dẫn media", e);
        }
    }
}
