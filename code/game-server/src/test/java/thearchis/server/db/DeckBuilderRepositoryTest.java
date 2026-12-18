package thearchis.server.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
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
	@DisplayName("getDeckBuilderData: restituisce DB_ERROR se il campo 'decks' manca o ha tipo errato")
	void testGetDeckBuilderDataCorruptedDocument() {
		Document missingDecksDoc = new Document().append("nickname", "user");
		Document wrongTypeDecksDoc = new Document().append("nickname", "user").append("decks", "not_a_list");

		for (Document doc : List.of(missingDecksDoc, wrongTypeDecksDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("user");
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}
	}

	@Test
	@DisplayName("getDeckBuilderData: recupera con successo una lista vuota di mazzi")
	void testGetDeckBuilderDataEmptyDecksSuccess() {
		Document userDoc = new Document().append("nickname", "NewUser").append("decks", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("NewUser");

		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
		assertNotNull(result.getData());
		assertNotNull(result.getData().getDeckList());
		assertEquals(HeroName.values().length - 1, result.getData().getDeckList().getDecks().size());
	}

	@Test
	@DisplayName("getDeckBuilderData: recupera e mappa correttamente i mazzi dell'utente")
	void testGetDeckBuilderDataSuccess() {
		Document deckCardsDoc = new Document().append("101", 2).append("102", 1);
		Document deckDoc = new Document().append("hero", HeroName.values()[0].name()).append("cards", deckCardsDoc);
		Document userDoc = new Document().append("nickname", "ExistingUser").append("decks", List.of(deckDoc));

		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("ExistingUser");

		assertEquals(OperationStatus.DECKBUILDER_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals(HeroName.values().length - 1, result.getData().getDeckList().getDecks().size());
		Deck foundDeck = result.getData().getDeckList().getDecks().stream()
				.filter(d -> d.getHero() == HeroName.values()[0]).findFirst().orElseThrow();
		assertEquals(HeroName.values()[0], foundDeck.getHero());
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
		Map<Integer, Integer> cards = new HashMap<>();
		Deck validDeck = new Deck(HeroName.BRAKKAR, cards);

		OperationResult<DeckBuilderResponse> nullNickResult = deckBuilderRepository.modifyDeck(null, validDeck);
		assertEquals(OperationStatus.BAD_REQUEST, nullNickResult.getStatus());
		assertNull(nullNickResult.getData());

		OperationResult<DeckBuilderResponse> blankNickResult = deckBuilderRepository.modifyDeck("   ", validDeck);
		assertEquals(OperationStatus.BAD_REQUEST, blankNickResult.getStatus());
		assertNull(blankNickResult.getData());

		OperationResult<DeckBuilderResponse> nullDeckResult = deckBuilderRepository.modifyDeck("user", null);
		assertEquals(OperationStatus.BAD_REQUEST, nullDeckResult.getStatus());
		assertNull(nullDeckResult.getData());

		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: rifiuta se l'utente non viene trovato")
	void testModifyDeckUserNotFound() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.BRAKKAR, cards);
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("UnknownUser", deck);

		assertEquals(OperationStatus.BAD_REQUEST, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se il documento utente ha collection o decks mancanti o corrotti")
	void testModifyDeckCorruptedDocument() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Document missingCollectionDoc = new Document().append("nickname", "user").append("decks",
				Collections.emptyList());
		Document missingDecksDoc = new Document().append("nickname", "user").append("collection",
				new Document().append("cards", new Document()));
		Document wrongTypeDecksDoc = new Document().append("nickname", "user")
				.append("collection", new Document().append("cards", new Document())).append("decks", "not_a_list");

		for (Document doc : List.of(missingCollectionDoc, missingDecksDoc, wrongTypeDecksDoc)) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
			assertNull(result.getData());
		}

		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: rifiuta se l'utente non possiede abbastanza copie di una carta")
	void testModifyDeckInsufficientCardQuantity() {
		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(101, 2);
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Document collectionDoc = new Document().append("cards", new Document().append("101", 1));
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc).append("decks",
				Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);

		assertEquals(OperationStatus.DECK_NOT_VALID, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: aggiorna il mazzo esistente dello stesso eroe, imposta battleDeck a false e salva su DB")
	void testModifyDeckReplaceExistingDeckSuccess() {
		Map<Integer, Integer> newCards = new HashMap<>();
		newCards.put(101, 2);
		Deck modifiedDeck = new Deck(HeroName.BRAKKAR, newCards);
		modifiedDeck.setBattleDeck(true);

		Document oldBrakkarDeckDoc = new Document().append("hero", HeroName.BRAKKAR.name()).append("battleDeck", true)
				.append("cards", new Document().append("101", 1));
		Document malakorDeckDoc = new Document().append("hero", HeroName.MALAKOR.name()).append("battleDeck", false)
				.append("cards", new Document().append("201", 1));

		List<Document> initialDecks = new ArrayList<>();
		initialDecks.add(oldBrakkarDeckDoc);
		initialDecks.add(malakorDeckDoc);

		Document collectionDoc = new Document().append("cards", new Document().append("101", 2).append("201", 1));
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc).append("decks",
				initialDecks);
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", modifiedDeck);

		assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals(HeroName.values().length - 1, result.getData().getDeckList().getDecks().size());

		Deck updatedBrakkarDeck = result.getData().getDeckList().getDecks().stream()
				.filter(d -> d.getHero() == HeroName.BRAKKAR).findFirst().orElseThrow();
		assertEquals(2, updatedBrakkarDeck.getCards().get(101));
		assertEquals(false, updatedBrakkarDeck.isBattleDeck());
		assertEquals(false, modifiedDeck.isBattleDeck());

		verify(mockUsersCollection).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se collection non è un Document valido")
	void testModifyDeckInvalidCollectionTypeReturnsDbError() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Document userDoc = new Document().append("nickname", "user").append("collection", "not_a_document")
				.append("decks", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: restituisce DB_ERROR se collection non è mappabile")
	void testModifyDeckUnparseableCollectionReturnsDbError() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.BRAKKAR, cards);

		Document userDoc = new Document().append("nickname", "user").append("collection", new Document())
				.append("decks", Collections.emptyList());
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
		verify(mockUsersCollection, never()).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: ignora duplicati dello stesso eroe e mazzi null nella lista esistente")
	void testModifyDeckDuplicateHeroDecksAndNullEntries() {
		Map<Integer, Integer> newCards = new HashMap<>();
		newCards.put(101, 2);
		Deck modifiedDeck = new Deck(HeroName.BRAKKAR, newCards);

		Document firstBrakkarDeckDoc = new Document().append("hero", HeroName.BRAKKAR.name()).append("battleDeck", true)
				.append("cards", new Document().append("101", 1));
		Document duplicateBrakkarDeckDoc = new Document().append("hero", HeroName.BRAKKAR.name())
				.append("battleDeck", false).append("cards", new Document().append("101", 1));

		List<Document> initialDecks = new ArrayList<>();
		initialDecks.add(null);
		initialDecks.add(firstBrakkarDeckDoc);
		initialDecks.add(duplicateBrakkarDeckDoc);

		Document collectionDoc = new Document().append("cards", new Document().append("101", 2));
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc).append("decks",
				initialDecks);
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", modifiedDeck);

		assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
		assertNotNull(result.getData());
		verify(mockUsersCollection).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: aggiunge un nuovo mazzo se non esiste per l'eroe indicato")
	void testModifyDeckAddNewDeckSuccess() {
		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(101, 1);
		Deck newDeck = new Deck(HeroName.BRAKKAR, cards);

		Document collectionDoc = new Document().append("cards", new Document().append("101", 2));
		Document userDoc = new Document().append("nickname", "user").append("collection", collectionDoc).append("decks",
				new ArrayList<>());
		when(mockFindIterable.first()).thenReturn(userDoc);

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", newDeck);

		assertEquals(OperationStatus.MODIFYDECK_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals(HeroName.values().length - 1, result.getData().getDeckList().getDecks().size());
		Deck addedDeck = result.getData().getDeckList().getDecks().stream().filter(d -> d.getHero() == HeroName.BRAKKAR)
				.findFirst().orElseThrow();
		assertEquals(HeroName.BRAKKAR, addedDeck.getHero());
		assertEquals(false, addedDeck.isBattleDeck());

		verify(mockUsersCollection).updateOne(any(Bson.class), any(Bson.class));
	}

	@Test
	@DisplayName("modifyDeck: gestisce MongoException restituendo DB_ERROR")
	void testModifyDeckMongoExceptionReturnsDbError() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.BRAKKAR, cards);
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.modifyDeck("user", deck);

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

}