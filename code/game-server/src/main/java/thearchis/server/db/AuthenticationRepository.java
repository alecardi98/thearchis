package thearchis.server.db;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

public class AuthenticationRepository {

	private static final Logger logger = LogManager
			.getLogger("[" + AuthenticationRepository.class.getSimpleName() + "]");

	private static final int INITIAL_COINS = 100;
	private static final int INITIAL_DUST = 0;
	private static final int INITIAL_CARDS_QUANTITY = 2;
	private static final int INITIAL_WINS = 0;
	private static final int INITIAL_LOSSES = 0;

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

			Collection collection = new Collection(INITIAL_DUST);
			for (Card card : MasterSet.getInstance().getAllCards().values()) {
				if (card.isConstrained()) {
					for (int i = 0; i < INITIAL_CARDS_QUANTITY; i++) {
						collection.addCard(card.getId());
					}
				}
			}
			DeckList deckList = new DeckList();
			User user = new User(nickname, INITIAL_COINS, collection, deckList, INITIAL_WINS, INITIAL_LOSSES);

			Document userDoc = documentMapper.fromUserToDoc(user, password);
			if (userDoc == null) {
				logger.error("Utente {} : registerUser : Errore durante la serializzazione dell'account.", nickname);
				OperationResult<Void> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			MongoCollection<Document> users = mongoDBManager.getUsersCollection();
			users.insertOne(userDoc);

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
				logger.error("loginUser : Errore nelle credenziali di login (credenziali null o vuote).");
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

			Object storedPasswordObj = userDoc.get("password");
			if (!(storedPasswordObj instanceof String storedPassword) || !password.equals(storedPassword)) {
				logger.warn("Utente {} : loginUser : Login fallito (credenziali errate).", nickname);
				OperationResult<User> result = new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null);
				return result;
			}

			User user = documentMapper.fromDocToUser(userDoc);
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
