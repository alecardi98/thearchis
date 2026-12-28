package thearchis.server.db;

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
			Bson projection = Projections.include("deckList");
			Document userDoc = usersCollection.find(filter).projection(projection).first();

			if (userDoc == null) {
				logger.warn("Utente {} : getDeckBuilderData : Recupero mazzi fallito (utente non trovato).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			List<Document> deckListDoc = userDoc.getList("deckList", Document.class);
			if (deckListDoc == null) {
				logger.error("Utente {} : getDeckBuilderData : Documento corrotto ('deckList' mancante).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			DeckList deckList = documentMapper.fromDocToDeckList(deckListDoc);
			if (deckList == null) {
				logger.error("Utente {} : getDeckBuilderData : Sotto-documento 'deckList' corrotto.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			DeckBuilderResponse response = new DeckBuilderResponse(deckList);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DECKBUILDER_OK,
					response);
			return result;
		} catch (ClassCastException e) {
			logger.error("Utente {} : getDeckBuilderData : Documento corrotto (tipo 'deckList' non valido).", nickname);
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
			if (nickname == null || nickname.isBlank() || deck == null) {
				logger.warn("modifyDeck : Modifica mazzo fallita (parametri non validi).");
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();
			Bson filter = Filters.eq("nickname", nickname);
			Bson projection = Projections.include("collection", "deckList");
			Document userDoc = usersCollection.find(filter).projection(projection).first();

			if (userDoc == null) {
				logger.warn("Utente {} : modifyDeck : Utente non trovato nel DB.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			Document collectionDoc = userDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : modifyDeck : Documento corrotto ('collection' mancante).", nickname);
				return new OperationResult<>(OperationStatus.DB_ERROR, null);
			}
			Collection collection = documentMapper.fromDocToCollection(collectionDoc);
			if (collection == null) {
				logger.error("Utente {} : modifyDeck : Sotto-documento 'collection' corrotto.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			List<Document> deckListDoc = userDoc.getList("deckList", Document.class);
			if (deckListDoc == null) {
				logger.error("Utente {} : modifyDeck : Documento corrotto ('deckList' mancante).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}
			DeckList deckList = documentMapper.fromDocToDeckList(deckListDoc);
			if (deckList == null) {
				logger.error("Utente {} : modifyDeck : Sotto-documento 'deckList' corrotto.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			if (!deck.isValid() || !hasRequiredCards(deck, collection)) {
				logger.warn("Utente {} : modifyDeck : Mazzo {} non valido.", nickname, deck.getHero());
				DeckBuilderResponse response = new DeckBuilderResponse(deckList);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DECK_NOT_VALID,
						response);
				return result;
			}

			deckList.modifyDeck(deck);

			List<Document> updatedDeckListDoc = documentMapper.fromDeckListToDoc(deckList);
			if (updatedDeckListDoc == null) {
				logger.error("Utente {} : modifyDeck : Errore durante la serializzazione di 'deckList'.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			usersCollection.updateOne(filter, Updates.set("deckList", updatedDeckListDoc));

			logger.info("Utente {} : modifyDeck : Mazzo {} aggiornato con successo.", nickname, deck.getHero());
			DeckBuilderResponse response = new DeckBuilderResponse(deckList);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.MODIFYDECK_OK,
					response);
			return result;
		} catch (ClassCastException e) {
			logger.error("Utente {} : modifyDeck : Tipo campo non valido ({}).", nickname, e.getMessage());
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : modifyDeck : Errore MongoDB durante il salvataggio del mazzo ({}).", nickname,
					e.getMessage());
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	public OperationResult<DeckBuilderResponse> setBattleDeck(String nickname, HeroName hero) {
		try {
			if (nickname == null || nickname.isBlank() || hero == null || !hero.isPlayable()) {
				logger.warn("setBattleDeck : Impostazione mazzo battaglia fallita (parametri non validi).");
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();
			Bson filter = Filters.eq("nickname", nickname);
			Bson projection = Projections.include("deckList");
			Document userDoc = usersCollection.find(filter).projection(projection).first();

			if (userDoc == null) {
				logger.warn("Utente {} : setBattleDeck : Utente non trovato nel DB.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			List<Document> deckListDoc = userDoc.getList("deckList", Document.class);
			if (deckListDoc == null) {
				logger.error("Utente {} : setBattleDeck : Documento corrotto ('deckList' mancante).", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			DeckList deckList = documentMapper.fromDocToDeckList(deckListDoc);
			if (deckList == null) {
				logger.error("Utente {} : setBattleDeck : Sotto-documento 'deckList' corrotto.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			if (!deckList.useAsBattleDeck(hero)) {
				logger.warn("Utente {} : setBattleDeck : Mazzo {} non pronto per la battaglia.", nickname, hero);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(
						OperationStatus.BATTLEDECK_NOT_VALID, null);
				return result;
			}

			List<Document> updatedDeckListDoc = documentMapper.fromDeckListToDoc(deckList);
			if (updatedDeckListDoc == null) {
				logger.error("Utente {} : setBattleDeck : Errore durante la serializzazione di 'deckList'.", nickname);
				OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			usersCollection.updateOne(filter, Updates.set("deckList", updatedDeckListDoc));

			logger.info("Utente {} : setBattleDeck : Mazzo {} impostato come battaglia.", nickname, hero);
			DeckBuilderResponse response = new DeckBuilderResponse(deckList);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.BATTLEDECK_OK,
					response);
			return result;
		} catch (ClassCastException e) {
			logger.error("Utente {} : setBattleDeck : Documento corrotto ('deckList' non valido).", nickname);
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : setBattleDeck : Errore MongoDB ({}).", nickname, e.getMessage());
			OperationResult<DeckBuilderResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	private boolean hasRequiredCards(Deck deck, Collection collection) {
		Map<Integer, Integer> deckCards = deck.getCards();
		Map<Integer, Integer> ownedCards = collection.getCards();
		if (deckCards == null || ownedCards == null) {
			return false;
		}

		for (Map.Entry<Integer, Integer> entry : deckCards.entrySet()) {
			int cardId = entry.getKey();
			int needed = entry.getValue();
			int owned = ownedCards.getOrDefault(cardId, 0);
			if (owned < needed) {
				return false;
			}
		}
		return true;
	}

}