package thearchis.server.db;

import java.util.ArrayList;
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

	public User fromDocToUser(Document userDoc) {
		if (userDoc == null) {
			logger.error("fromDocToUser : Documento utente null.");
			return null;
		}
		try {
			String nickname = userDoc.getString("nickname");
			if (nickname == null || nickname.isBlank()) {
				logger.error("fromDocToUser : Documento corrotto ('nickname' mancante o vuoto).");
				return null;
			}

			Document collectionDoc = userDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : fromDocToUser : Documento corrotto ('collection' mancante).", nickname);
				return null;
			}
			Collection collection = fromDocToCollection(collectionDoc);
			if (collection == null) {
				logger.error("Utente {} : fromDocToUser : Sotto-documento 'collection' corrotto.", nickname);
				return null;
			}

			List<Document> deckListDoc = userDoc.getList("deckList", Document.class);
			if (deckListDoc == null) {
				logger.error("Utente {} : fromDocToUser : Documento corrotto ('deckList' mancante).", nickname);
				return null;
			}
			DeckList deckList = fromDocToDeckList(deckListDoc);
			if (deckList == null) {
				logger.error("Utente {} : fromDocToUser : Sotto-documento 'deckList' corrotto.", nickname);
				return null;
			}

			int coins = userDoc.getInteger("coins", 0);
			int wins = userDoc.getInteger("wins", 0);
			int losses = userDoc.getInteger("losses", 0);

			return new User(nickname, coins, collection, deckList, wins, losses);

		} catch (ClassCastException | IllegalArgumentException e) {
			logger.error("fromDocToUser : Errore di parsing/tipo nel documento utente ({}).", e.getMessage());
			return null;
		}
	}

	public Collection fromDocToCollection(Document collectionDoc) {
		if (collectionDoc == null) {
			logger.error("fromDocToCollection : Documento collection null.");
			return null;
		}
		try {
			int dust = collectionDoc.getInteger("dust", 0);

			Collection collection = new Collection(dust);

			Document cardsDoc = collectionDoc.get("cards", Document.class);
			if (cardsDoc == null) {
				logger.error("fromDocToCollection : Sotto-documento 'collection' corrotto ('cards' mancante).");
				return null;
			}
			for (Map.Entry<String, Object> entry : cardsDoc.entrySet()) {
				try {
					int cardId = Integer.parseInt(entry.getKey());
					int quantity = cardsDoc.getInteger(entry.getKey(), 0);
					for (int i = 0; i < quantity; i++) {
						collection.addCard(cardId);
					}
				} catch (NumberFormatException e) {
					logger.warn("fromDocToCollection : Errore ID carta #{} non valido nella collezione.",
							entry.getKey());
				} catch (ClassCastException e) {
					logger.warn("fromDocToCollection : Errore valore quantità {} per carta #{} non valido.",
							entry.getValue(), entry.getKey());
				}
			}
			return collection;

		} catch (ClassCastException e) {
			logger.error("fromDocToCollection : Errore tipo non valido in 'collection' ({}).", e.getMessage());
			return null;
		}
	}

	public DeckList fromDocToDeckList(List<Document> deckListDoc) {
		if (deckListDoc == null) {
			logger.error("fromDocToDeckList : Documento deckList null.");
			return null;
		}

		DeckList deckList = new DeckList();
		if (deckListDoc.isEmpty()) {
			return deckList;
		}

		for (Document deckDoc : deckListDoc) {
			if (deckDoc == null) {
				logger.warn("fromDocToDeckList : Elemento Deck null nella DeckList.");
				continue;
			}

			try {
				String heroStr = deckDoc.getString("hero");
				if (heroStr == null || heroStr.isBlank()) {
					logger.warn("fromDocToDeckList : Errore " + HeroName.class.getSimpleName()
							+ " del mazzo non specificato.");
					continue;
				}
				HeroName hero = HeroName.valueOf(heroStr);

				Deck deck = new Deck(hero);

				Object battleDeckRaw = deckDoc.get("battleDeck");
				if (battleDeckRaw instanceof Boolean battleDeckBool) {
					deck.setBattleDeck(battleDeckBool);
				} else if (battleDeckRaw != null) {
					logger.warn("Mazzo {} : fromDocToDeckList : Valore battleDeck non valido ({}).", heroStr,
							battleDeckRaw);
				}

				Document cardsDoc = deckDoc.get("cards", Document.class);
				if (cardsDoc == null) {
					logger.warn("Mazzo {} : fromDocToDeckList : Errore cards null.", heroStr);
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
						logger.warn("Mazzo {} : fromDocToDeckList : Errore ID carta #{} non valido.", heroStr,
								entry.getKey());
					} catch (ClassCastException e) {
						logger.warn("Mazzo {} : fromDocToDeckList : Errore quantità {} non valida per carta #{}.",
								heroStr, entry.getValue(), entry.getKey());
					}
				}

				deckList.writeDeck(deck);

			} catch (IllegalArgumentException e) {
				logger.warn("fromDocToDeckList : Errore " + HeroName.class.getSimpleName() + " {} non valido.",
						deckDoc.getString("hero"));
			} catch (Exception e) {
				logger.error("fromDocToDeckList : Errore imprevisto durante il parsing di un mazzo ({}).",
						e.getMessage());
			}
		}
		return deckList;
	}

	public Document fromUserToDoc(User user, String password) {
		if (user == null) {
			return null;
		}

		Document collectionDoc = fromCollectionToDoc(user.getCollection());
		List<Document> deckListDoc = fromDeckListToDoc(user.getDeckList());

		return new Document().append("nickname", user.getNickname()).append("password", password)
				.append("coins", user.getCoins()).append("wins", user.getWins()).append("losses", user.getLosses())
				.append("collection", collectionDoc).append("deckList", deckListDoc);
	}

	public Document fromUserToDoc(User user) {
		if (user == null) {
			return null;
		}

		Document collectionDoc = fromCollectionToDoc(user.getCollection());
		List<Document> deckListDoc = fromDeckListToDoc(user.getDeckList());
		if (deckListDoc == null) {
			deckListDoc = new ArrayList<>();
		}

		return new Document().append("nickname", user.getNickname()).append("coins", user.getCoins())
				.append("wins", user.getWins()).append("losses", user.getLosses()).append("collection", collectionDoc)
				.append("deckList", deckListDoc);
	}

	public Document fromCollectionToDoc(Collection collection) {
		if (collection == null) {
			return null;
		}

		Document cardsDoc = new Document();
		for (Map.Entry<Integer, Integer> entry : collection.getCards().entrySet()) {
			cardsDoc.append(String.valueOf(entry.getKey()), entry.getValue());
		}

		Document collectionDoc = new Document().append("dust", collection.getDust()).append("cards", cardsDoc);
		return collectionDoc;
	}

	public List<Document> fromDeckListToDoc(DeckList deckList) {
		if (deckList == null) {
			return null;
		}

		List<Document> deckListDoc = new ArrayList<>();
		if (deckList.getDecks() != null) {
			for (Deck deck : deckList.getDecks()) {
				Document deckDoc = fromDeckToDocument(deck);
				if (deckDoc != null) {
					deckListDoc.add(deckDoc);
				}
			}
		}
		return deckListDoc;
	}

	public Document fromDeckToDocument(Deck deck) {
		if (deck == null) {
			return null;
		}

		Document cardsDoc = new Document();
		for (Map.Entry<Integer, Integer> entry : deck.getCards().entrySet()) {
			cardsDoc.append(String.valueOf(entry.getKey()), entry.getValue());
		}

		Document deckDoc = new Document().append("hero", deck.getHero().name())
				.append("battleDeck", deck.isBattleDeck()).append("cards", cardsDoc);
		return deckDoc;
	}
}
