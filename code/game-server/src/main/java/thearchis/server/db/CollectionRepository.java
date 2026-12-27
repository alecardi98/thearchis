package thearchis.server.db;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Updates;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

public class CollectionRepository {

	private static final Logger logger = LogManager.getLogger("[" + CollectionRepository.class.getSimpleName() + "]");

	private final MongoDBManager mongoDBManager;
	private final DocumentMapper documentMapper;

	public CollectionRepository(MongoDBManager mongoDBManager, DocumentMapper documentMapper) {
		this.mongoDBManager = mongoDBManager;
		this.documentMapper = documentMapper;
	}

	public OperationResult<Collection> getUserCollection(String nickname) {
		try {
			if (nickname == null || nickname.isBlank()) {
				logger.warn("getCollection : Recupero collezione fallito (nickname null o vuoto).");
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> users = mongoDBManager.getUsersCollection();
			Document userDoc = users.find(Filters.eq("nickname", nickname)).first();

			if (userDoc == null) {
				logger.warn("Utente {} : getCollection : Recupero collezione fallito (utente non trovato).", nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			Document collectionDoc = userDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : getCollection : Documento corrotto ('collection' mancante).", nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			Collection collection = documentMapper.fromDocToCollection(collectionDoc);
			if (collection == null) {
				logger.error("Utente {} : getCollection : Documento corrotto (contenuto 'collection' non valido).",
						nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			logger.info("Utente {} : getCollection : Collezione recuperata con successo.", nickname);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.COLLECTION_OK, collection);
			return result;

		} catch (ClassCastException e) {
			logger.error("Utente {} : getCollection : Documento corrotto (tipo 'collection' non valido).", nickname);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : getCollection : Errore MongoDB durante il recupero della collezione ({}).",
					nickname, e.getMessage());
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	public OperationResult<Collection> craftCard(String nickname, int cardId, int craftCost) {
		try {
			if (nickname == null || nickname.isBlank()) {
				logger.error("craftCard : Craft fallito (nickname null o vuoto).");
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> users = mongoDBManager.getUsersCollection();
			Document userDoc = users.find(Filters.eq("nickname", nickname)).first();

			if (userDoc == null) {
				logger.warn("Utente {} : craftCard : Craft fallito (utente non trovato nel DB).", nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			Document collectionDoc = userDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : craftCard : Documento corrotto ('collection' mancante).", nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			Collection collection = documentMapper.fromDocToCollection(collectionDoc);
			if (collection == null) {
				logger.error("Utente {} : craftCard : Errore durante il parsing della collezione.", nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			if (!collection.alterDust(-craftCost)) {
				logger.warn(
						"Utente {} : craftCard : Craft fallito (polvere insufficiente (richiesta: {} , posseduta: {})).",
						nickname, craftCost, collection.getDust());
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.NOT_ENOUGH_DUST, null);
				return result;
			}

			collection.addCard(cardId);

			Document updatedCollectionDoc = documentMapper.fromCollectionToDoc(collection);
			if (updatedCollectionDoc == null) {
				logger.error("Utente {} : craftCard : Errore durante la serializzazione della collezione.", nickname);
				OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			users.updateOne(Filters.eq("nickname", nickname), Updates.set("collection", updatedCollectionDoc));

			logger.info("Utente {} : craftCard : Carta #{} craftata con successo (nuova polvere: {}).", nickname,
					cardId, collection.getDust());
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.CRAFT_OK, collection);
			return result;

		} catch (ClassCastException e) {
			logger.error("Utente {} : craftCard : Documento corrotto (tipo 'collection' o 'dust' non valido).",
					nickname);
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : craftCard : Errore MongoDB durante il craft della carta #{} ({}).", nickname,
					cardId, e.getMessage());
			OperationResult<Collection> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	public OperationResult<User> disenchantCard(String nickname, int cardId, int disenchantValue) {
		try {
			if (nickname == null || nickname.isBlank()) {
				logger.error("disenchantCard : Disenchant fallito (nickname null o vuoto).");
				OperationResult<User> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> users = mongoDBManager.getUsersCollection();
			Document userDoc = users.find(Filters.eq("nickname", nickname)).first();

			if (userDoc == null) {
				logger.warn("Utente {} : disenchantCard : Disenchant fallito (utente non trovato nel DB).", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			User user = documentMapper.fromDocToUser(userDoc);
			if (user == null) {
				logger.error("Utente {} : disenchantCard : Errore durante il parsing dell'utente.", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			Collection collection = user.getCollection();
			if (collection == null) {
				logger.error("Utente {} : disenchantCard : Collezione utente null.", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			if (!collection.removeCard(cardId)) {
				logger.warn("Utente {} : disenchantCard : Disenchant fallito (carta #{} non posseduta).", nickname,
						cardId);
				OperationResult<User> result = new OperationResult<>(OperationStatus.CARD_NOT_OWNED, null);
				return result;
			}

			if (!collection.alterDust(disenchantValue)) {
				logger.error("Utente {} : disenchantCard : Errore durante l'accredito della polvere (+{}).", nickname,
						disenchantValue);
				OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			DeckList deckList = user.getDeckList();
			Card card = MasterSet.getInstance().getCardById(cardId);
			HeroName cardHero = (card != null) ? card.getHero() : null;
			int remainingCopies = collection.getCardQuantity(cardId);

			if (deckList != null && deckList.getDecks() != null) {
				for (Deck deck : deckList.getDecks()) {
					if (deck == null) {
						continue;
					}
					if (cardHero == null || !cardHero.isPlayable() || deck.getHero() == cardHero) {
						int copiesInDeck = deck.getCards().getOrDefault(cardId, 0);
						if (copiesInDeck > remainingCopies) {
							int excess = copiesInDeck - remainingCopies;
							for (int i = 0; i < excess; i++) {
								deck.removeCard(cardId);
							}
							deck.setBattleDeck(false);
						}
					}
				}
			}

			Document updatedCollectionDoc = documentMapper.fromCollectionToDoc(collection);
			if (updatedCollectionDoc == null) {
				logger.error("Utente {} : disenchantCard : Errore durante la serializzazione della collezione.",
						nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			List<Document> updatedDeckListDoc = documentMapper.fromDeckListToDoc(deckList);
			if (updatedDeckListDoc == null) {
				logger.error("Utente {} : disenchantCard : Errore durante la serializzazione dei mazzi.", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			users.updateOne(Filters.eq("nickname", nickname), Updates.combine(
					Updates.set("collection", updatedCollectionDoc), Updates.set("deckList", updatedDeckListDoc)));

			logger.info("Utente {} : disenchantCard : Carta #{} disincantata con successo (nuova polvere: {}).",
					nickname, cardId, collection.getDust());
			OperationResult<User> result = new OperationResult<>(OperationStatus.DISENCHANT_OK, user);
			return result;

		} catch (ClassCastException e) {
			logger.error("Utente {} : disenchantCard : Documento corrotto (tipo non valido nel documento).", nickname);
			OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : disenchantCard : Errore MongoDB durante il disenchant della carta #{} ({}).",
					nickname, cardId, e.getMessage());
			OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}
}
