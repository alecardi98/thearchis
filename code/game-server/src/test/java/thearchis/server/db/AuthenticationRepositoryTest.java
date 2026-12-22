package thearchis.server.db;

import com.mongodb.MongoException;
import com.mongodb.MongoWriteException;
import com.mongodb.WriteError;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;

import org.bson.BsonDocument;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.User;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@ExtendWith(MockitoExtension.class)
class AuthenticationRepositoryTest {

	@Mock
	private MongoDBManager mockDbManager;
	@Mock
	private MongoCollection<Document> mockUsersCollection;
	@Mock
	private FindIterable<Document> mockFindIterable;

	private AuthenticationRepository authenticationRepository;

	@BeforeEach
	void setUp() {
		authenticationRepository = new AuthenticationRepository(mockDbManager, new DocumentMapper());
		lenient().when(mockDbManager.getUsersCollection()).thenReturn(mockUsersCollection);
		lenient().when(mockUsersCollection.find(any(Bson.class))).thenReturn(mockFindIterable);
	}

	@Test
	@DisplayName("registerUser: rifiuta le credenziali null/vuote senza toccare il DB")
	void testRegisterUserNullCredentials() {
		OperationResult<Void> resultBothNull = authenticationRepository.registerUser(null, null);
		assertEquals(OperationStatus.BAD_REQUEST, resultBothNull.getStatus());
		assertNull(resultBothNull.getData());

		OperationResult<Void> resultNullNick = authenticationRepository.registerUser(null, "psw");
		assertEquals(OperationStatus.BAD_REQUEST, resultNullNick.getStatus());
		assertNull(resultNullNick.getData());

		OperationResult<Void> resultNullPass = authenticationRepository.registerUser("nick", null);
		assertEquals(OperationStatus.BAD_REQUEST, resultNullPass.getStatus());
		assertNull(resultNullPass.getData());

		OperationResult<Void> resultBothEmpty = authenticationRepository.registerUser("", "");
		assertEquals(OperationStatus.BAD_REQUEST, resultBothEmpty.getStatus());
		assertNull(resultBothEmpty.getData());

		OperationResult<Void> resultEmptyNick = authenticationRepository.registerUser("   ", "psw");
		assertEquals(OperationStatus.BAD_REQUEST, resultEmptyNick.getStatus());
		assertNull(resultEmptyNick.getData());

		OperationResult<Void> resultEmptyPass = authenticationRepository.registerUser("nick", "   ");
		assertEquals(OperationStatus.BAD_REQUEST, resultEmptyPass.getStatus());
		assertNull(resultEmptyPass.getData());

		verify(mockUsersCollection, never()).insertOne(any(Document.class));
	}

	@Test
	@DisplayName("registerUser: rifiuta un nickname già esistente (Errore 11000)")
	void testRegisterUserNicknameAlreadyUsed() {
		WriteError writeError = new WriteError(11000, "DuplicateKey", new BsonDocument());

		@SuppressWarnings("deprecation")
		MongoWriteException duplicateException = new MongoWriteException(writeError, null);

		doThrow(duplicateException).when(mockUsersCollection).insertOne(any(Document.class));

		OperationResult<Void> result = authenticationRepository.registerUser("existinguser", "psw");

		assertEquals(OperationStatus.NICKNAME_ALREADY_EXISTS, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("registerUser: popola correttamente dust e carte vincolate nel sotto-documento collection")
	void testRegisterUserInitialCollection() {
		OperationResult<Void> result = authenticationRepository.registerUser("newuser", "psw");

		assertEquals(OperationStatus.REGISTER_OK, result.getStatus());

		ArgumentCaptor<Document> docCaptor = ArgumentCaptor.forClass(Document.class);
		verify(mockUsersCollection).insertOne(docCaptor.capture());

		Document createdDoc = docCaptor.getValue();
		assertEquals("newuser", createdDoc.getString("nickname"));

		Document initialCollection = createdDoc.get("collection", Document.class);
		assertNotNull(initialCollection, "La collezione iniziale non deve essere null");
		assertEquals(0, initialCollection.getInteger("dust"));

		Document initialCards = initialCollection.get("cards", Document.class);
		assertNotNull(initialCards, "La mappa cards iniziale non deve essere null");
		assertFalse(initialCards.isEmpty(), "La collezione iniziale deve contenere le carte base");
	}

	@Test
	@DisplayName("registerUser: inizializza mazzi vuoti per gli eroi giocabili")
	void testRegisterUserInitialDecks() {
		OperationResult<Void> result = authenticationRepository.registerUser("newuser", "psw");

		assertEquals(OperationStatus.REGISTER_OK, result.getStatus());

		ArgumentCaptor<Document> docCaptor = ArgumentCaptor.forClass(Document.class);
		verify(mockUsersCollection).insertOne(docCaptor.capture());

		Document createdDoc = docCaptor.getValue();
		List<Document> decks = createdDoc.getList("deckList", Document.class);
		assertNotNull(decks);
		assertEquals(HeroName.getNumberOfPlayableHeroes(), decks.size());
		for (Document deck : decks) {
			assertNotNull(deck.getString("hero"));
			assertEquals(Boolean.FALSE, deck.getBoolean("battleDeck"));
			Document cards = deck.get("cards", Document.class);
			assertNotNull(cards);
			assertTrue(cards.isEmpty());
		}
	}

	@Test
	@DisplayName("loginUser: rifiuta le credenziali null/vuote senza toccare il DB")
	void testLoginUserNullCredentials() {
		OperationResult<User> resultBothNull = authenticationRepository.loginUser(null, null);
		assertEquals(OperationStatus.BAD_REQUEST, resultBothNull.getStatus());
		assertNull(resultBothNull.getData());

		OperationResult<User> resultNullNick = authenticationRepository.loginUser(null, "psw");
		assertEquals(OperationStatus.BAD_REQUEST, resultNullNick.getStatus());
		assertNull(resultNullNick.getData());

		OperationResult<User> resultNullPass = authenticationRepository.loginUser("nick", null);
		assertEquals(OperationStatus.BAD_REQUEST, resultNullPass.getStatus());
		assertNull(resultNullPass.getData());

		OperationResult<User> resultBothEmpty = authenticationRepository.loginUser("", "");
		assertEquals(OperationStatus.BAD_REQUEST, resultBothEmpty.getStatus());
		assertNull(resultBothEmpty.getData());

		OperationResult<User> resultEmptyNick = authenticationRepository.loginUser("   ", "psw");
		assertEquals(OperationStatus.BAD_REQUEST, resultEmptyNick.getStatus());
		assertNull(resultEmptyNick.getData());

		OperationResult<User> resultEmptyPass = authenticationRepository.loginUser("nick", "   ");
		assertEquals(OperationStatus.BAD_REQUEST, resultEmptyPass.getStatus());
		assertNull(resultEmptyPass.getData());

		verify(mockUsersCollection, never()).find(any(Bson.class));
	}

	@Test
	@DisplayName("loginUser: rifiuta login per utente non trovato nel database")
	void testLoginUserNotFound() {
		when(mockFindIterable.first()).thenReturn(null);

		OperationResult<User> result = authenticationRepository.loginUser("unknownUser", "psw");

		assertEquals(OperationStatus.INVALID_CREDENTIALS, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("loginUser: rifiuta login per password errata")
	void testLoginUserWrongPassword() {
		Document fakeUserDoc = new Document().append("nickname", "existinguser").append("password", "correctPassword");

		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<User> result = authenticationRepository.loginUser("existinguser", "wrongPassword");

		assertEquals(OperationStatus.INVALID_CREDENTIALS, result.getStatus());
		assertNull(result.getData());
	}

	@Test
	@DisplayName("loginUser: restituisce DB_ERROR se il documento utente è corrotto")
	void testLoginUserCorruptedDocument() {
		Document missingNicknameDoc = new Document().append("password", "psw")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("decks", new ArrayList<>());

		Document blankNicknameDoc = new Document().append("nickname", "   ").append("password", "psw")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("decks", new ArrayList<>());

		Document missingCollectionDoc = new Document().append("nickname", "nick").append("password", "psw")
				.append("decks", new ArrayList<>());

		Document missingCardsDoc = new Document().append("nickname", "nick").append("password", "psw")
				.append("collection", new Document().append("dust", 10)).append("decks", new ArrayList<>());

		Document missingDecksDoc = new Document().append("nickname", "nick").append("password", "psw")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()));

		Document wrongTypeDoc = new Document().append("nickname", "nick").append("password", "psw")
				.append("coins", "NaN")
				.append("collection", new Document().append("dust", 10).append("cards", new Document()))
				.append("decks", new ArrayList<>());

		List<Document> corruptedDocs = List.of(missingNicknameDoc, blankNicknameDoc, missingCollectionDoc,
				missingCardsDoc, missingDecksDoc, wrongTypeDoc);

		for (Document doc : corruptedDocs) {
			when(mockFindIterable.first()).thenReturn(doc);
			OperationResult<User> result = authenticationRepository.loginUser("nick", "psw");
			assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		}
	}

	@Test
	@DisplayName("Gestisce MongoException su registerUser restituendo DB_ERROR")
	void testRegisterUserMongoExceptionReturnsDbError() {
		doThrow(new MongoException("Write failed")).when(mockUsersCollection).insertOne(any(Document.class));

		OperationResult<Void> result = authenticationRepository.registerUser("userOne", "Pass123");
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

	@Test
	@DisplayName("loginUser: eseguito con successo con parsing del user")
	void testLoginUserSuccess() {
		HeroName playableHero = Arrays.stream(HeroName.values()).filter(HeroName::isPlayable).findFirst().orElseThrow();

		Document fakeCollection = new Document().append("dust", 50).append("cards", new Document().append("101", 2));

		Document fakeDeck = new Document().append("hero", playableHero.name()).append("battleDeck", false)
				.append("cards", new Document().append("101", 2));

		Document fakeUserDoc = new Document().append("nickname", "Existinguser").append("password", "CorrectPass")
				.append("coins", 150).append("wins", 5).append("losses", 2).append("collection", fakeCollection)
				.append("deckList", List.of(fakeDeck));

		when(mockFindIterable.first()).thenReturn(fakeUserDoc);

		OperationResult<User> result = authenticationRepository.loginUser("Existinguser", "CorrectPass");

		assertEquals(OperationStatus.LOGIN_OK, result.getStatus());
		assertNotNull(result.getData());
		assertEquals("Existinguser", result.getData().getNickname());
		assertEquals(150, result.getData().getCoins());
		assertEquals(50, result.getData().getCollection().getDust());
		assertEquals(2, result.getData().getCollection().getCardQuantity(101));
	}

	@Test
	@DisplayName("Gestisce MongoException su loginUser restituendo DB_ERROR")
	void testLoginUserMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<User> result = authenticationRepository.loginUser("userOne", "Pass123");
		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
	}

}