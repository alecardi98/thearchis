package thearchis.server.db;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;

import thearchis.common.message.OperationResult;
import thearchis.common.message.OperationStatus;

public class ShopRepository {

	private static final Logger logger = LogManager.getLogger("[ShopRepository]");

	private final MongoDBManager mongoDBManager;
	private final DocumentMapper documentMapper;

	public ShopRepository(MongoDBManager mongoDBManager, DocumentMapper documentMapper) {
		this.mongoDBManager = mongoDBManager;
		this.documentMapper = documentMapper;
	}

	public OperationResult<Integer> getShopData(String nickname) {
		try {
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

}