package thearchis.server.db;

import com.mongodb.MongoClientSettings;
import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;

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

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.card.Spell;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;

@ExtendWith(MockitoExtension.class)
class CollectionRepositoryTest {

	@Mock
	private MongoDBManager mockDbManager;
	@Mock
	private MongoCollection<Document> mockUsersCollection;
	@Mock
	private FindIterable<Document> mockFindIterable;
	@Mock
	private MasterSet mockMasterSet;

	private MockedStatic<MasterSet> mockedMasterSet;
	private CollectionRepository collectionRepository;

	@BeforeEach
	void setUp() {
		mockedMasterSet = mockStatic(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);

		collectionRepository = new CollectionRepository(mockDbManager, new DocumentMapper());
		lenient().when(mockDbManager.getUsersCollection()).thenReturn(mockUsersCollection);
		lenient().when(mockUsersCollection.find(any(Bson.class))).thenReturn(mockFindIterable);
	}

	@AfterEach
	void tearDown() {
		mockedMasterSet.close();
	}

	private Card dummyCard(int id) {
		return new Spell(id, "Card-" + id, 2, CardRarity.COMMON, HeroName.AETHELGARD, CardSet.BASE_SET, "desc", false);
	}

	@Test
	@DisplayName("getUserCollection: rifiuta nickname null o vuoto")
	void testGetUserCollectionInvalidNickname() {
		assertEquals(OperationStatus.BAD_REQUEST, collectionRepository.getUserCollection(null).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, collectionRepository.getUserCollection("   ").getStatus());

		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("getUserCollection: rifiuta se l'utente non viene trovato")
	void testGetUserCollectionUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<Collection> result = collectionRepository.getUserCollection("UnknownUser");

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("getUserCollection: restituisce DB_ERROR se il campo collection/cards manca o ha tipo errato")
	void testGetUserCollectionCorruptedDocument() {
		Document missingCollectionDoc = new Document().append("nickname", "nick");
		Document wrongTypeCollectionDoc = new Document().append("nickname", "nick").append("collection", "invalid");
		Document missingCardsDoc = new Document().append("nickname", "nick").append("collection",
				new Document().append("dust", 50));

		List<Document> corruptedDocs = List.of(missingCollectionDoc, wrongTypeCollectionDoc, missingCardsDoc);

		for (Document doc : corruptedDocs) {
			when(mockFindIterable.first()).thenReturn(doc);
			assertEquals(OperationStatus.DB_ERROR, collectionRepository.getUserCollection("nick").getStatus());
		}
	}

	@Test
	@DisplayName("getUserCollection: recupera con successo la collezione dell'utente")
	void testGetUserCollectionSuccess() {
		when(mockMasterSet.getCardById(101)).thenReturn(dummyCard(101));
		when(mockMasterSet.getCardById(102)).thenReturn(dummyCard(102));

		Document fakeCardsDoc = new Document().append("101", 2).append("102", 1);
		Document fakeCollectionDoc = new Document().append("dust", 75).append("cards", fakeCardsDoc);
		Document fakeUserDoc = new Document().append("nickname", "Existinguser").append("collection",
				fakeCollectionDoc);

		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<Collection> result = collectionRepository.getUserCollection("Existinguser");

		assertEquals(OperationStatus.COLLECTION_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals(75, result.getData().getDust());
		assertEquals(2, result.getData().getCardQuantity(101));
		assertEquals(1, result.getData().getCardQuantity(102));
	}

	@Test
	@DisplayName("craftCard: fallito per nickname null o vuoto")
	void testCraftInvalidNickname() {
		assertEquals(OperationStatus.BAD_REQUEST, collectionRepository.craftCard(null, 101, 100).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, collectionRepository.craftCard("   ", 101, 100).getStatus());

		verify(mockUsersCollection, never()).find(any(Bson.class));
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("craftCard: fallito se l'utente non esiste nel database")
	void testCraftUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<Collection> result = collectionRepository.craftCard("Unknownuser", 101, 100);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("craftCard: restituisce DB_ERROR se collection/cards manca o ha tipo errato")
	void testCraftCorruptedDocument() {
		Document missingCollectionDoc = new Document().append("nickname", "userOne");
		Document missingCardsDoc = new Document().append("nickname", "userOne").append("collection",
				new Document().append("dust", 100));
		Document invalidDustDoc = new Document().append("nickname", "userOne").append("collection",
				new Document().append("dust", "nonUnNumero").append("cards", new Document()));

		for (Document doc : List.of(missingCollectionDoc, missingCardsDoc, invalidDustDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			assertEquals(OperationStatus.DB_ERROR, collectionRepository.craftCard("userOne", 101, 100).getStatus());
		}
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("craftCard: fallito se la polvere è insufficiente")
	void testCraftCardNotEnoughDust() {
		Document fakeUserDoc = new Document().append("nickname", "userOne").append("collection",
				new Document().append("dust", 20).append("cards", new Document()));

		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<Collection> result = collectionRepository.craftCard("userOne", 101, 100);

		assertEquals(OperationStatus.NOT_ENOUGH_DUST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("craftCard: scala dust, aggiunge carta e aggiorna MongoDB tramite read-modify-write")
	void testCraftCardSuccess() {
		when(mockMasterSet.getCardById(101)).thenReturn(dummyCard(101));

		Document fakeUserDoc = new Document().append("nickname", "userOne").append("collection",
				new Document().append("dust", 150).append("cards", new Document()));
		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<Collection> result = collectionRepository.craftCard("userOne", 101, 100);

		assertEquals(OperationStatus.CRAFT_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals(50, result.getData().getDust());
		assertEquals(1, result.getData().getCardQuantity(101));

		ArgumentCaptor<Bson> updateCaptor = ArgumentCaptor.forClass(Bson.class);
		verify(mockUsersCollection).updateOne(any(Bson.class), updateCaptor.capture());

		BsonDocument updateBson = updateCaptor.getValue().toBsonDocument(BsonDocument.class,
				MongoClientSettings.getDefaultCodecRegistry());
		BsonDocument collectionBson = updateBson.getDocument("$set").getDocument("collection");

		assertEquals(50, collectionBson.getInt32("dust").getValue());
		assertEquals(1, collectionBson.getDocument("cards").getInt32("101").getValue());
	}

	@Test
	@DisplayName("disenchantCard: fallito per nickname null o vuoto")
	void testDisenchantInvalidNickname() {
		assertEquals(OperationStatus.BAD_REQUEST, collectionRepository.disenchantCard(null, 101, 20).getStatus());
		assertEquals(OperationStatus.BAD_REQUEST, collectionRepository.disenchantCard("   ", 101, 20).getStatus());

		verify(mockUsersCollection, never()).find(any(Bson.class));
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("disenchantCard: fallito se l'utente non esiste nel database")
	void testDisenchantUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<User> result = collectionRepository.disenchantCard("Unknownuser", 101, 20);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("disenchantCard: restituisce DB_ERROR se collection/cards/deckList manca o ha tipo errato")
	void testDisenchantCorruptedDocument() {
		Document missingCollectionDoc = new Document().append("nickname", "userOne").append("deckList", List.of());
		Document missingCardsDoc = new Document().append("nickname", "userOne")
				.append("collection", new Document().append("dust", 10)).append("deckList", List.of());
		Document missingDeckListDoc = new Document().append("nickname", "userOne").append("collection",
				new Document().append("dust", 10).append("cards", new Document()));

		for (Document doc : List.of(missingCollectionDoc, missingCardsDoc, missingDeckListDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			assertEquals(OperationStatus.DB_ERROR, collectionRepository.disenchantCard("userOne", 101, 20).getStatus());
		}
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("disenchantCard: fallito se la carta non è posseduta nella collezione")
	void testDisenchantCardNotOwned() {
		Document fakeUserDoc = new Document().append("nickname", "userOne")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("deckList", List.of());

		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<User> result = collectionRepository.disenchantCard("userOne", 101, 20);

		assertEquals(OperationStatus.CARD_NOT_OWNED, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("disenchantCard: restituisce DB_ERROR se alterDust fallisce (es. overflow)")
	void testDisenchantDustOverflowReturnsDbError() {
		when(mockMasterSet.getCardById(101)).thenReturn(dummyCard(101));

		Document fakeUserDoc = new Document().append("nickname", "userOne").append("collection",
				new Document().append("dust", Integer.MAX_VALUE).append("cards", new Document().append("101", 1)))
				.append("deckList", List.of());
		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<User> result = collectionRepository.disenchantCard("userOne", 101, 20);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("disenchantCard: decrementa o rimuove l'ultima copia, allinea i mazzi, accredita dust e aggiorna MongoDB")
	void testDisenchantCardSuccess() {
		when(mockMasterSet.getCardById(101)).thenReturn(dummyCard(101));

		Document deckDoc = new Document().append("hero", HeroName.AETHELGARD.name()).append("battleDeck", true)
				.append("cards", new Document().append("101", 2));

		Document twoCopiesDoc = new Document().append("nickname", "userOne")
				.append("collection",
						new Document().append("dust", 10).append("cards", new Document().append("101", 2)))
				.append("deckList", List.of(deckDoc));
		Document oneCopyDoc = new Document().append("nickname", "userOne")
				.append("collection",
						new Document().append("dust", 30).append("cards", new Document().append("101", 1)))
				.append("deckList", List.of(deckDoc));

		when(mockFindIterable.first()).thenReturn(twoCopiesDoc).thenReturn(oneCopyDoc);

		OperationResult<User> resultDecrement = collectionRepository.disenchantCard("userOne", 101, 20);
		assertEquals(OperationStatus.DISENCHANT_OK, resultDecrement.getStatus());
		assertNotNull(resultDecrement.getData());
		assertEquals(30, resultDecrement.getData().getCollection().getDust());
		assertEquals(1, resultDecrement.getData().getCollection().getCardQuantity(101));
		var aethelgardDeckAfterFirst = resultDecrement.getData().getDeckList().getDeckByHero(HeroName.AETHELGARD);
		assertEquals(1, aethelgardDeckAfterFirst.getCards().get(101));
		assertFalse(aethelgardDeckAfterFirst.isBattleDeck());

		OperationResult<User> resultRemove = collectionRepository.disenchantCard("userOne", 101, 20);
		assertEquals(OperationStatus.DISENCHANT_OK, resultRemove.getStatus());
		assertNotNull(resultRemove.getData());
		assertEquals(50, resultRemove.getData().getCollection().getDust());
		assertEquals(0, resultRemove.getData().getCollection().getCardQuantity(101));
		var aethelgardDeckAfterSecond = resultRemove.getData().getDeckList().getDeckByHero(HeroName.AETHELGARD);
		assertFalse(aethelgardDeckAfterSecond.getCards().containsKey(101));
		assertFalse(aethelgardDeckAfterSecond.isBattleDeck());

		verify(mockUsersCollection, times(2)).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("Gestisce MongoException restituendo DB_ERROR su tutte le operazioni")
	void testMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		assertEquals(OperationStatus.DB_ERROR, collectionRepository.getUserCollection("userOne").getStatus());
		assertEquals(OperationStatus.DB_ERROR, collectionRepository.craftCard("userOne", 101, 100).getStatus());
		assertEquals(OperationStatus.DB_ERROR, collectionRepository.disenchantCard("userOne", 101, 20).getStatus());
	}

}