package io.github.frequin.sharedmaxhearts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.reflect.TypeToken;
import org.junit.jupiter.api.Test;

/** The Life Crystal has its texture, model, name and texts in en_us and fr_fr (issue #6). */
class LifeCrystalAssetsTest {

	private static final String ASSETS = "/assets/shared_max_hearts/";

	@Test
	void theItemDefinitionPointsToTheModelWhichPointsToTheTexture() throws IOException {
		JsonObject definition = json(ASSETS + "items/life_crystal.json");
		assertEquals("shared_max_hearts:item/life_crystal", definition.getAsJsonObject("model").get("model").getAsString());
		JsonObject model = json(ASSETS + "models/item/life_crystal.json");
		assertEquals("shared_max_hearts:item/life_crystal", model.getAsJsonObject("textures").get("layer0").getAsString());
	}

	@Test
	void theTextureIsA16x16Image() throws IOException {
		try (InputStream in = LifeCrystalAssetsTest.class.getResourceAsStream(ASSETS + "textures/item/life_crystal.png")) {
			assertNotNull(in, "texture missing");
			BufferedImage image = ImageIO.read(in);
			assertEquals(16, image.getWidth());
			assertEquals(16, image.getHeight());
		}
	}

	@Test
	void everyCrystalTextExistsInEnglishAndFrench() throws IOException {
		List<String> keys = List.of(
				"item.shared_max_hearts.life_crystal",
				LifeCrystalItem.TOOLTIP_KEY,
				LifeCrystalItem.USED_KEY,
				LifeCrystalItem.AT_CAP_KEY);
		for (String code : List.of("en_us", "fr_fr")) {
			Map<String, String> lang = lang(code);
			for (String key : keys) {
				String text = lang.get(key);
				assertTrue(text != null && !text.isBlank(), code + " has no text for " + key);
			}
		}
		assertEquals("Cristal de vie", lang("fr_fr").get("item.shared_max_hearts.life_crystal"));
		assertEquals("Maintenir clic droit : +1 Cœur max pour toute l'équipe", lang("fr_fr").get(LifeCrystalItem.TOOLTIP_KEY));
		assertEquals("Cœurs max déjà au plafond", lang("fr_fr").get(LifeCrystalItem.AT_CAP_KEY));
	}

	private static JsonObject json(String path) throws IOException {
		try (Reader reader = reader(path)) {
			return new Gson().fromJson(reader, JsonObject.class);
		}
	}

	private static Map<String, String> lang(String code) throws IOException {
		try (Reader reader = reader(ASSETS + "lang/" + code + ".json")) {
			return new Gson().fromJson(reader, new TypeToken<Map<String, String>>() { }.getType());
		}
	}

	private static Reader reader(String path) {
		InputStream in = LifeCrystalAssetsTest.class.getResourceAsStream(path);
		assertNotNull(in, path + " missing");
		return new InputStreamReader(in, StandardCharsets.UTF_8);
	}
}
