package io.github.frequin.sharedmaxhearts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.Map;

import com.google.gson.Gson;
import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;

/** The refusal message exists in English and French, and the English text is what clients without the mod see. */
class ClientModCheckLangTest {

	private static final String KEY = "shared_max_hearts.disconnect.missing_mod";

	@Test
	void englishTextMatchesTheFallbackShownToClientsWithoutTheMod() throws IOException {
		assertEquals(ClientModCheck.MISSING_MOD_FALLBACK, lang("en_us").get(KEY));
	}

	@Test
	void frenchTextExists() throws IOException {
		String french = lang("fr_fr").get(KEY);
		assertTrue(french != null && !french.isBlank(), "fr_fr has no text for " + KEY);
	}

	private static Map<String, String> lang(String code) throws IOException {
		String path = "/assets/shared_max_hearts/lang/" + code + ".json";
		try (Reader reader = new InputStreamReader(ClientModCheckLangTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() { }.getType());
		}
	}

}
