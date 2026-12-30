package superhb.arcademod.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

class ClientVolumeTest {
	private static int volume (String number) {
		JsonObject config = JsonParser.parseString("{\"volume\":" + number + "}").getAsJsonObject();
		return JsonFiles.getInt(config, "volume", 0, 100, 100);
	}

	@Test
	void extremeVolumeDoesNotBreakStartupOrWrapAround () {
		assertEquals(100, volume("1e10000"));
		assertEquals(100, volume("2147483648"));
		assertEquals(0, volume("-2147483649"));
		assertEquals(70, volume("70"));
		assertEquals(89, volume("89.9"));
	}
}
