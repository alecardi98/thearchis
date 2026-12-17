package thearchis.common.message.request;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CollectionRequestTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente cardId")
	void testConstructor() {
		CollectionRequest collectionData = new CollectionRequest(1);
		assertNotNull(collectionData);
		assertEquals(1, collectionData.getCardId());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cardId <= 0")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new CollectionRequest(0));
		assertThrows(IllegalArgumentException.class, () -> new CollectionRequest(-1));
	}

	@Test
	@DisplayName("Costruttore: overload inizializza correttamente cardId")
	void testOverloadConstructor() {
		CollectionRequest request = new CollectionRequest();
		assertEquals(request.getCardId(), CollectionRequest.getCollectionRequestValue());
	}

}
