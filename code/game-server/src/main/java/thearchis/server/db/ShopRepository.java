package thearchis.server.db;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.FindOneAndUpdateOptions;
import com.mongodb.client.model.Projections;
import com.mongodb.client.model.ReturnDocument;
import com.mongodb.client.model.Updates;

import thearchis.common.game.card.Card;
import thearchis.common.game.state.user.Collection;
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

	public OperationResult<BuyResponse> buyPack(String nickname, int cost, List<Card> drawnCards) {
		try {
			if (nickname == null || nickname.isBlank()) {
				logger.warn("buyPack : Recupero shop fallito (nickname null o vuoto).");
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
				return result;
			}

			MongoCollection<Document> usersCollection = mongoDBManager.getUsersCollection();

			Bson filter = Filters.and(Filters.eq("nickname", nickname), Filters.gte("coins", cost));

			Map<Integer, Integer> cardCounts = new HashMap<>();
			for (Card card : drawnCards) {
				cardCounts.merge(card.getId(), 1, Integer::sum);
			}

			List<Bson> updates = new ArrayList<>();
			updates.add(Updates.inc("coins", -cost));
			for (Map.Entry<Integer, Integer> entry : cardCounts.entrySet()) {
				updates.add(Updates.inc("collection.cards." + entry.getKey(), entry.getValue()));
			}

			FindOneAndUpdateOptions options = new FindOneAndUpdateOptions().returnDocument(ReturnDocument.AFTER)
					.projection(Projections.include("coins", "collection"));

			Document updatedDoc = usersCollection.findOneAndUpdate(filter, Updates.combine(updates), options);

			if (updatedDoc == null) {
				Document checkUser = usersCollection.find(Filters.eq("nickname", nickname))
						.projection(Projections.include("_id")).first();
				if (checkUser == null) {
					logger.warn("Utente {} : buyPack : Utente non trovato nel DB.", nickname);
					OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);
					return result;
				}
				logger.warn("Utente {} : buyPack : Monete insufficienti (costo richiesto: {}).", nickname, cost);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null);
				return result;
			}

			int updatedCoins = updatedDoc.getInteger("coins", -1);
			if (updatedCoins < 0) {
				logger.error("Utente {} : buyPack : Campo 'coins' mancante o negativo dopo l'aggiornamento.", nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			Document collectionDoc = updatedDoc.get("collection", Document.class);
			if (collectionDoc == null) {
				logger.error("Utente {} : buyPack : Campo 'collection' mancante dopo l'aggiornamento.", nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			Collection updatedCollection = documentMapper.parseCollectionFromDocument(collectionDoc);
			if (updatedCollection == null) {
				logger.error("Utente {} : buyPack : Sotto-documento 'collection' corrotto dopo l'aggiornamento.",
						nickname);
				OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.DB_ERROR, null);
				return result;
			}

			BuyResponse buyResponse = new BuyResponse(updatedCoins, updatedCollection, drawnCards);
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