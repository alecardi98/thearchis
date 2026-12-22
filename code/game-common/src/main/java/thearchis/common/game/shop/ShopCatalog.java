package thearchis.common.game.shop;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import thearchis.common.game.card.CardSet;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public class ShopCatalog {

	private static final Logger logger = LogManager.getLogger("[" + ShopCatalog.class.getSimpleName() + "]");

	private static final String SHOP_PACKS_FILE_PATH = "/packs/PACKS.json";

	private static ShopCatalog instance;

	private final Map<CardSet, Pack> packsMap;
	private volatile boolean loaded;

	private ShopCatalog() {
		packsMap = new EnumMap<>(CardSet.class);
		loaded = false;
	}

	public static synchronized ShopCatalog getInstance() {
		if (instance == null) {
			instance = new ShopCatalog();
			instance.loadPacksFromJson();
		}
		return instance;
	}

	public void loadPacksFromJson() {
		if (loaded) {
			return;
		}
		synchronized (this) {
			if (loaded) {
				return;
			}

			EnumMap<CardSet, Pack> loadedPacks = new EnumMap<>(CardSet.class);

			try (InputStream inputStream = getClass().getResourceAsStream(SHOP_PACKS_FILE_PATH)) {
				if (inputStream == null) {
					logger.fatal("loadPacksFromJson : Impossibile trovare il file {}.", SHOP_PACKS_FILE_PATH);
					throw new RuntimeException("File " + SHOP_PACKS_FILE_PATH + " non trovato.");
				}

				try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
					JsonElement rootElement = JsonParser.parseReader(reader);
					if (rootElement == null || !rootElement.isJsonArray()) {
						throw new IllegalArgumentException(
								"Il file " + SHOP_PACKS_FILE_PATH + " deve contenere un array JSON.");
					}
					JsonArray jsonArray = rootElement.getAsJsonArray();

					for (JsonElement element : jsonArray) {
						if (element == null || !element.isJsonObject()) {
							throw new IllegalArgumentException(
									"Elemento JSON non valido nel file " + SHOP_PACKS_FILE_PATH + ".");
						}
						JsonObject obj = element.getAsJsonObject();
						CardSet cardSet = null;

						try {
							cardSet = (obj.has("cardSet") && !obj.get("cardSet").isJsonNull())
									? CardSet.valueOf(obj.get("cardSet").getAsString())
									: null;
							if (cardSet == null) {
								throw new IllegalArgumentException("CardSet mancante o non valido.");
							}

							String name = (obj.has("name") && !obj.get("name").isJsonNull())
									? obj.get("name").getAsString()
									: "";
							String description = (obj.has("description") && !obj.get("description").isJsonNull())
									? obj.get("description").getAsString()
									: "";
							int cost = (obj.has("cost") && !obj.get("cost").isJsonNull()) ? obj.get("cost").getAsInt()
									: -1;

							if (loadedPacks.containsKey(cardSet)) {
								throw new IllegalArgumentException("Pacchetto duplicato per set " + cardSet + ".");
							}

							Pack pack = new Pack(cardSet, name, description, cost);
							loadedPacks.put(cardSet, pack);

						} catch (Exception e) {
							throw new IllegalArgumentException("Errore nel parsing del pacchetto per set " + cardSet
									+ " nel file " + SHOP_PACKS_FILE_PATH + ": " + e.getMessage(), e);
						}
					}

					validateBuyablePacks(loadedPacks);

					packsMap.clear();
					packsMap.putAll(loadedPacks);
					loaded = true;

					logger.info("loadPacksFromJson : " + this.getClass().getSimpleName()
							+ " caricato con successo ({} pacchetti).", packsMap.size());
				}
			} catch (Exception e) {
				logger.fatal("loadPacksFromJson : Errore critico durante il caricamento dello shop ({}).",
						e.getMessage(), e);
				throw new RuntimeException("Impossibile caricare il catalogo dello shop (" + e.getMessage() + ").", e);
			}
		}
	}

	private void validateBuyablePacks(Map<CardSet, Pack> candidatePacks) {
		int count = 0;
		for (Pack pack : candidatePacks.values()) {
			if (pack != null && pack.getSet() != null && pack.getSet().isSetBuyable()) {
				count++;
			}
		}
		if (count == 0) {
			throw new IllegalStateException("Nessun pacchetto acquistabile presente in ShopCatalog.");
		}
	}

	public Pack getPackBySet(CardSet cardSet) {
		if (cardSet == null) {
			return null;
		}
		Pack template = packsMap.get(cardSet);
		if (template == null) {
			return null;
		}
		return new Pack(template.getSet(), template.getName(), template.getDescription(), template.getCost());
	}

	public int getNumberOfBuyablePacks() {
		int count = 0;
		for (Pack pack : packsMap.values()) {
			if (pack != null && pack.getSet() != null && pack.getSet().isSetBuyable()) {
				count++;
			}
		}
		return count;
	}

	public List<Pack> getAvailablePacks() {
		return Collections.unmodifiableList(new ArrayList<>(packsMap.values()));
	}
}