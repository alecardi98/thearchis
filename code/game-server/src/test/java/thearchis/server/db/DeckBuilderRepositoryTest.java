package thearchis.server.db;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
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
		assertNotNull(result.getData().getDecks());
		assertTrue(result.getData().getDecks().isEmpty());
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
		assertEquals(1, result.getData().getDecks().size());
		assertEquals(HeroName.values()[0], result.getData().getDecks().get(0).getHero());
	}

	@Test
	@DisplayName("getDeckBuilderData: gestisce MongoException restituendo DB_ERROR")
	void testGetDeckBuilderDataMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<DeckBuilderResponse> result = deckBuilderRepository.getDeckBuilderData("user");

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

}