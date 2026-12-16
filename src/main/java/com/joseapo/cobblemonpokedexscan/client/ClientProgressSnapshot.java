package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import com.joseapo.cobblemonpokedexscan.network.ProgressSyncPayload;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexEntry;
import com.cobblemon.mod.common.api.pokedex.entry.PokedexForm;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Immutable client-side mirror of only the local player's server-authoritative progress. */
public final class ClientProgressSnapshot {
    private static volatile ClientProgressSnapshot current = empty();

    private final ClientProgressState state;

    private ClientProgressSnapshot(ClientProgressState state) {
        this.state = state;
    }

    public static ClientProgressSnapshot current() {
        return current;
    }

    public static void replace(ProgressSyncPayload payload) {
        current = new ClientProgressSnapshot(new ClientProgressState(
                toKeys(payload.scanned()), toKeys(payload.caught())));
    }

    public static void clear() {
        current = empty();
    }

    public boolean isScanned(PokemonResearchKey key) {
        return state.isScanned(key);
    }

    public boolean isCaught(PokemonResearchKey key) {
        return state.isCaught(key);
    }

    public boolean canReveal(PokemonResearchKey key) {
        return state.canReveal(key);
    }

    public boolean hasScannedSpecies(String speciesId) {
        return state.hasScannedSpecies(speciesId);
    }

    public boolean hasScannedForm(String speciesId, java.util.Collection<String> unlockForms) {
        return state.hasScannedForm(speciesId, unlockForms);
    }

    public boolean hasCaughtForm(String speciesId, java.util.Collection<String> unlockForms) {
        return state.hasCaughtForm(speciesId, unlockForms);
    }

    /**
     * Adds this player's researched forms (scanned or caught) to a temporary GUI view.
     * This never mutates Cobblemon's native Pokédex records.
     */
    public static List<PokedexForm> includeScannedForms(PokedexEntry entry, List<PokedexForm> nativeForms) {
        List<PokedexForm> visible = new ArrayList<>(nativeForms);
        String speciesId = entry.getSpeciesId().toString();
        for (PokedexForm form : entry.getForms()) {
            boolean researchedForm = current.hasScannedForm(speciesId, form.getUnlockForms())
                    || current.hasCaughtForm(speciesId, form.getUnlockForms());
            if (researchedForm && visible.stream().noneMatch(existing ->
                    existing.getDisplayForm().equalsIgnoreCase(form.getDisplayForm()))) {
                visible.add(form);
            }
        }
        return List.copyOf(visible);
    }

    public Set<PokemonResearchKey> scannedEntries() {
        return state.scannedEntries();
    }

    public Set<PokemonResearchKey> caughtEntries() {
        return state.caughtEntries();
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
        return new ClientProgressSnapshot(new ClientProgressState(Set.of(), Set.of()));
    }
}
