package dev.golfgti.village;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * What one woman remembers of her guests: the emeralds each has left with her and when she last saw him. Only
 * so many are kept; the one she has not seen for longest is forgotten first, so what is saved stays small.
 */
public final class Regulars {
	public static final int MAX = 12;

	/** One guest: what he has left, and the game time he was last seen at. */
	public record Entry(UUID guest, int emeralds, long seen) {
	}

	private final Map<UUID, Entry> entries = new LinkedHashMap<>();

	public int emeralds(UUID guest) {
		Entry entry = this.entries.get(guest);
		return entry == null ? 0 : entry.emeralds();
	}

	public int tier(UUID guest) {
		return Familiarity.tier(emeralds(guest));
	}

	/** He has left her so many more emeralds, just now. */
	public void add(UUID guest, int emeralds, long now) {
		put(guest, (int) Math.min(Familiarity.CAP, (long) emeralds(guest) + Math.max(0, emeralds)), now);
	}

	/** She sees him again: he is remembered the longer for it, if she knows him at all. */
	public void seen(UUID guest, long now) {
		Entry entry = this.entries.get(guest);
		if (entry != null && now > entry.seen()) {
			put(guest, entry.emeralds(), now);
		}
	}

	/** As kept in a save, or after a visit. */
	public void put(UUID guest, int emeralds, long seen) {
		Entry old = this.entries.remove(guest);
		this.entries.put(guest, new Entry(guest, Math.min(Familiarity.CAP, Math.max(0, emeralds)), old == null ? seen : Math.max(seen, old.seen())));
		while (this.entries.size() > MAX) {
			Entry oldest = null;
			for (Entry entry : this.entries.values()) {
				if (oldest == null || entry.seen() < oldest.seen()) {
					oldest = entry;
				}
			}
			this.entries.remove(oldest.guest());
		}
	}

	public int size() {
		return this.entries.size();
	}

	public List<Entry> entries() {
		return new ArrayList<>(this.entries.values());
	}
}
