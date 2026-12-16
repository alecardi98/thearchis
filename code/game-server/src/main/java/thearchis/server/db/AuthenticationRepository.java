package thearchis.server.db;

import java.util.ArrayList;
import java.util.HashMap;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.Deck;
import thearchis.common.game.state.user.User;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

public class AuthenticationRepository {

	private static final Logger logger = LogManager
			.getLogger("[" + AuthenticationRepository.class.getSimpleName() + "]");

	private static final int INITIAL_COINS = 100;
	private static final int INITIAL_DUST = 0;
	private static final int INITIAL_CARDS_QUANTITY = 2;

	private final MongoDBManager mongoDBManager;
	private final DocumentMapper documentMapper;

	public AuthenticationRepository(MongoDBManager mongoDBManager, DocumentMapper documentMapper) {
		this.mongoDBManager = mongoDBManager;
		this.documentMapper = documentMapper;
	}

	public OperationResult<Void> registerUser(String nickname, String password) {
		try {
			if (nickname == null || password == null || nickname.isBlank() || password.isBlank()) {
				logger.error("registerUser : Errore nelle credenziali di registrazione (credenziali null o vuote).");
				OperationResult<Void> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> users = mongoDBManager.getUsersCollection();

			HashMap<Integer, Integer> initialCardsMap = new HashMap<>();
			for (Card card : MasterSet.getInstance().getAllCards().values()) {
				if (card.isConstrained()) {
					initialCardsMap.put(card.getId(), INITIAL_CARDS_QUANTITY);
				}
			}
			Collection initialCollectionObj = new Collection(initialCardsMap, INITIAL_DUST);
			Document initialCollection = documentMapper.toDocumentFromCollection(initialCollectionObj);

			ArrayList<Document> initialDecks = new ArrayList<>();
			for (HeroName hero : HeroName.values()) {
				if (hero != HeroName.NONE) {
					Deck deckObj = new Deck(hero, new HashMap<>());
					Document deckDoc = documentMapper.toDocumentFromDeck(deckObj);
					initialDecks.add(deckDoc);
				}
			}

			Document newUser = new Document().append("nickname", nickname).append("password", password)
					.append("coins", INITIAL_COINS).append("wins", 0).append("losses", 0)
					.append("collection", initialCollection).append("decks", initialDecks);

			users.insertOne(newUser);

			logger.info("Utente {} : registerUser : Nuovo account inizializzato con successo.", nickname);
			OperationResult<Void> result = new OperationResult<>(OperationStatus.REGISTER_OK, null);
			return result;

		} catch (MongoWriteException e) {
			if (e.getError().getCode() == 11000) { // DuplicateKeyError
				logger.warn("Utente {} : registerUser : Registrazione fallita (nickname già in uso).", nickname);
				OperationResult<Void> result = new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null);
				return result;
			}
			logger.error("Utente {} : registerUser : Errore di scrittura MongoDB ({}).", nickname, e.getMessage());
			OperationResult<Void> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;

		} catch (MongoException e) {
			logger.error("Utente {} : registerUser : Errore MongoDB durante la registrazione ({}).", nickname,
					e.getMessage());
			OperationResult<Void> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	public OperationResult<User> loginUser(String nickname, String password) {
		try {
			if (nickname == null || password == null || nickname.isBlank() || password.isBlank()) {
				logger.error("loginUser : Errore nelle credenziali di login (presenza di dati null).");
				OperationResult<User> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> users = mongoDBManager.getUsersCollection();

			Document userDoc = users.find(Filters.eq("nickname", nickname)).first();
			if (userDoc == null) {
				logger.warn("Utente {} : loginUser : Login fallito (utente non trovato).", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null);
				return result;
			}

			if (!password.equals(userDoc.getString("password"))) {
				logger.warn("Utente {} : loginUser : Login fallito (credenziali errate).", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null);
				return result;
			}

			User user = documentMapper.parseUserFromDocument(userDoc);
			if (user == null) {
				logger.warn("Utente {} : loginUser : Errore durante la creazione di user.", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			logger.info("Utente {} : loginUser : Login eseguito con successo.", nickname);
			OperationResult<User> result = new OperationResult<>(OperationStatus.LOGIN_OK, user);
			return result;

		} catch (MongoException e) {
			logger.error("Utente {} : loginUser : Errore MongoDB durante il login ({}).", nickname, e.getMessage());
			OperationResult<User> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}
}
