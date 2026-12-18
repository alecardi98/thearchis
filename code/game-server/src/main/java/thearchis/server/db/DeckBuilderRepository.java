package thearchis.server.db;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Updates;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.message.response.DeckBuilderResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

public class DeckBuilderRepository {

	private static final Logger logger = LogManager.getLogger("[" + DeckBuilderRepository.class.getSimpleName() + "]");

	private final MongoDBManager mongoDBManager;
	private final DocumentMapper documentMapper;

	public DeckBuilderRepository(MongoDBManager mongoDBManager, DocumentMapper documentMapper) {
		this.mongoDBManager = mongoDBManager;
		this.documentMapper = documentMapper;
	}

	public OperationResult<DeckBuilderResponse> getDeckBuilderData(String nickname) {
		try {
			if (nickname == null || nickname.isBlank()) {
				logger.warn("getDeckBuilderData : Recupero mazzi fallito (nickname null o vuoto).");
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();

			Bson filter = Filters.eq("nickname", nickname);
			Bson projection = Projections.include("decks");
			Document userDoc = usersCollection.find(filter).projection(projection).first();

			if (userDoc == null) {
				logger.warn("Utente {} : getDeckBuilderData : Recupero mazzi fallito (utente non trovato).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			List<Document> decksDocList = userDoc.getList("decks", Document.class);
			if (decksDocList == null) {
				logger.error("Utente {} : getDeckBuilderData : Documento corrotto ('decks' mancante).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			List<Deck> parsedDecks = documentMapper.parseDecksFromDocumentList(decksDocList);
			DeckList deckList = new DeckList(parsedDecks);
			DeckBuilderResponse response = new DeckBuilderResponse(deckList);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DECKBUILDER_OK,
					response);
			return result;
		} catch (ClassCastException e) {
			logger.error("Utente {} : getDeckBuilderData : Documento corrotto (tipo 'decks' non valido).", nickname);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : getDeckBuilderData : Errore MongoDB durante il recupero dei mazzi ({}).",
					nickname, e.getMessage());
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	public OperationResult<DeckBuilderResponse> modifyDeck(String nickname, Deck deck) {
		try {
			if (nickname == null || nickname.isBlank() || deck == null || deck.getHero() == null
					|| !deck.getHero().isPlayable() || deck.getCards() == null) {
				logger.warn("modifyDeck : Modifica mazzo fallita (parametri non validi).");
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();
			Bson filter = Filters.eq("nickname", nickname);
			Bson projection = Projections.include("collection", "decks");
			Document userDoc = usersCollection.find(filter).projection(projection).first();

			if (userDoc == null) {
				logger.warn("Utente {} : modifyDeck : Modifica mazzo fallita (utente non trovato).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			Document collectionDoc = userDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : modifyDeck : Documento corrotto ('collection' mancante).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			Collection collection = documentMapper.parseCollectionFromDocument(collectionDoc);
			if (collection == null) {
				logger.error("Utente {} : modifyDeck : Documento corrotto ('collection' non valida).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			List<Document> decksDocList = userDoc.getList("decks", Document.class);
			if (decksDocList == null) {
				logger.error("Utente {} : modifyDeck : Documento corrotto ('decks' mancante).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			for (Map.Entry<Integer, Integer> entry : deck.getCards().entrySet()) {
				int cardId = entry.getKey();
				int requiredQty = entry.getValue();
				int ownedQty = collection.getCardQuantity(cardId);
				if (ownedQty < requiredQty) {
					logger.warn(
							"Utente {} : modifyDeck : Carta #{} non posseduta a sufficienza (richieste {}, possedute {}).",
							nickname, cardId, requiredQty, ownedQty);
					OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DECK_NOT_VALID,
							null);
					return result;
				}
			}

			deck.setBattleDeck(false);
			Document updatedDeckDoc = documentMapper.toDocumentFromDeck(deck);
			List<Document> updatedDecksList = new ArrayList<>();
			boolean replaced = false;

			for (Document existingDeckDoc : decksDocList) {
				String existingHero = existingDeckDoc != null ? existingDeckDoc.getString("hero") : null;
				if (deck.getHero().name().equals(existingHero)) {
					if (!replaced) {
						updatedDecksList.add(updatedDeckDoc);
						replaced = true;
					}
				} else if (existingDeckDoc != null) {
					updatedDecksList.add(existingDeckDoc);
				}
			}

			if (!replaced) {
				updatedDecksList.add(updatedDeckDoc);
			}

			List<Deck> parsedDecks = documentMapper.parseDecksFromDocumentList(updatedDecksList);
			DeckList deckList = new DeckList(parsedDecks);
			List<Document> normalizedDecksDocList = new ArrayList<>();
			for (Deck normalizedDeck : deckList.getDecks()) {
				normalizedDecksDocList.add(documentMapper.toDocumentFromDeck(normalizedDeck));
			}

			usersCollection.updateOne(filter, Updates.set("decks", normalizedDecksDocList));

			DeckBuilderResponse response = new DeckBuilderResponse(deckList);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.MODIFYDECK_OK,
					response);
			logger.info("Utente {} : modifyDeck : Mazzo {} aggiornato con successo.", nickname, deck.getHero());
			return result;

		} catch (ClassCastException e) {
			logger.error("Utente {} : modifyDeck : Documento corrotto durante la modifica del mazzo ({}).", nickname,
					e.getMessage());
			return new OperationResult<>(OperationStatus.DB_ERROR, null);
		} catch (MongoException e) {
			logger.error("Utente {} : modifyDeck : Errore MongoDB durante il salvataggio del mazzo ({}).", nickname,
					e.getMessage());
			return new OperationResult<>(OperationStatus.DB_ERROR, null);
		}
	}

	public OperationResult<DeckBuilderResponse> setBattleDeck(String nickname, HeroName hero,
			DeckList updatedDeckList) {
		try {
			if (nickname == null || nickname.isBlank() || hero == null || !hero.isPlayable() || updatedDeckList == null
					|| updatedDeckList.getDecks() == null) {
				logger.warn("setBattleDeck : Impostazione mazzo battaglia fallita (parametri non validi).");
				return new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();
			Bson filter = Filters.eq("nickname", nickname);

			List<Document> normalizedDecksDocList = new ArrayList<>();
			for (Deck deck : updatedDeckList.getDecks()) {
				if (deck != null) {
					normalizedDecksDocList.add(documentMapper.toDocumentFromDeck(deck));
				}
			}

			var updateResult = usersCollection.updateOne(filter, Updates.set("decks", normalizedDecksDocList));
			if (updateResult.getMatchedCount() == 0) {
				logger.warn("Utente {} : setBattleDeck : Utente non trovato.", nickname);
				return new OperationResult<>(OperationStatus.BAD_REQUEST, null);
			}

			DeckBuilderResponse response = new DeckBuilderResponse(updatedDeckList);
			logger.info("Utente {} : setBattleDeck : Mazzo {} impostato come battaglia.", nickname, hero);
			return new OperationResult<>(OperationStatus.BATTLEDECK_OK, response);
		} catch (ClassCastException e) {
			logger.error("Utente {} : setBattleDeck : Documento corrotto ('decks' non valido).", nickname);
			return new OperationResult<>(OperationStatus.DB_ERROR, null);
		} catch (MongoException e) {
			logger.error("Utente {} : setBattleDeck : Errore MongoDB ({}).", nickname, e.getMessage());
			return new OperationResult<>(OperationStatus.DB_ERROR, null);
		}
	}

}