package com.joseapo.cobblemonpokedexscan.network;

import com.joseapo.cobblemonpokedexscan.data.PlayerPokedexProgress;
import com.joseapo.cobblemonpokedexscan.data.PokemonResearchKey;
import net.minecraft.network.RegistryByteBuf;
import net.minecraft.network.codec.PacketCodec;
import net.minecraft.network.codec.PacketCodecs;
import net.minecraft.network.packet.CustomPayload;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Complete owner-only progress snapshot sent from the logical server to its player.
 * The packet contains stable species/form IDs only; translated names never cross the wire.
 */
public record ProgressSyncPayload(List<ResearchEntry> scanned, List<ResearchEntry> caught)
        implements CustomPayload {
    public static final Id<ProgressSyncPayload> ID =
            new Id<>(Identifier.of("cobblemon_full_pokedex_scan", "progress_sync"));

    private static final int MAX_ENTRIES_PER_STATE = 4096;
    private static final PacketCodec<RegistryByteBuf, ResearchEntry> ENTRY_CODEC = PacketCodec.tuple(
            PacketCodecs.string(512), ResearchEntry::speciesId,
            PacketCodecs.string(128), ResearchEntry::formId,
            ResearchEntry::new
    );
    private static final PacketCodec<RegistryByteBuf, List<ResearchEntry>> ENTRIES_CODEC =
            PacketCodecs.collection(ArrayList::new, ENTRY_CODEC, MAX_ENTRIES_PER_STATE);
    public static final PacketCodec<RegistryByteBuf, ProgressSyncPayload> CODEC = PacketCodec.tuple(
            ENTRIES_CODEC, ProgressSyncPayload::scanned,
            ENTRIES_CODEC, ProgressSyncPayload::caught,
            ProgressSyncPayload::new
    );

    public ProgressSyncPayload {
        scanned = List.copyOf(scanned);
        caught = List.copyOf(caught);
        if (scanned.size() > MAX_ENTRIES_PER_STATE || caught.size() > MAX_ENTRIES_PER_STATE) {
            throw new IllegalArgumentException("Progress snapshot exceeds the supported entry limit.");
        }
    }

    public static ProgressSyncPayload from(PlayerPokedexProgress progress) {
        return new ProgressSyncPayload(toEntries(progress.scannedEntries()), toEntries(progress.caughtEntries()));
    }

    private static List<ResearchEntry> toEntries(Set<PokemonResearchKey> keys) {
        return keys.stream()
                .map(key -> new ResearchEntry(key.speciesId(), key.formId()))
                .sorted((left, right) -> {
                    int speciesOrder = left.speciesId().compareTo(right.speciesId());
                    return speciesOrder != 0 ? speciesOrder : left.formId().compareTo(right.formId());
                })
                .toList();
    }

    @Override
    public Id<? extends CustomPayload> getId() {
        return ID;
    }

    public record ResearchEntry(String speciesId, String formId) {
        public ResearchEntry {
            if (speciesId == null || speciesId.isBlank() || speciesId.length() > 512
                    || formId == null || formId.isBlank() || formId.length() > 128) {
                throw new IllegalArgumentException("Invalid species/form entry in progress snapshot.");
            }
        }
    }
}
