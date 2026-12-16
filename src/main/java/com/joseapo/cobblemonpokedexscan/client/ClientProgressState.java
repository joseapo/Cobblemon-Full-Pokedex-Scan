package com.joseapo.cobblemonpokedexscan.client;

import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

/**
 * Minecraft-independent immutable view of one player's Pokédex research state.
 * Keeping this model free of game classes makes its lookup rules unit-testable.
 */
public final class ClientProgressState {
    private final Set<PokemonResearchKey> scanned;
    private final Set<PokemonResearchKey> caught;

    public ClientProgressState(Set<PokemonResearchKey> scanned, Set<PokemonResearchKey> caught) {
        this.scanned = Set.copyOf(Objects.requireNonNull(scanned, "scanned"));
        this.caught = Set.copyOf(Objects.requireNonNull(caught, "caught"));
    }

    public boolean isScanned(PokemonResearchKey key) {
        return scanned.contains(Objects.requireNonNull(key, "key"));
    }

    public boolean isCaught(PokemonResearchKey key) {
        return caught.contains(Objects.requireNonNull(key, "key"));
    }

    public boolean canReveal(PokemonResearchKey key) {
        return isScanned(key) || isCaught(key);
    }

    public boolean hasScannedSpecies(String speciesId) {
        return scanned.stream().anyMatch(key -> key.speciesId().equals(speciesId));
    }

    public boolean hasScannedForm(String speciesId, Collection<String> unlockForms) {
        return containsMatchingForm(scanned, speciesId, unlockForms);
    }

    public boolean hasCaughtForm(String speciesId, Collection<String> unlockForms) {
        return containsMatchingForm(caught, speciesId, unlockForms);
    }

    public Set<PokemonResearchKey> scannedEntries() {
        return scanned;
    }

    public Set<PokemonResearchKey> caughtEntries() {
        return caught;
    }

    private static boolean containsMatchingForm(
            Set<PokemonResearchKey> entries,
            String speciesId,
            Collection<String> unlockForms
    ) {
        Objects.requireNonNull(speciesId, "speciesId");
        Objects.requireNonNull(unlockForms, "unlockForms");
        return entries.stream().anyMatch(key ->
                key.speciesId().equals(speciesId)
                        && unlockForms.stream().anyMatch(form ->
                                form != null && form.equalsIgnoreCase(key.formId())));
    }
}
