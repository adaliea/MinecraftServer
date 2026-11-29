package dev.dacubeking.smartpickup;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * One player's settings, saved with the player.
 *
 * @param added   junk entries on top of the server's default list
 * @param removed item ids the player took off the junk list (wins over defaults and tags)
 */
public record PlayerSettings(boolean enabled, boolean hints, List<String> added, List<String> removed) {
    public static final Codec<PlayerSettings> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.fieldOf("enabled").forGetter(PlayerSettings::enabled),
            Codec.BOOL.optionalFieldOf("hints", true).forGetter(PlayerSettings::hints),
            Codec.STRING.listOf().optionalFieldOf("added", List.of()).forGetter(PlayerSettings::added),
            Codec.STRING.listOf().optionalFieldOf("removed", List.of()).forGetter(PlayerSettings::removed)
    ).apply(i, PlayerSettings::new));

    public PlayerSettings withEnabled(boolean v) { return new PlayerSettings(v, hints, added, removed); }

    public PlayerSettings withHints(boolean v) { return new PlayerSettings(enabled, v, added, removed); }

    public PlayerSettings withLists(Set<String> added, Set<String> removed) {
        return new PlayerSettings(enabled, hints, List.copyOf(added), List.copyOf(removed));
    }

    public Set<String> addedSet() { return new LinkedHashSet<>(added); }

    public Set<String> removedSet() { return new LinkedHashSet<>(removed); }
}
