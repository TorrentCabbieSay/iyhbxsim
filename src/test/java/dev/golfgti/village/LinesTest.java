package dev.golfgti.village;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LinesTest {
	private static JsonObject lang(String locale) throws IOException {
		try (InputStream in = LinesTest.class.getResourceAsStream("/assets/golfgti/lang/" + locale + ".json")) {
			assertTrue(in != null, "no lang file " + locale);
			return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
		}
	}

	@Test
	void aRegularIsGreetedWithHerOwnLinesWhateverHerMood() {
		for (int mood = Mood.BORED; mood <= Mood.DELIGHTED; mood++) {
			assertEquals("greet_regular", Lines.kind(Lines.Situation.GREET, mood, Familiarity.REGULAR));
		}
		assertEquals("greet", Lines.kind(Lines.Situation.GREET, Mood.CONTENT, Familiarity.FAMILIAR));
		assertEquals("greet_bored", Lines.kind(Lines.Situation.GREET, Mood.BORED, Familiarity.STRANGER));
	}

	@Test
	void aDelightedDancerThanksDifferently() {
		assertEquals("tip_happy", Lines.kind(Lines.Situation.TIP, Mood.DELIGHTED, Familiarity.STRANGER));
		assertEquals("tip", Lines.kind(Lines.Situation.TIP, Mood.CONTENT, Familiarity.STRANGER));
		assertEquals("tip", Lines.kind(Lines.Situation.TIP, Mood.BORED, Familiarity.REGULAR));
	}

	@Test
	void everySituationHasAKindThatHasLines() {
		Set<String> kinds = new HashSet<>(Lines.kinds());
		for (Lines.Situation situation : Lines.Situation.values()) {
			for (int mood = Mood.BORED; mood <= Mood.DELIGHTED; mood++) {
				for (int tier = Familiarity.STRANGER; tier <= Familiarity.REGULAR; tier++) {
					assertTrue(kinds.contains(Lines.kind(situation, mood, tier)), situation + " " + mood + " " + tier);
				}
			}
		}
	}

	@Test
	void theNextVariantIsNeverTheLastOne() {
		for (int last = -1; last < Lines.VARIANTS; last++) {
			Set<Integer> reached = new HashSet<>();
			for (int roll = 0; roll < Lines.VARIANTS - 1; roll++) {
				int next = Lines.next(last, roll);
				assertNotEquals(last, next);
				assertTrue(next >= 0 && next < Lines.VARIANTS);
				reached.add(next);
			}
			assertEquals(Lines.VARIANTS - 1, reached.size());
		}
	}

	@Test
	void personalitiesAreAtLeastThreeAndWrap() {
		assertTrue(Lines.PERSONALITIES.length >= 3);
		assertEquals(0, Lines.personality(Lines.PERSONALITIES.length));
		assertEquals(Lines.PERSONALITIES.length - 1, Lines.personality(-1));
	}

	@Test
	void everyLineIsTranslatedAndDiffersFromItsNeighbours() throws IOException {
		JsonObject en = lang("en_us");
		JsonObject ru = lang("ru_ru");
		Set<String> texts = new HashSet<>();
		for (String key : Lines.allKeys()) {
			assertTrue(en.has(key), "en_us lacks " + key);
			assertTrue(ru.has(key), "ru_ru lacks " + key);
			assertFalse(en.get(key).getAsString().isBlank());
			assertNotEquals(en.get(key).getAsString(), ru.get(key).getAsString(), key);
			assertTrue(texts.add(en.get(key).getAsString()), "duplicate line " + key);
			boolean named = key.contains(".greet_regular.");
			assertEquals(named, en.get(key).getAsString().contains("%s"), key);
			assertEquals(named, ru.get(key).getAsString().contains("%s"), key);
		}
		assertEquals(Lines.kinds().size() * Lines.PERSONALITIES.length * Lines.VARIANTS, Lines.allKeys().size());
	}
}
