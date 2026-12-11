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

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;

/** The death screen line, as read in our own lang files. */
class DeathScreenLineTest {

	@Test
	void aOneHeartLossInFrench() throws IOException {
		assertEquals("Cœurs max : 9 (−1)", inLang("fr_fr", new DeathScreenLine.LossPayload(new DeathLoss.Change(20, 18))));
	}

	@Test
	void aOneHeartLossInEnglish() throws IOException {
		assertEquals("Max Hearts: 9 (−1)", inLang("en_us", new DeathScreenLine.LossPayload(new DeathLoss.Change(20, 18))));
	}

	@Test
	void fractionalValuesShowOneDecimal() throws IOException {
		assertEquals("Cœurs max : 8,5 (−0,5)", inLang("fr_fr", new DeathScreenLine.LossPayload(new DeathLoss.Change(18, 17))));
		assertEquals("Max Hearts: 7 (−1.5)", inLang("en_us", new DeathScreenLine.LossPayload(new DeathLoss.Change(17, 14))));
	}

	@Test
	void noLineWithoutALossForThisDeath() {
		assertTrue(DeathScreenLine.text(null).isEmpty());
	}

	private static String inLang(String code, DeathScreenLine.LossPayload loss) throws IOException {
		return resolve(DeathScreenLine.text(loss).orElseThrow(), lang(code));
	}

	/** Our lang files only use {@code %s}: replace each in turn with the resolved argument. */
	private static String resolve(Object part, Map<String, String> lang) {
		if (!(part instanceof Component component)) {
			return String.valueOf(part);
		}
		if (!(component.getContents() instanceof TranslatableContents translatable)) {
			return component.getString();
		}
		String format = lang.get(translatable.getKey());
		assertTrue(format != null, "no text for " + translatable.getKey());
		StringBuilder out = new StringBuilder();
		int argument = 0;
		int from = 0;
		for (int at = format.indexOf("%s"); at >= 0; at = format.indexOf("%s", from)) {
			out.append(format, from, at).append(resolve(translatable.getArgs()[argument++], lang));
			from = at + 2;
		}
		return out.append(format.substring(from)).toString();
	}

	private static Map<String, String> lang(String code) throws IOException {
		String path = "/assets/shared_max_hearts/lang/" + code + ".json";
		try (Reader reader = new InputStreamReader(DeathScreenLineTest.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() { }.getType());
		}
	}
}
