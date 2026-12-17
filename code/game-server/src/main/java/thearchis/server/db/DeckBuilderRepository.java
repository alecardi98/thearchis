package thearchis.server.db;

import java.util.List;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.bson.Document;
import org.bson.conversions.Bson;

import com.mongodb.MongoException;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.Filters;
import com.mongodb.client.model.Projections;

import thearchis.common.game.state.user.Deck;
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

			List<Deck> decks = documentMapper.parseDecksFromDocumentList(decksDocList);
			DeckBuilderResponse response = new DeckBuilderResponse(decks);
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

	public OperationResult<DeckBuilderResponse> modifyDeck() {
		// TODO
		return null;
	}

	public OperationResult<DeckBuilderResponse> setBattleDeck() {
		// TODO
		return null;
	}

}
