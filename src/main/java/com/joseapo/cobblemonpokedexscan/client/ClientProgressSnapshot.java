package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.network.ProgressSyncPayload;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;

import java.util.ArrayList;
import java.util.List;

import java.util.HashSet;
import java.util.Set;

/** Immutable client-side mirror of only the local player's server-authoritative progress. */
public final class ClientProgressSnapshot {
    private static volatile ClientProgressSnapshot current = empty();

    private final Set<PokemonResearchKey> scanned;
    private final Set<PokemonResearchKey> caught;

    private ClientProgressSnapshot(Set<PokemonResearchKey> scanned, Set<PokemonResearchKey> caught) {
        this.scanned = Set.copyOf(scanned);
        this.caught = Set.copyOf(caught);
    }

    public static ClientProgressSnapshot current() {
        return current;
    }

    public static void replace(ProgressSyncPayload payload) {
        Set<PokemonResearchKey> scanned = toKeys(payload.scanned());
        Set<PokemonResearchKey> caught = toKeys(payload.caught());
        current = new ClientProgressSnapshot(scanned, caught);
    }

    public static void clear() {
        current = empty();
    }

    public boolean isScanned(PokemonResearchKey key) {
        return scanned.contains(key);
    }

    public boolean isCaught(PokemonResearchKey key) {
        return caught.contains(key);
    }

    public boolean canReveal(PokemonResearchKey key) {
        return isScanned(key) || isCaught(key);
    }

    public boolean hasScannedSpecies(String speciesId) {
        return scanned.stream().anyMatch(key -> key.speciesId().equals(speciesId));
    }

    public boolean hasScannedForm(String speciesId, java.util.Collection<String> unlockForms) {
        return hasForm(scanned, speciesId, unlockForms);
    }

    public boolean hasCaughtForm(String speciesId, java.util.Collection<String> unlockForms) {
        return hasForm(caught, speciesId, unlockForms);
    }

    private static boolean hasForm(Set<PokemonResearchKey> entries, String speciesId,
                                   java.util.Collection<String> unlockForms) {
        return entries.stream().anyMatch(key -> key.speciesId().equals(speciesId)
                && unlockForms.stream().anyMatch(form -> key.formId().equalsIgnoreCase(form)));
    }

    /**
     * Adds only forms independently scanned by this player to a temporary GUI view.
     * The native manager and its records, counters and filters remain untouched.
     */
    public static List<PokedexForm> includeScannedForms(PokedexEntry entry, List<PokedexForm> nativeForms) {
        List<PokedexForm> visible = new ArrayList<>(nativeForms);
        String speciesId = entry.getSpeciesId().toString();
        for (PokedexForm form : entry.getForms()) {
            boolean scannedForm = current.hasScannedForm(speciesId, form.getUnlockForms());
            if (scannedForm && visible.stream().noneMatch(existing ->
                    existing.getDisplayForm().equalsIgnoreCase(form.getDisplayForm()))) {
                visible.add(form);
            }
        }
        return List.copyOf(visible);
    }

    public Set<PokemonResearchKey> scannedEntries() {
        return scanned;
    }

    public Set<PokemonResearchKey> caughtEntries() {
        return caught;
    }

    private static Set<PokemonResearchKey> toKeys(
            java.util.List<ProgressSyncPayload.ResearchEntry> entries) {
        Set<PokemonResearchKey> keys = new HashSet<>();
        for (ProgressSyncPayload.ResearchEntry entry : entries) {
            keys.add(new PokemonResearchKey(entry.speciesId(), entry.formId()));
        }
        return keys;
    }

    private static ClientProgressSnapshot empty() {
        return new ClientProgressSnapshot(Set.of(), Set.of());
    }
}
