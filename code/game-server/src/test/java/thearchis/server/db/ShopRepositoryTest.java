package thearchis.server.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.model.FindOneAndUpdateOptions;

import thearchis.common.game.card.Card;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

@ExtendWith(MockitoExtension.class)
class ShopRepositoryTest {

	@Mock
	private MongoDBManager mockDbManager;
	@Mock
	private MongoCollection<Document> mockUsersCollection;
	@Mock
	private FindIterable<Document> mockFindIterable;

	private ShopRepository shopRepository;

	@BeforeEach
	void setUp() {
		shopRepository = new ShopRepository(mockDbManager, new DocumentMapper());
		lenient().when(mockDbManager.getUsersCollection()).thenReturn(mockUsersCollection);
		lenient().when(mockUsersCollection.find(any(Bson.class))).thenReturn(mockFindIterable);
		lenient().when(mockFindIterable.projection(any(Bson.class))).thenReturn(mockFindIterable);
	}

	private Card mockCard(int id) {
		Card card = mock(Card.class);
		lenient().when(card.getId()).thenReturn(id);
		return card;
	}

	@Test
	@DisplayName("getShopData: rifiuta nickname null o vuoto senza toccare il DB")
	void testGetShopDataInvalidNickname() {
		OperationResult<Integer> nullResult = shopRepository.getShopData(null);
		assertEquals(OperationStatus.BAD_REQUEST, nullResult.getStatus());
		assertNull(nullResult.getData());

		OperationResult<Integer> blankResult = shopRepository.getShopData("   ");
		assertEquals(OperationStatus.BAD_REQUEST, blankResult.getStatus());
		assertNull(blankResult.getData());

		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("getShopData: rifiuta se l'utente non viene trovato")
	void testGetShopDataUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<Integer> result = shopRepository.getShopData("UnknownUser");

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("getShopData: restituisce DB_ERROR se il campo 'coins' manca, è negativo o ha tipo errato")
	void testGetShopDataCorruptedDocument() {
		Document missingCoinsDoc = new Document().append("nickname", "user");
		Document negativeCoinsDoc = new Document().append("nickname", "user").append("coins", -10);
		Document wrongTypeCoinsDoc = new Document().append("nickname", "user").append("coins", "NaN");

		List<Document> corruptedDocs = List.of(missingCoinsDoc, negativeCoinsDoc, wrongTypeCoinsDoc);

		for (Document doc : corruptedDocs) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<Integer> result = shopRepository.getShopData("user");
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
	}

	@Test
	@DisplayName("getShopData: recupera con successo le monete dell'utente (incluso 0)")
	void testGetShopDataSuccess() {
		Document zeroCoinsDoc = new Document().append("nickname", "Newuser").append("coins", 0);
		when(mockFindIterable.first()).thenReturn(zeroCoinsDoc);

		OperationResult<Integer> zeroResult = shopRepository.getShopData("Newuser");
		assertEquals(OperationStatus.SHOP_OK, zeroResult.getStatus());
		assertEquals(0, zeroResult.getData());

		Document richUserDoc = new Document().append("nickname", "Existinguser").append("coins", 350);
		when(mockFindIterable.first()).thenReturn(richUserDoc);

		OperationResult<Integer> richResult = shopRepository.getShopData("Existinguser");
		assertEquals(OperationStatus.SHOP_OK, richResult.getStatus());
		assertEquals(350, richResult.getData());
	}

	@Test
	@DisplayName("getShopData: gestisce MongoException restituendo DB_ERROR")
	void testGetShopDataMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<Integer> result = shopRepository.getShopData("user");

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("buyPack: rifiuta nickname null o vuoto senza toccare il DB")
	void testBuyPackInvalidNickname() {
		List<Card> drawnCards = List.of(mockCard(1));

		OperationResult<BuyResponse> nullResult = shopRepository.buyPack(null, 100, drawnCards);
		assertEquals(OperationStatus.BAD_REQUEST, nullResult.getStatus());
		assertNull(nullResult.getData());

		OperationResult<BuyResponse> blankResult = shopRepository.buyPack("   ", 100, drawnCards);
		assertEquals(OperationStatus.BAD_REQUEST, blankResult.getStatus());
		assertNull(blankResult.getData());

		verify(mockUsersCollection, never()).findOneAndUpdate(any(Bson.class), any(Bson.class),
				any(FindOneAndUpdateOptions.class));
		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: restituisce BAD_REQUEST se findOneAndUpdate restituisce null e l'utente non esiste")
	void testBuyPackUserNotFound() {
		when(mockUsersCollection.findOneAndUpdate(any(Bson.class), any(Bson.class), any(FindOneAndUpdateOptions.class)))
				.thenReturn(null);
		when(mockFindIterable.first()).thenReturn(null);

		List<Card> drawnCards = List.of(mockCard(1), mockCard(2));
		OperationResult<BuyResponse> result = shopRepository.buyPack("UnknownUser", 100, drawnCards);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("buyPack: restituisce NOT_ENOUGH_COINS se findOneAndUpdate restituisce null ma l'utente esiste")
	void testBuyPackNotEnoughCoins() {
		when(mockUsersCollection.findOneAndUpdate(any(Bson.class), any(Bson.class), any(FindOneAndUpdateOptions.class)))
				.thenReturn(null);
		when(mockFindIterable.first()).thenReturn(new Document("_id", "user_id_123"));

		List<Card> drawnCards = List.of(mockCard(1), mockCard(2));
		OperationResult<BuyResponse> result = shopRepository.buyPack("PoorUser", 100, drawnCards);

		assertEquals(OperationStatus.NOT_ENOUGH_COINS, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("buyPack: restituisce DB_ERROR se il documento aggiornato ha coins mancanti/negativi o tipo errato")
	void testBuyPackCorruptedCoinsAfterUpdate() {
		Document validCollectionDoc = new Document().append("dust", 50).append("cards", new Document("1", 1));

		Document missingCoinsDoc = new Document().append("collection", validCollectionDoc);
		Document negativeCoinsDoc = new Document().append("coins", -5).append("collection", validCollectionDoc);
		Document wrongTypeCoinsDoc = new Document().append("coins", "invalid").append("collection", validCollectionDoc);

		List<Card> drawnCards = List.of(mockCard(1));

		for (Document doc : List.of(missingCoinsDoc, negativeCoinsDoc, wrongTypeCoinsDoc)) {
			when(mockUsersCollection.findOneAndUpdate(any(Bson.class), any(Bson.class),
					any(FindOneAndUpdateOptions.class))).thenReturn(doc);

			OperationResult<BuyResponse> result = shopRepository.buyPack("user", 100, drawnCards);

			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
	}

	@Test
	@DisplayName("buyPack: restituisce DB_ERROR se il campo 'collection' manca, ha tipo errato o è corrotto")
	void testBuyPackCorruptedCollectionAfterUpdate() {
		Document missingCollectionDoc = new Document().append("coins", 150);
		Document wrongTypeCollectionDoc = new Document().append("coins", 150).append("collection", "not_a_document");
		Document corruptedSubDoc = new Document().append("coins", 150).append("collection",
				new Document().append("dust", -10));

		List<Card> drawnCards = List.of(mockCard(1));

		for (Document doc : List.of(missingCollectionDoc, wrongTypeCollectionDoc, corruptedSubDoc)) {
			when(mockUsersCollection.findOneAndUpdate(any(Bson.class), any(Bson.class),
					any(FindOneAndUpdateOptions.class))).thenReturn(doc);

			OperationResult<BuyResponse> result = shopRepository.buyPack("user", 100, drawnCards);

			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
	}

	@Test
	@DisplayName("buyPack: gestisce MongoException restituendo DB_ERROR")
	void testBuyPackMongoExceptionReturnsDbError() {
		when(mockUsersCollection.findOneAndUpdate(any(Bson.class), any(Bson.class), any(FindOneAndUpdateOptions.class)))
				.thenThrow(new MongoException("Write failed"));

		OperationResult<BuyResponse> result = shopRepository.buyPack("user", 100, List.of(mockCard(1)));

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("buyPack: aggiorna atomicamente coins e collection e restituisce BUY_OK con BuyResponse completa")
	void testBuyPackSuccess() {
		Document cardsSubDoc = new Document().append("10", 2).append("25", 1);
		Document collectionSubDoc = new Document().append("dust", 120).append("cards", cardsSubDoc);
		Document updatedDoc = new Document().append("coins", 50).append("collection", collectionSubDoc);

		when(mockUsersCollection.findOneAndUpdate(any(Bson.class), any(Bson.class), any(FindOneAndUpdateOptions.class)))
				.thenReturn(updatedDoc);

		// Include copie duplicate (id 10 x2) per esercitare anche cardCounts.merge
		List<Card> drawnCards = List.of(mockCard(10), mockCard(10), mockCard(25));

		OperationResult<BuyResponse> result = shopRepository.buyPack("RichUser", 100, drawnCards);

		assertEquals(OperationStatus.BUY_OK, result.getStatus());
		assertNotNull(result.getData());

		BuyResponse buyResponse = result.getData();
		assertEquals(50, buyResponse.getCoins());
		assertSame(drawnCards, buyResponse.getCards());
		assertNotNull(buyResponse.getCollection());
		assertEquals(120, buyResponse.getCollection().getDust());
		assertEquals(2, buyResponse.getCollection().getCards().get(10));
		assertEquals(1, buyResponse.getCollection().getCards().get(25));
	}

}