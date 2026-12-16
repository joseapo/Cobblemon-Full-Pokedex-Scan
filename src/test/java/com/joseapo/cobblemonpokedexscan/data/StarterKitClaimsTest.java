package com.joseapo.cobblemonpokedexscan.data;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

class StarterKitClaimsTest {
    @TempDir Path root;

    @Test
    void samePlayerCanOnlyClaimOnceEvenAfterRestart() throws Exception {
        UUID player = UUID.randomUUID();
        StarterKitClaims claims = new StarterKitClaims(root);
        assertFalse(claims.isClaimed(player));
        assertTrue(claims.claim(player));
        assertFalse(claims.claim(player));
        StarterKitClaims restarted = new StarterKitClaims(root);
        assertTrue(restarted.isClaimed(player));
        assertFalse(restarted.claim(player));
    }

    @Test
    void claimsAreIndependentForPlayersAndWorlds() throws Exception {
        UUID one = UUID.randomUUID();
        UUID two = UUID.randomUUID();
        StarterKitClaims first = new StarterKitClaims(root.resolve("world-one"));
        StarterKitClaims second = new StarterKitClaims(root.resolve("world-two"));
        assertTrue(first.claim(one));
        assertFalse(first.isClaimed(two));
        assertTrue(first.claim(two));
        assertTrue(second.claim(one));
        assertFalse(second.isClaimed(two));
    }
}
