package thearchis.server.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.MockedStatic;
import org.mockito.junit.jupiter.MockitoExtension;

import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.message.response.DeckBuilderResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

@ExtendWith(MockitoExtension.class)
class DeckBuilderRepositoryTest {

	@Mock
	private MongoDBManager mockDbManager;
	@Mock
	private MongoCollection<Document> mockUsersCollection;
	@Mock
	private FindIterable<Document> mockFindIterable;

	private DeckBuilderRepository deckBuilderRepository;

	@BeforeEach
	void setUp() {
		deckBuilderRepository = new DeckBuilderRepository(mockDbManager, new DocumentMapper());
		lenient().when(mockDbManager.getUsersCollection()).thenReturn(mockUsersCollection);
		lenient().when(mockUsersCollection.find(any(Bson.class))).thenReturn(mockFindIterable);
		lenient().when(mockFindIterable.projection(any(Bson.class))).thenReturn(mockFindIterable);
	}

	private MockedStatic<MasterSet> stubMasterSet(HeroName hero) {
		MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class);
		MasterSet mockMasterSet = mock(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);

		Card mockCard = mock(Card.class);
		when(mockCard.getHero()).thenReturn(hero);
		when(mockCard.getRarity()).thenReturn(CardRarity.COMMON);
		when(mockMasterSet.getCardById(anyInt())).thenReturn(mockCard);
		return mockedMasterSet;
	}

	private Document buildDeckDoc(HeroName hero, boolean battleDeck, int cardId, int quantity) {
		return new Document().append("hero", hero.name()).append("battleDeck", battleDeck).append("cards",
				new Document(String.valueOf(cardId), quantity));
	}

	private Document build30CardDeckDoc(HeroName hero, boolean battleDeck) {
		Document cardsDoc = new Document();
		for (int id = 1; id <= 15; id++) {
			cardsDoc.append(String.valueOf(id), 2);
		}
		return new Document().append("hero", hero.name()).append("battleDeck", battleDeck).append("cards", cardsDoc);
	}

	private Document buildOwnedCardsDoc(int maxCardId, int quantity) {
		Document cardsDoc = new Document();
		for (int id = 1; id <= maxCardId; id++) {
			cardsDoc.append(String.valueOf(id), quantity);
		}
		return cardsDoc;
	}

	private Deck buildValidDeck(HeroName hero, int cardId, int copies, boolean battleDeck) {
		Deck deck = new Deck(hero);
		for (int i = 0; i < copies; i++) {
			deck.addCard(cardId);
		}
		deck.setBattleDeck(battleDeck);
		return deck;
	}

	@Test
	@DisplayName("getDeckBuilderData: rifiuta nickname null o vuoto senza toccare il DB")
	void testGetDeckBuilderDataInvalidNickname() {
		OperationResult<DeckBuilderResponse> nullResult = deckBuilderRepository.getDeckBuilderData(null);
		assertEquals(OperationStatus.BAD_REQUEST, nullResult.getStatus());
		assertNull(nullResult.getData());

		OperationResult<DeckBuilderResponse> blankResult = deckBuilderRepository.getDeckBuilderData("   ");
		assertEquals(OperationStatus.BAD_REQUEST, blankResult.getStatus());
		assertNull(blankResult.getData());

		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("getDeckBuilderData: rifiuta se l'utente non viene trovato")
	void testGetDeckBuilderDataUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("UnknownUser");

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("getDeckBuilderData: restituisce DB_ERROR se il campo 'deckList' manca o ha tipo errato")
	void testGetDeckBuilderDataCorruptedDocument() {
		Document missingDeckListDoc = new Document().append("nickname", "user");
		Document wrongTypeDeckListDoc = new Document().append("nickname", "user").append("deckList", "not_a_list");

		for (Document doc : List.of(missingDeckListDoc, wrongTypeDeckListDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("user");
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
	}

	@Test
	@DisplayName("getDeckBuilderData: gestisce ClassCastException su elementi non Document dentro deckList")
	void testGetDeckBuilderDataDeckListElementClassCastExceptionReturnsDbError() {
		Document userDoc = new Document().append("nickname", "user").append("deckList", List.of("not_a_doc"));
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("user");

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("getDeckBuilderData: restituisce DB_ERROR se fromDocToDeckList restituisce null")
	void testGetDeckBuilderDataNullMappedDeckListReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Document userDoc = new Document().append("nickname", "user").append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.getDeckBuilderData("user");

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("getDeckBuilderData: recupera con successo una lista vuota di mazzi")
	void testGetDeckBuilderDataEmptyDeckListSuccess() {
		Document userDoc = new Document().append("nickname", "NewUser").append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("NewUser");

		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
		assertNotNull(result.getData());
		assertNotNull(result.getData().getDeckList());
		assertEquals(HeroName.getNumberOfPlayableHeroes(), result.getData().getDeckList().getDecks().size());
	}

	@Test
	@DisplayName("getDeckBuilderData: recupera e mappa correttamente i mazzi dell'utente")
	void testGetDeckBuilderDataSuccess() {
		HeroName targetHero = HeroName.BRAKKAR;
		Document deckDoc = buildDeckDoc(targetHero, false, 101, 2);
		Document userDoc = new Document().append("nickname", "ExistingUser").append("deckList", List.of(deckDoc));
		when(mockFindIterable.first()).thenReturn(userDoc);

		try (MockedStatic<MasterSet> ignored = stubMasterSet(targetHero)) {
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("ExistingUser");

			assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
			assertNotNull(result.getData());
			Deck foundDeck = result.getData().getDeckList().getDeckByHero(targetHero);
			assertNotNull(foundDeck);
			assertEquals(2, foundDeck.getCards().get(101));
		}
	}

	@Test
	@DisplayName("getDeckBuilderData: gestisce MongoException restituendo DB_ERROR")
	void testGetDeckBuilderDataMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("user");

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("modifyDeck: rifiuta parametri non validi senza toccare il DB")
	void testModifyDeckInvalidParams() {
		Deck validDeck = new Deck(HeroName.BRAKKAR);

		assertEquals(OperationStatus.BAD_REQUEST, deckBuilderRepository.modifyDeck(null, validDeck).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, deckBuilderRepository.modifyDeck("   ", validDeck).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, deckBuilderRepository.modifyDeck("user", null).getStatus());

		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: rifiuta se l'utente non viene trovato")
	void testModifyDeckUserNotFound() {
		Deck deck = new Deck(HeroName.BRAKKAR);
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("UnknownUser", deck);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se collection o deckList mancano o hanno tipo errato")
	void testModifyDeckCorruptedDocument() {
		Deck deck = new Deck(HeroName.BRAKKAR);

		Document missingCollectionDoc = new Document().append("nickname", "user").append("deckList",
				Collections.emptyList());
		Document wrongTypeCollectionDoc = new Document().append("nickname", "user")
				.append("collection", "not_a_document").append("deckList", Collections.emptyList());
		Document missingDeckListDoc = new Document().append("nickname", "user").append("collection",
				new Document("dust", 0).append("cards", new Document()));
		Document wrongTypeDeckListDoc = new Document().append("nickname", "user")
				.append("collection", new Document("dust", 0).append("cards", new Document()))
				.append("deckList", "not_a_list");

		for (Document doc : List.of(missingCollectionDoc, wrongTypeCollectionDoc, missingDeckListDoc,
				wrongTypeDeckListDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}

		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se collection mappata è null")
	void testModifyDeckNullMappedCollectionReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Deck deck = new Deck(HeroName.BRAKKAR);
		Document collectionDoc = new Document("dust", 0).append("cards", new Document());
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc)
				.append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToCollection(collectionDoc)).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se deckList mappata è null")
	void testModifyDeckNullMappedDeckListReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Deck deck = new Deck(HeroName.BRAKKAR);
		Document collectionDoc = new Document("dust", 0).append("cards", new Document());
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc)
				.append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToCollection(collectionDoc)).thenReturn(new Collection(0));
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: rifiuta deck non valido (deck.isValid() == false) e restituisce DeckList corrente")
	void testModifyDeckInvalidDeckReturnsDeckNotValidWithCurrentDeckList() {
		Deck invalidDeck = mock(Deck.class);
		when(invalidDeck.getHero()).thenReturn(HeroName.BRAKKAR);
		when(invalidDeck.isValid()).thenReturn(false);

		Document collectionDoc = new Document("dust", 0).append("cards", new Document("101", 3));
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc)
				.append("deckList", List.of(buildDeckDoc(HeroName.BRAKKAR, false, 101, 1)));
		when(mockFindIterable.first()).thenReturn(userDoc);

		try (MockedStatic<MasterSet> ignored = stubMasterSet(HeroName.BRAKKAR)) {
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", invalidDeck);

			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			assertNotNull(result.getData());
			assertEquals(1, result.getData().getDeckList().getDeckByHero(HeroName.BRAKKAR).getCards().get(101));
			verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
		}
	}

	@Test
	@DisplayName("modifyDeck: rifiuta se l'utente non possiede abbastanza copie di una carta")
	void testModifyDeckInsufficientCardQuantity() {
		try (MockedStatic<MasterSet> ignored = stubMasterSet(HeroName.BRAKKAR)) {
			Deck deck = buildValidDeck(HeroName.BRAKKAR, 101, 2, false);

			Document collectionDoc = new Document("dust", 0).append("cards", new Document("101", 1));
			Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc)
					.append("deckList", Collections.emptyList());
			when(mockFindIterable.first()).thenReturn(userDoc);

			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);

			assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
			assertNotNull(result.getData());
			assertNotNull(result.getData().getDeckList());
			verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
		}
	}

	@Test
	@DisplayName("modifyDeck: rifiuta se deck.getCards() o collection.getCards() è null")
	void testModifyDeckNullCardMapsReturnsDeckNotValid() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Document userDoc = new Document().append("nickname", "user")
				.append("collection", new Document("dust", 0).append("cards", new Document()))
				.append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(new DeckList());

		Deck deckWithNullCards = mock(Deck.class);
		when(deckWithNullCards.getHero()).thenReturn(HeroName.BRAKKAR);
		when(deckWithNullCards.isValid()).thenReturn(true);
		when(deckWithNullCards.getCards()).thenReturn(null);

		Collection collectionWithNullCards = mock(Collection.class);
		when(collectionWithNullCards.getCards()).thenReturn(null);
		when(mockMapper.fromDocToCollection(any(Document.class))).thenReturn(collectionWithNullCards);

		OperationResult<DeckBuilderResponse> result1 = repoWithMockMapper.modifyDeck("user", deckWithNullCards);
		assertEquals(OperationStatus.DECK_NOT_VALID, result1.getStatus());
		assertNotNull(result1.getData());

		Collection validCollection = mock(Collection.class);
		when(validCollection.getCards()).thenReturn(Map.of(101, 2));
		when(mockMapper.fromDocToCollection(any(Document.class))).thenReturn(validCollection);

		OperationResult<DeckBuilderResponse> result2 = repoWithMockMapper.modifyDeck("user", deckWithNullCards);
		assertEquals(OperationStatus.DECK_NOT_VALID, result2.getStatus());
		assertNotNull(result2.getData());

		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: aggiorna il mazzo esistente, imposta battleDeck a false e salva su DB")
	void testModifyDeckReplaceExistingDeckSuccess() {
		try (MockedStatic<MasterSet> ignored = stubMasterSet(HeroName.BRAKKAR)) {
			Deck modifiedDeck = buildValidDeck(HeroName.BRAKKAR, 101, 2, true);

			List<Document> initialDeckList = new ArrayList<>();
			initialDeckList.add(buildDeckDoc(HeroName.BRAKKAR, true, 101, 1));
			initialDeckList.add(buildDeckDoc(HeroName.MALAKOR, false, 201, 1));

			Document collectionDoc = new Document("dust", 0).append("cards",
					new Document().append("101", 2).append("201", 1));
			Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc)
					.append("deckList", initialDeckList);
			when(mockFindIterable.first()).thenReturn(userDoc);

			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", modifiedDeck);

			assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
			assertNotNull(result.getData());
			Deck updatedBrakkarDeck = result.getData().getDeckList().getDeckByHero(HeroName.BRAKKAR);
			assertNotNull(updatedBrakkarDeck);
			assertEquals(2, updatedBrakkarDeck.getCards().get(101));
			assertEquals(false, updatedBrakkarDeck.isBattleDeck());
			assertEquals(false, modifiedDeck.isBattleDeck());

			verify(mockUsersCollection).updateOne(any(Bson.class), any(Bson.class));
		}
	}

	@Test
	@DisplayName("modifyDeck: con collezione sufficiente e deck valido salva e restituisce MODIFYDECK_OK")
	void testModifyDeckWithOwnedCardsSuccess() {
		try (MockedStatic<MasterSet> ignored = stubMasterSet(HeroName.BRAKKAR)) {
			Deck newDeck = buildValidDeck(HeroName.BRAKKAR, 1, 2, false);
			Document collectionDoc = new Document("dust", 0).append("cards", buildOwnedCardsDoc(15, 2));
			Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc)
					.append("deckList", Collections.emptyList());
			when(mockFindIterable.first()).thenReturn(userDoc);

			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", newDeck);

			assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
			assertNotNull(result.getData());
			assertEquals(2, result.getData().getDeckList().getDeckByHero(HeroName.BRAKKAR).getCards().get(1));
			verify(mockUsersCollection).updateOne(any(Bson.class), any(Bson.class));
		}
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se fromDeckListToDoc restituisce null")
	void testModifyDeckNullSerializedDeckListReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Deck deck = new Deck(HeroName.BRAKKAR);
		Document userDoc = new Document().append("nickname", "user")
				.append("collection", new Document("dust", 0).append("cards", new Document()))
				.append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToCollection(any(Document.class))).thenReturn(new Collection(0));
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(new DeckList());
		when(mockMapper.fromDeckListToDoc(any(DeckList.class))).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: gestisce ClassCastException durante la serializzazione restituendo DB_ERROR")
	void testModifyDeckSerializeClassCastExceptionReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Deck deck = new Deck(HeroName.BRAKKAR);
		Document userDoc = new Document().append("nickname", "user")
				.append("collection", new Document("dust", 0).append("cards", new Document()))
				.append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToCollection(any(Document.class))).thenReturn(new Collection(0));
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(new DeckList());
		when(mockMapper.fromDeckListToDoc(any(DeckList.class)))
				.thenThrow(new ClassCastException("Serialization failed"));

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: gestisce MongoException restituendo DB_ERROR")
	void testModifyDeckMongoExceptionReturnsDbError() {
		Deck deck = new Deck(HeroName.BRAKKAR);
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("setBattleDeck: rifiuta parametri non validi senza toccare il DB")
	void testSetBattleDeckInvalidParams() {
		assertEquals(OperationStatus.BAD_REQUEST,
				deckBuilderRepository.setBattleDeck(null, HeroName.BRAKKAR).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST,
				deckBuilderRepository.setBattleDeck("   ", HeroName.BRAKKAR).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, deckBuilderRepository.setBattleDeck("user", null).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST,
				deckBuilderRepository.setBattleDeck("user", HeroName.NONE).getStatus());

		verify(mockUsersCollection, never()).find(any(Bson.class));
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("setBattleDeck: rifiuta se l'utente non viene trovato")
	void testSetBattleDeckUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.setBattleDeck("UnknownUser",
				HeroName.BRAKKAR);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("setBattleDeck: restituisce DB_ERROR se deckList manca o ha tipo errato")
	void testSetBattleDeckCorruptedDocument() {
		Document missingDeckListDoc = new Document().append("nickname", "user");
		Document wrongTypeDeckListDoc = new Document().append("nickname", "user").append("deckList", "not_a_list");

		for (Document doc : List.of(missingDeckListDoc, wrongTypeDeckListDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.setBattleDeck("user", HeroName.BRAKKAR);
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("setBattleDeck: restituisce DB_ERROR se deckList mappata è null")
	void testSetBattleDeckNullMappedDeckListReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		Document userDoc = new Document().append("nickname", "user").append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.setBattleDeck("user", HeroName.BRAKKAR);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("setBattleDeck: restituisce BATTLEDECK_NOT_VALID se il mazzo non è pronto per la battaglia")
	void testSetBattleDeckNotReady() {
		try (MockedStatic<MasterSet> ignored = stubMasterSet(HeroName.BRAKKAR)) {
			List<Document> deckListDoc = List.of(buildDeckDoc(HeroName.BRAKKAR, false, 101, 2));
			Document userDoc = new Document().append("nickname", "user").append("deckList", deckListDoc);
			when(mockFindIterable.first()).thenReturn(userDoc);

			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.setBattleDeck("user", HeroName.BRAKKAR);

			assertEquals(OperationStatus.BATTLEDECK_NOT_VALID, result.getStatus());
			assertNull(result.getData());
			verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
		}
	}

	@Test
	@DisplayName("setBattleDeck: restituisce DB_ERROR se fromDeckListToDoc restituisce null")
	void testSetBattleDeckNullSerializedDeckListReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		DeckList deckList = mock(DeckList.class);
		when(deckList.useAsBattleDeck(HeroName.BRAKKAR)).thenReturn(true);

		Document userDoc = new Document().append("nickname", "user").append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(deckList);
		when(mockMapper.fromDeckListToDoc(deckList)).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.setBattleDeck("user", HeroName.BRAKKAR);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("setBattleDeck: gestisce ClassCastException durante la serializzazione restituendo DB_ERROR")
	void testSetBattleDeckSerializeClassCastExceptionReturnsDbError() {
		DocumentMapper mockMapper = mock(DocumentMapper.class);
		DeckBuilderRepository repoWithMockMapper = new DeckBuilderRepository(mockDbManager, mockMapper);

		DeckList deckList = mock(DeckList.class);
		when(deckList.useAsBattleDeck(HeroName.BRAKKAR)).thenReturn(true);

		Document userDoc = new Document().append("nickname", "user").append("deckList", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);
		when(mockMapper.fromDocToDeckList(Collections.emptyList())).thenReturn(deckList);
		when(mockMapper.fromDeckListToDoc(deckList)).thenThrow(new ClassCastException("Serialize error"));

		OperationResult<DeckBuilderResponse> result = repoWithMockMapper.setBattleDeck("user", HeroName.BRAKKAR);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("setBattleDeck: aggiorna il flag battleDeck su DB e restituisce BATTLEDECK_OK")
	void testSetBattleDeckSuccess() {
		try (MockedStatic<MasterSet> ignored = stubMasterSet(HeroName.BRAKKAR)) {
			List<Document> deckListDoc = new ArrayList<>();
			deckListDoc.add(build30CardDeckDoc(HeroName.BRAKKAR, false));
			deckListDoc.add(build30CardDeckDoc(HeroName.MALAKOR, true));

			Document userDoc = new Document().append("nickname", "user").append("deckList", deckListDoc);
			when(mockFindIterable.first()).thenReturn(userDoc);

			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.setBattleDeck("user", HeroName.BRAKKAR);

			assertEquals(OperationStatus.BATTLEDECK_OK, result.getStatus());
			assertNotNull(result.getData());
			DeckList updatedDeckList = result.getData().getDeckList();
			assertTrue(updatedDeckList.getDeckByHero(HeroName.BRAKKAR).isBattleDeck());
			assertEquals(false, updatedDeckList.getDeckByHero(HeroName.MALAKOR).isBattleDeck());
			verify(mockUsersCollection).updateOne(any(Bson.class), any(Bson.class));
		}
	}

	@Test
	@DisplayName("setBattleDeck: gestisce MongoException restituendo DB_ERROR")
	void testSetBattleDeckMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.setBattleDeck("user", HeroName.BRAKKAR);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}
}