package thearchis.server.db;

import com.mongodb.MongoException;
import com.mongodb.client.FindIterable;
import com.mongodb.client.MongoCollection;

import org.bson.Document;
import org.bson.conversions.Bson;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import thearchis.common.message.OperationResult;
import thearchis.common.message.OperationStatus;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.List;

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
		Document zeroCoinsDoc = new Document().append("nickname", "NewPlayer").append("coins", 0);
		when(mockFindIterable.first()).thenReturn(zeroCoinsDoc);

		OperationResult<Integer> zeroResult = shopRepository.getShopData("NewPlayer");
		assertEquals(OperationStatus.SHOP_OK, zeroResult.getStatus());
		assertEquals(0, zeroResult.getData());

		Document richUserDoc = new Document().append("nickname", "ExistingPlayer").append("coins", 350);
		when(mockFindIterable.first()).thenReturn(richUserDoc);

		OperationResult<Integer> richResult = shopRepository.getShopData("ExistingPlayer");
		assertEquals(OperationStatus.SHOP_OK, richResult.getStatus());
		assertEquals(350, richResult.getData());
	}

	@Test
	@DisplayName("getShopData: gestisce MongoException restituendo DB_ERROR")
	void testMongoExceptionReturnsDbError() {
		when(mockUsersCollection.find(any(Bson.class))).thenThrow(new MongoException("Connection lost"));

		OperationResult<Integer> result = shopRepository.getShopData("user");

		assertEquals(OperationStatus.DB_ERROR, result.getStatus());
		assertNull(result.getData());
	}

}