package thearchis.common.message.request;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.card.CardSet;
import thearchis.common.message.request.ShopRequest;

class ShopRequestTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente set")
	void testConstructor() {
		ShopRequest shopRequest = new ShopRequest(CardSet.CLASSIC_SET);
		assertNotNull(shopRequest);
		assertEquals(CardSet.CLASSIC_SET, shopRequest.getSet());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se set null o BASE_SET")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new ShopRequest(null));
		assertThrows(IllegalArgumentException.class, () -> new ShopRequest(CardSet.BASE_SET));
	}

}
