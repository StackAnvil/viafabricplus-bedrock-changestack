/*
 * This file is part of ViaFabricPlus Bedrock - https://github.com/florianreuth/viafabricplus-bedrock
 * Copyright (C) 2023-2026 ViaVersion and contributors
 * SPDX-License-Identifier: GPL-3.0-or-later
 */

package com.viaversion.viafabricplus.bedrock.lan;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Date;
import java.util.Locale;
import java.util.UUID;
import net.raphimc.viabedrock.api.util.CryptUtil;
import net.raphimc.viabedrock.api.util.Fnv1;
import net.raphimc.viabedrock.protocol.storage.AuthData;

/** Creates ViaBedrock's self-signed login identity before NetherNet prepares its offer. */
public final class BedrockLanIdentity {

    private BedrockLanIdentity() {
    }

    public static AuthData create(final String username) {
        final Instant now = Instant.now();
        final KeyPair keyPair = CryptUtil.generateEcdsa384KeyPair();
        final String publicKey = Base64.getEncoder().encodeToString(keyPair.getPublic().getEncoded());
        final long rawXuid = Fnv1.fnv1_64(username.getBytes(StandardCharsets.UTF_8));
        final String xuid = String.valueOf(Math.abs(rawXuid));
        final UUID selfSignedId = UUID.nameUUIDFromBytes(("pocket-auth-1-xuid:" + xuid).getBytes(StandardCharsets.UTF_8));
        final String token = Jwts.builder()
            .signWith(keyPair.getPrivate(), Jwts.SIG.ES384)
            .header().add("x5u", publicKey).and()
            .claim(Claims.AUDIENCE, "api://auth-minecraft-services/multiplayer")
            .claim("cpk", publicKey)
            .claim("leguuid", selfSignedId)
            .claim("mid", Long.toHexString(rawXuid).toUpperCase(Locale.ROOT))
            .claim("nid", "")
            .claim("nname", "")
            .claim("pid", "")
            .claim("pname", "")
            .claim("xid", xuid)
            .claim("xname", username)
            .issuedAt(Date.from(now))
            .expiration(Date.from(now.plus(365, ChronoUnit.DAYS)))
            .compact();
        final AuthData authData = new AuthData(token, keyPair);
        authData.setSelfSignedId(selfSignedId);
        return authData;
    }

}
