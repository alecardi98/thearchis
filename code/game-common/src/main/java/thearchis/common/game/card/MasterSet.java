package thearchis.common.game.card;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import thearchis.common.game.hero.HeroName;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MasterSet {

	private static final Logger logger = LogManager.getLogger("[" + MasterSet.class.getSimpleName() + "]");

	private static MasterSet instance;

	private final Map<CardSet, List<Card>> cardsBySet;
	private volatile boolean loaded;

	private MasterSet() {
		cardsBySet = new EnumMap<>(CardSet.class);
		loaded = false;
	}

	public static synchronized MasterSet getInstance() {
		if (instance == null) {
			instance = new MasterSet();
			instance.loadAllSetsFromJson();
		}
		return instance;
	}

	public void loadAllSetsFromJson() {
		if (loaded) {
			return;
		}
		synchronized (this) {
			if (loaded) {
				return;
			}
			EnumMap<CardSet, List<Card>> loadedSets = new EnumMap<>(CardSet.class);
			int totalCards = 0;
			for (CardSet set : CardSet.values()) {
				String filePath = "/cards/" + set.name() + ".json";
				List<Card> setCards = loadCardsFromFile(set, filePath, loadedSets);
				loadedSets.put(set, Collections.unmodifiableList(setCards));
				totalCards += setCards.size();
			}
			cardsBySet.clear();
			cardsBySet.putAll(loadedSets);
			loaded = true;
			logger.info(
					"loadAllSetsFromJson : " + this.getClass().getSimpleName()
							+ " caricato con successo ({} carte totali da {} set).",
					totalCards, CardSet.values().length);
		}
	}

	private List<Card> loadCardsFromFile(CardSet set, String filePath, Map<CardSet, List<Card>> targetSets) {
		List<Card> setCards = new ArrayList<>();

		try (InputStream inputStream = getClass().getResourceAsStream(filePath)) {
			if (inputStream == null) {
				logger.fatal("loadCardsFromFile : Impossibile trovare il file delle carte {}.", filePath);
				throw new RuntimeException("File " + filePath + " non trovato.");
			}

			try (Reader reader = new InputStreamReader(inputStream, StandardCharsets.UTF_8)) {
				JsonElement rootElement = JsonParser.parseReader(reader);
				if (rootElement == null || !rootElement.isJsonArray()) {
					throw new IllegalArgumentException("Il file " + filePath + " deve contenere un array JSON.");
				}
				JsonArray jsonArray = rootElement.getAsJsonArray();

				for (JsonElement element : jsonArray) {
					JsonObject obj = element.getAsJsonObject();

					int id = (obj.has("id") && !obj.get("id").isJsonNull() && obj.get("id").isJsonPrimitive())
							? obj.get("id").getAsInt()
							: -1;

					try {
						String name = obj.has("name") && !obj.get("name").isJsonNull() ? obj.get("name").getAsString()
								: null;
						int manaCost = obj.has("manaCost") && !obj.get("manaCost").isJsonNull()
								? obj.get("manaCost").getAsInt()
								: -1;
						CardType type = obj.has("type") && !obj.get("type").isJsonNull()
								? CardType.valueOf(obj.get("type").getAsString())
								: null;
						CardRarity rarity = obj.has("rarity") && !obj.get("rarity").isJsonNull()
								? CardRarity.valueOf(obj.get("rarity").getAsString())
								: null;
						HeroName hero = obj.has("hero") && !obj.get("hero").isJsonNull()
								? HeroName.valueOf(obj.get("hero").getAsString())
								: null;
						String description = obj.has("description") && !obj.get("description").isJsonNull()
								? obj.get("description").getAsString()
								: "";

						Boolean constrained = null;
						if (obj.has("constrained") && obj.get("constrained").isJsonPrimitive()
								&& obj.get("constrained").getAsJsonPrimitive().isBoolean()) {
							constrained = obj.get("constrained").getAsBoolean();
						}

						if (type == null) {
							throw new IllegalArgumentException("Tipo carta non valido o mancante.");
						}

						Card card = null;
						switch (type) {
						case CREATURE:
							CreatureSubtype subtype = obj.has("subtype") && !obj.get("subtype").isJsonNull()
									? CreatureSubtype.valueOf(obj.get("subtype").getAsString())
									: null;
							int atk = obj.has("atk") && !obj.get("atk").isJsonNull() ? obj.get("atk").getAsInt() : -1;
							int def = obj.has("def") && !obj.get("def").isJsonNull() ? obj.get("def").getAsInt() : -1;

							card = new Creature(id, name, manaCost, rarity, hero, set, description, constrained,
									subtype, atk, def);
							break;

						case SPELL:
							card = new Spell(id, name, manaCost, rarity, hero, set, description, constrained);
							break;

						default:
							throw new IllegalArgumentException("Tipo carta non supportato: " + type);
						}

						if (containsCardId(card.getId(), setCards, targetSets)) {
							throw new IllegalArgumentException("ID carta duplicato: #" + card.getId() + " .");
						}

						setCards.add(card);

					} catch (Exception e) {
						throw new IllegalArgumentException(
								"Errore nel parsing della carta #" + id + " (" + e.getMessage() + ")", e);
					}
				}
				logger.info("loadCardsFromFile : Set {} caricato con successo ({} carte).", set, setCards.size());
			}
		} catch (Exception e) {
			logger.fatal("loadCardsFromFile : Errore critico durante la lettura del file {} ({}).", filePath,
					e.getMessage(), e);
			throw new RuntimeException(
					"Impossibile caricare il catalogo carte da " + filePath + " (" + e.getMessage() + ").", e);
		}
		return setCards;
	}

	private boolean containsCardId(int id, List<Card> currentSetCards, Map<CardSet, List<Card>> targetSets) {
		for (List<Card> setCards : targetSets.values()) {
			for (Card card : setCards) {
				if (card.getId() == id) {
					return true;
				}
			}
		}
		for (Card c : currentSetCards) {
			if (c.getId() == id) {
				return true;
			}
		}
		return false;
	}

	public Card getCardById(int id) {
		for (List<Card> setCards : cardsBySet.values()) {
			for (Card card : setCards) {
				if (card.getId() == id) {
					return card;
				}
			}
		}
		return null;
	}

	public List<Card> getCardsBySet(CardSet set) {
		if (set == null) {
			return Collections.emptyList();
		}
		return cardsBySet.getOrDefault(set, Collections.emptyList());
	}

	public List<Card> getCardsByHero(HeroName hero) {
		List<Card> result = new ArrayList<>();
		if (hero != null) {
			for (Card card : getAllCards().values()) {
				if (card != null && card.getHero() == hero) {
					result.add(card);
				}
			}
		}
		return result;
	}

	public Map<Integer, Card> getAllCards() {
		Map<Integer, Card> allCards = new HashMap<>();
		for (List<Card> setCards : cardsBySet.values()) {
			for (Card card : setCards) {
				allCards.put(card.getId(), card);
			}
		}
		return Collections.unmodifiableMap(allCards);
	}

}