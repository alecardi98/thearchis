package thearchis.server.db;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.Updates;

import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

public class ShopRepository {

	private static final Logger logger = LogManager.getLogger("[" + ShopRepository.class.getSimpleName() + "]");

	private final MongoDBManager mongoDBManager;
	private final DocumentMapper documentMapper;

	public ShopRepository(MongoDBManager mongoDBManager, DocumentMapper documentMapper) {
		this.mongoDBManager = mongoDBManager;
		this.documentMapper = documentMapper;
	}

	public OperationResult<Integer> getShopData(String nickname) {
		try {
			if (nickname == null || nickname.isBlank()) {
				logger.warn("getShopData : Recupero shop fallito (nickname null o vuoto).");
				OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();
			Document userDoc = usersCollection.find(Filters.eq("nickname", nickname))
					.projection(Projections.include("coins")).first();

			if (userDoc == null) {
				logger.warn("Utente {} : getShopData : Utente non trovato nel DB.", nickname);
				OperationResult<Integer> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			int coins = userDoc.getInteger("coins", -1);
			if (coins < 0) {
				logger.error("Utente {} : getShopData : Campo 'coins' mancante o corrotto.", nickname);
				OperationResult<Integer> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			OperationResult<Integer> result = new OperationResult<>(OperationStatus.SHOP_OK, coins);
			return result;

		} catch (ClassCastException e) {
			logger.error("Utente {} : getShopData : Tipo 'coins' non valido ({}).", nickname, e.getMessage());
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : getShopData : Errore database ({}).", nickname, e.getMessage());
			OperationResult<Integer> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

	public OperationResult<BuyResponse> buyPack(String nickname, int cost, List<Integer> drawnCards) {
		try {
			if (nickname == null || nickname.isBlank() || drawnCards == null || cost < 0) {
				logger.warn("buyPack : Acquisto pacchetto fallito (parametri non validi).");
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();
			Document userDoc = usersCollection.find(Filters.eq("nickname", nickname)).first();

			if (userDoc == null) {
				logger.warn("Utente {} : buyPack : Utente non trovato nel DB.", nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			User user = documentMapper.fromDocToUser(userDoc);
			if (user == null) {
				logger.error("Utente {} : buyPack : Documento utente corrotto o non valido.", nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			if (!user.alterCoins(-cost)) {
				logger.warn("Utente {} : buyPack : Monete insufficienti (costo richiesto: {}, possedute: {}).",
						nickname, cost, user.getCoins());
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null);
				return result;
			}

			Collection collection = user.getCollection();
			if (collection == null) {
				logger.error("Utente {} : buyPack : Collezione utente nulla.", nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			for (Integer card : drawnCards) {
				if (card == null) {
					logger.error("Utente {} : buyPack : Carta nulla nella lista sbustata.", nickname);
					OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
					return result;
				}
				collection.addCard(card);
			}

			Document updatedCollectionDoc = documentMapper.fromCollectionToDoc(collection);
			if (updatedCollectionDoc == null) {
				logger.error("Utente {} : buyPack : Errore durante la serializzazione della collezione.", nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			usersCollection.updateOne(Filters.eq("nickname", nickname), Updates
					.combine(Updates.set("coins", user.getCoins()), Updates.set("collection", updatedCollectionDoc)));

			BuyResponse buyResponse = new BuyResponse(user.getCoins(), collection, drawnCards);
			logger.info("Utente {} : buyPack : Pacchetto acquistato (nuove monete: {}).", nickname, user.getCoins());
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BUY_OK, buyResponse);
			return result;
		} catch (ClassCastException e) {
			logger.error("Utente {} : buyPack : Tipo campo non valido ({}).", nickname, e.getMessage());
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		} catch (MongoException e) {
			logger.error("Utente {} : buyPack : Errore database ({}).", nickname, e.getMessage());
			OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
			return result;
		}
	}

}