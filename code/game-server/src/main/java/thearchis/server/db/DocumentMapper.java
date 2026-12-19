package thearchis.server.db;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;

public class DocumentMapper {

	private static final Logger logger = LogManager.getLogger("[" + DocumentMapper.class.getSimpleName() + "]");

	public DocumentMapper() {
	}

	public User parseUserFromDocument(Document userDoc) {
		try {
			String nickname = userDoc.getString("nickname");
			if (nickname == null || nickname.isBlank()) {
				logger.error("parseuser : Documento corrotto ('nickname' mancante o vuoto).");
				return null;
			}

			Document collectionDoc = userDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : parseuser : Documento corrotto ('collection' mancante).", nickname);
				return null;
			}
			Collection collection = parseCollectionFromDocument(collectionDoc);
			if (collection == null) {
				logger.error("Utente {} : parseuser : Sotto-documento 'collection' corrotto.", nickname);
				return null;
			}

			List<Document> decksDocList = userDoc.getList("decks", Document.class);
			if (decksDocList == null) {
				logger.error("Utente {} : parseuser : Documento corrotto ('decks' mancante).", nickname);
				return null;
			}
			List<Deck> decks = parseDecksFromDocumentList(decksDocList);
			DeckList deckList = new DeckList(decks);

			int coins = userDoc.getInteger("coins", 0);
			int wins = userDoc.getInteger("wins", 0);
			int losses = userDoc.getInteger("losses", 0);

			User result = new User(nickname, coins, collection, deckList, wins, losses);
			return result;

		} catch (ClassCastException | IllegalArgumentException e) {
			logger.error("parseuser : Errore di parsing/tipo nel documento utente ({}).", e.getMessage());
			return null;
		}
	}

	public Collection parseCollectionFromDocument(Document collectionDoc) {
		try {
			Document cardsDoc = collectionDoc.get("cards", Document.class);
			if (cardsDoc == null) {
				logger.error("parseCollection : Sotto-documento 'collection' corrotto ('cards' mancante).");
				return null;
			}

			int dust = collectionDoc.getInteger("dust", 0);
			Collection collection = new Collection(new HashMap<>(), dust);

			for (Map.Entry<String, Object> entry : cardsDoc.entrySet()) {
				try {
					int cardId = Integer.parseInt(entry.getKey());
					int quantity = cardsDoc.getInteger(entry.getKey(), 0);
					for (int i = 0; i < quantity; i++) {
						collection.addCard(cardId);
					}
				} catch (NumberFormatException e) {
					logger.warn("parseCollection : Errore ID carta #{} non valido nella collezione.", entry.getKey());
				} catch (ClassCastException e) {
					logger.warn("parseCollection : Errore valore quantità {} per carta #{} non valido.",
							entry.getValue(), entry.getKey());
				}
			}
			return collection;

		} catch (ClassCastException e) {
			logger.error("parseCollection : Errore tipo non valido in 'collection' ({}).", e.getMessage());
			return null;
		}
	}

	public List<Deck> parseDecksFromDocumentList(List<Document> decksDocList) {
		List<Deck> decks = new ArrayList<>();

		if (decksDocList == null || decksDocList.isEmpty()) {
			return decks;
		}

		for (Document deckDoc : decksDocList) {
			if (deckDoc == null) {
				continue;
			}

			try {
				String heroStr = deckDoc.getString("hero");
				if (heroStr == null || heroStr.isBlank()) {
					logger.warn("parseDeck : Errore " + HeroName.class.getSimpleName() + " del mazzo non specificato.");
					continue;
				}

				HeroName hero = HeroName.valueOf(heroStr);
				Deck deck = new Deck(hero, new HashMap<>());

				Boolean battleDeckObj = deckDoc.get("battleDeck", Boolean.class);
				if (battleDeckObj != null) {
					deck.setBattleDeck(battleDeckObj);
				}

				Document cardsDoc = deckDoc.get("cards", Document.class);
				if (cardsDoc == null) {
					logger.warn("Mazzo {} : parseDeck : Errore mazzo vuoto.", heroStr);
					decks.add(deck);
					continue;
				}

				for (Map.Entry<String, Object> entry : cardsDoc.entrySet()) {
					try {
						int cardId = Integer.parseInt(entry.getKey());
						int quantity = cardsDoc.getInteger(entry.getKey(), 0);

						for (int i = 0; i < quantity; i++) {
							deck.addCard(cardId);
						}

					} catch (NumberFormatException e) {
						logger.warn("Mazzo {} : parseDeck : Errore ID carta #{} non valido.", heroStr, entry.getKey());
					} catch (ClassCastException e) {
						logger.warn("Mazzo {} : parseDeck : Errore quantità {} non valida per carta #{}.", heroStr,
								entry.getValue(), entry.getKey());
					}
				}
				decks.add(deck);

			} catch (IllegalArgumentException e) {
				logger.warn("parseDeck : Errore " + HeroName.class.getSimpleName() + " {} non valido.",
						deckDoc.getString("hero"));
			} catch (Exception e) {
				logger.error("parseDeck : Errore imprevisto durante il parsing di un mazzo ({}).", e.getMessage());
			}
		}
		return decks;
	}

	public Document toDocumentFromCollection(Collection collection) {
		if (collection == null) {
			return null;
		}

		Document cardsDoc = new Document();
		for (Map.Entry<Integer, Integer> entry : collection.getCards().entrySet()) {
			cardsDoc.append(String.valueOf(entry.getKey()), entry.getValue());
		}

		Document result = new Document().append("dust", collection.getDust()).append("cards", cardsDoc);
		return result;
	}

	public Document toDocumentFromDeck(Deck deck) {
		if (deck == null) {
			return null;
		}

		Document cardsDoc = new Document();
		for (Map.Entry<Integer, Integer> entry : deck.getCards().entrySet()) {
			cardsDoc.append(String.valueOf(entry.getKey()), entry.getValue());
		}

		Document result = new Document().append("hero", deck.getHero().name()).append("battleDeck", deck.isBattleDeck())
				.append("cards", cardsDoc);
		return result;
	}
}
