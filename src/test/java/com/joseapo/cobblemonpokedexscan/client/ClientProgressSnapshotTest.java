package com.joseapo.cobblemonpokedexscan.client;

import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;
import com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import com.joseapo.cobblemonpokedexscan.network.ProgressSyncPayload;
import net.minecraft.util.Identifier;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ClientProgressSnapshotTest {
    @AfterEach
    void clearSnapshot() {
        ClientProgressSnapshot.clear();
    }

    @Test
    void scannedFormIsAddedOnlyToTemporaryGuiFormList() {
        PokedexEntry entry = new PokedexEntry(
                Identifier.of("cobblemon", "raichu"),
                Identifier.of("cobblemon", "raichu"),\n                new java.util.HashSet<>(), new java.util.HashSet<>(),\n                new java.util.ArrayList<>(), new java.util.ArrayList<>());
        PokedexForm normal = new PokedexForm();
        normal.setDisplayForm("Normal");
        normal.getUnlockForms().add("normal");
        PokedexForm alolan = new PokedexForm();
        alolan.setDisplayForm("Alolan");
        alolan.getUnlockForms().add("alolan");
        entry.getForms().addAll(List.of(normal, alolan));

        ClientProgressSnapshot.replace(ProgressSyncPayload.from(
                new PlayerPokedexProgress(
                        Set.of(new PokemonResearchKey("cobblemon:raichu", "alolan")),
                        Set.of())));

        List<PokedexForm> nativeForms = List.of(normal);
        List<PokedexForm> visibleForms = ClientProgressSnapshot.includeScannedForms(entry, nativeForms);

        assertEquals(List.of(normal, alolan), visibleForms);
        assertEquals(List.of(normal), nativeForms, "The native form list must remain unchanged.");
    }

    @Test
    void unknownFormIsNotAddedToGuiFormList() {
        PokedexEntry entry = new PokedexEntry(
                Identifier.of("cobblemon", "raichu"),
                Identifier.of("cobblemon", "raichu"),\n                new java.util.HashSet<>(), new java.util.HashSet<>(),\n                new java.util.ArrayList<>(), new java.util.ArrayList<>());
        PokedexForm alolan = new PokedexForm();
        alolan.setDisplayForm("Alolan");
        alolan.getUnlockForms().add("alolan");
        entry.getForms().add(alolan);

        ClientProgressSnapshot.replace(ProgressSyncPayload.from(PlayerPokedexProgress.empty()));

        assertTrue(ClientProgressSnapshot.includeScannedForms(entry, List.of()).isEmpty());
    }
}
