package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;

import java.util.Collection;
import java.util.Set;

/** Minecraft-independent immutable view of one player's research states. */
public final class ClientProgressState {
    private final Set<PokemonResearchKey> scanned;
    private final Set<PokemonResearchKey> caught;

    public ClientProgressState(Set<PokemonResearchKey> scanned, Set<PokemonResearchKey> caught) {
        this.scanned = Set.copyOf(scanned);
        this.caught = Set.copyOf(caught);
    }

    public boolean hasScannedSpecies(String speciesId) {
        return scanned.stream().anyMatch(key -> key.speciesId().equals(speciesId));
    }

    public boolean hasScannedForm(String speciesId, Collection<String> unlockForms) {
        return hasForm(scanned, speciesId, unlockForms);
    }

    public boolean hasCaughtForm(String speciesId, Collection<String> unlockForms) {
        return hasForm(caught, speciesId, unlockForms);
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

    public Set<PokemonResearchKey> scannedEntries() {
        return scanned;
    }

    public Set<PokemonResearchKey> caughtEntries() {
        return caught;
    }

    private static boolean hasForm(Set<PokemonResearchKey> entries, String speciesId,
                                   Collection<String> unlockForms) {
        return entries.stream().anyMatch(key -> key.speciesId().equals(speciesId)
                && unlockForms.stream().anyMatch(form -> key.formId().equalsIgnoreCase(form)));
    }
}
