package superhb.arcademod.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class UpdateCheckerTest {
	@Test
	void comparesNumbersInsteadOfText () {
		assertTrue(UpdateChecker.isNewer("3.0.10", "3.0.9"));
		assertTrue(UpdateChecker.isNewer("3.1", "3.0.9"));
		assertTrue(UpdateChecker.isNewer("4", "3.9.9"));
		assertFalse(UpdateChecker.isNewer("3.0.0", "3"));
		assertTrue(UpdateChecker.isNewer("10.0.0", "9.9.9"));
		assertFalse(UpdateChecker.isNewer("2.9.9", "3.0.0"));
		assertFalse(UpdateChecker.isNewer("3.0.0", "3.0.0"));
	}

	@Test
	void ignoresSuffixesAndGarbage () {
		assertFalse(UpdateChecker.isNewer("3.0.0+1.21.4", "3.0.0"));
		assertTrue(UpdateChecker.isNewer("3.0.1-beta", "3.0.0"));
		assertTrue(UpdateChecker.isNewer("3.1.0-rc.1+build.2", "3.0.0"));
		assertTrue(UpdateChecker.isNewer("3.1+build.2", "3.0.9-beta"));
		assertFalse(UpdateChecker.isNewer("soon", "3.0.0"));
		assertFalse(UpdateChecker.isNewer("99999999999.0.0", "3.0.0"));
	}

	@Test
	void malformedPromosDoNotAnnounceAnUpdate () {
		assertFalse(UpdateChecker.isNewer("3..1", "3.0.0"));
		assertFalse(UpdateChecker.isNewer("4.2oops", "3.0.0"));
		assertFalse(UpdateChecker.isNewer("4." + "1".repeat(1000), "3.0.0"));
		assertFalse(UpdateChecker.isNewer("4.0.0-" + "x".repeat(1000), "3.0.0"));
		assertFalse(UpdateChecker.isNewer("4.0.0.1", "3.0.0"));
		assertFalse(UpdateChecker.isNewer("4.0.0", "3..1"));
		assertNull(UpdateChecker.findLatest(JsonParser.parseString("{\"promos\":[]}").getAsJsonObject(), "1.21.4"));
		for (String value : new String[] {"42", "[\"5.0.0\"]", "null", "true", "{}"}) {
			JsonObject updates = JsonParser.parseString("{\"promos\":{\"1.21.4-latest\":" + value + "}}").getAsJsonObject();
			assertNull(UpdateChecker.findLatest(updates, "1.21.4"));
		}
	}

	@Test
	void findsOnlyTheVersionForTheRunningGame () {
		JsonObject updates = JsonParser.parseString("{\"promos\": {\"1.12.2-latest\": \"2.2.0\", \"1.21.4-latest\": \"3.0.1\"}}").getAsJsonObject();
		assertEquals("3.0.1", UpdateChecker.findLatest(updates, "1.21.4"));
		assertNull(UpdateChecker.findLatest(updates, "1.21.5"));
		assertNull(UpdateChecker.findLatest(new JsonObject(), "1.21.4"));
	}
}
