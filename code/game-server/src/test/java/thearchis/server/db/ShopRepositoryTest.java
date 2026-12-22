package thearchis.server.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.List;

import org.bson.BsonDocument;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.card.Spell;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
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
	@Mock
	private MasterSet mockMasterSet;

	private MockedStatic<MasterSet> mockedMasterSet;
	private ShopRepository shopRepository;

	@BeforeEach
	void setUp() {
		mockedMasterSet = mockStatic(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);

		shopRepository = new ShopRepository(mockDbManager, new DocumentMapper());
		lenient().when(mockDbManager.getUsersCollection()).thenReturn(mockUsersCollection);
		lenient().when(mockUsersCollection.find(any(Bson.class))).thenReturn(mockFindIterable);
		lenient().when(mockFindIterable.projection(any(Bson.class))).thenReturn(mockFindIterable);
	}

	@AfterEach
	void tearDown() {
		mockedMasterSet.close();
	}

	private Card dummyCard(int id) {
		return new Spell(id, "Card-" + id, 2, CardRarity.COMMON, HeroName.AETHELGARD, CardSet.BASE_SET, "desc", false);
	}

	private Document baseUserDoc(String nickname, int coins, int dust, Document cardsDoc) {
		return new Document().append("nickname", nickname).append("password", "hashed_pw").append("coins", coins)
				.append("wins", 1).append("losses", 0)
				.append("collection", new Document().append("dust", dust).append("cards", cardsDoc))
				.append("deckList", List.of());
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

		for (Document doc : List.of(missingCoinsDoc, negativeCoinsDoc, wrongTypeCoinsDoc)) {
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
	@DisplayName("buyPack: rifiuta parametri non validi senza toccare il DB")
	void testBuyPackInvalidParameters() {
		List<Card> drawnCards = List.of(dummyCard(1));

		assertEquals(OperationStatus.BAD_REQUEST, shopRepository.buyPack(null, 100, drawnCards).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, shopRepository.buyPack("   ", 100, drawnCards).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, shopRepository.buyPack("user", 100, null).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, shopRepository.buyPack("user", -1, drawnCards).getStatus());

		verify(mockUsersCollection, never()).find(any(Bson.class));
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: restituisce BAD_REQUEST se l'utente non esiste")
	void testBuyPackUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<BuyResponse> result = shopRepository.buyPack("UnknownUser", 100, List.of(dummyCard(1)));

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: restituisce DB_ERROR se il documento utente è corrotto")
	void testBuyPackCorruptedUserDocument() {
		Document missingCollectionDoc = new Document().append("nickname", "user").append("coins", 200).append("decks",
				List.of());
		Document missingDecksDoc = new Document().append("nickname", "user").append("coins", 200).append("collection",
				new Document().append("dust", 50).append("cards", new Document()));
		Document wrongTypeCollectionDoc = new Document().append("nickname", "user").append("coins", 200)
				.append("collection", "invalid").append("decks", List.of());

		for (Document doc : List.of(missingCollectionDoc, missingDecksDoc, wrongTypeCollectionDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<BuyResponse> result = shopRepository.buyPack("user", 100, List.of(dummyCard(1)));
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: restituisce NOT_ENOUGH_COINS se il saldo è insufficiente")
	void testBuyPackNotEnoughCoins() {
		when(mockFindIterable.first()).thenReturn(baseUserDoc("PoorUser", 50, 120, new Document()));

		OperationResult<BuyResponse> result = shopRepository.buyPack("PoorUser", 100, List.of(dummyCard(1)));

		assertEquals(OperationStatus.NOT_ENOUGH_COINS, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: rifiuta lista carte contenente un elemento null")
	void testBuyPackNullCardInDrawnCards() {
		when(mockFindIterable.first()).thenReturn(baseUserDoc("user", 200, 120, new Document()));

		List<Card> cardsWithNull = Arrays.asList(dummyCard(1), null);
		OperationResult<BuyResponse> result = shopRepository.buyPack("user", 100, cardsWithNull);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: restituisce DB_ERROR se la serializzazione della collezione fallisce")
	void testBuyPackSerializationFailureReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		when(mockMapper.fromDocToUser(any(Document.class))).thenReturn(new thearchis.common.game.state.user.User("user",
				200, new Collection(120), new thearchis.common.game.state.user.DeckList(), 0, 0));
		when(mockMapper.fromCollectionToDoc(any(Collection.class))).thenReturn(null);

		ShopRepository repoWithMockMapper = new ShopRepository(mockDbManager, mockMapper);
		when(mockFindIterable.first()).thenReturn(baseUserDoc("user", 200, 120, new Document()));

		OperationResult<BuyResponse> result = repoWithMockMapper.buyPack("user", 100, List.of(dummyCard(1)));

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: gestisce MongoException restituendo DB_ERROR")
	void testBuyPackMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<BuyResponse> result = shopRepository.buyPack("user", 100, List.of(dummyCard(1)));
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());

		when(mockUsersCollection.find(any(Bson.class))).thenReturn(mockFindIterable);
		when(mockFindIterable.first()).thenReturn(baseUserDoc("user", 200, 120, new Document()));
		when(mockUsersCollection.updateOne(any(Bson.class), any(Bson.class)))
				.thenThrow(new MongoException("Write failed"));

		OperationResult<BuyResponse> writeResult = shopRepository.buyPack("user", 100, List.of(dummyCard(1)));
		assertEquals(OperationStatus.DB_ERROR, writeResult.getStatus());
		assertNull(writeResult.getData());
	}

	@Test
	@DisplayName("buyPack: restituisce DB_ERROR se la collezione dell'utente è null")
	void testBuyPackNullCollectionReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		thearchis.common.game.state.user.User userWithNullCollection = mock(
				thearchis.common.game.state.user.User.class);
		when(userWithNullCollection.alterCoins(-100)).thenReturn(true);
		when(userWithNullCollection.getCollection()).thenReturn(null);
		when(mockMapper.fromDocToUser(any(Document.class))).thenReturn(userWithNullCollection);

		ShopRepository repoWithMockMapper = new ShopRepository(mockDbManager, mockMapper);
		when(mockFindIterable.first()).thenReturn(baseUserDoc("user", 200, 120, new Document()));

		OperationResult<BuyResponse> result = repoWithMockMapper.buyPack("user", 100, List.of(dummyCard(1)));

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("buyPack: accetta cost == 0 lasciando invariate le monete e aggiornando la collezione")
	void testBuyPackZeroCostSuccess() {
		when(mockMasterSet.getCardById(10)).thenReturn(dummyCard(10));

		when(mockFindIterable.first()).thenReturn(baseUserDoc("user", 200, 120, new Document()));

		List<Card> drawnCards = List.of(dummyCard(10));
		OperationResult<BuyResponse> result = shopRepository.buyPack("user", 0, drawnCards);

		assertEquals(OperationStatus.BUY_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals(200, result.getData().getCoins());
		assertEquals(1, result.getData().getCollection().getCardQuantity(10));

		ArgumentCaptor<Bson> updateCaptor = ArgumentCaptor.forClass(Bson.class);
		verify(mockUsersCollection).updateOne(any(Bson.class), updateCaptor.capture());

		BsonDocument updateBson = updateCaptor.getValue().toBsonDocument(BsonDocument.class,
				MongoClientSettings.getDefaultCodecRegistry());
		BsonDocument setDoc = updateBson.getDocument("$set");

		assertEquals(200, setDoc.getInt32("coins").getValue());
		assertEquals(1, setDoc.getDocument("collection").getDocument("cards").getInt32("10").getValue());
	}

	@Test
	@DisplayName("buyPack: scala monete, aggiunge carte sbustate, aggiorna coins/collection via updateOne e restituisce BUY_OK")
	void testBuyPackSuccess() {
		when(mockMasterSet.getCardById(10)).thenReturn(dummyCard(10));
		when(mockMasterSet.getCardById(25)).thenReturn(dummyCard(25));

		Document initialCards = new Document().append("10", 1);
		when(mockFindIterable.first()).thenReturn(baseUserDoc("RichUser", 150, 120, initialCards));

		List<Card> drawnCards = List.of(dummyCard(10), dummyCard(25));

		OperationResult<BuyResponse> result = shopRepository.buyPack("RichUser", 100, drawnCards);

		assertEquals(OperationStatus.BUY_OK, result.getStatus());
		assertNotNull(result.getData());

		BuyResponse buyResponse = result.getData();
		assertEquals(50, buyResponse.getCoins());
		assertEquals(drawnCards, buyResponse.getCards());
		assertNotNull(buyResponse.getCollection());

		ArgumentCaptor<Bson> updateCaptor = ArgumentCaptor.forClass(Bson.class);
		verify(mockUsersCollection).updateOne(any(Bson.class), updateCaptor.capture());

		BsonDocument updateBson = updateCaptor.getValue().toBsonDocument(BsonDocument.class,
				MongoClientSettings.getDefaultCodecRegistry());
		BsonDocument setDoc = updateBson.getDocument("$set");

		assertEquals(50, setDoc.getInt32("coins").getValue());
		BsonDocument cardsBson = setDoc.getDocument("collection").getDocument("cards");
		assertEquals(2, cardsBson.getInt32("10").getValue());
		assertEquals(1, cardsBson.getInt32("25").getValue());
	}

}