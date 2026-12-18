package thearchis.common.message.request.shop;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.card.CardSet;

class BuyRequestTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente set")
	void testConstructor() {
		BuyRequest shopRequest = new BuyRequest(CardSet.CLASSIC_SET);
		assertNotNull(shopRequest);
		assertEquals(CardSet.CLASSIC_SET, shopRequest.getSet());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se set null o BASE_SET")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new BuyRequest(null));
		assertThrows(IllegalArgumentException.class, () -> new BuyRequest(CardSet.BASE_SET));
	}

	@Test
	@DisplayName("validSetToBuy: ritorna true per una richiesta valida")
	void testValidSetToBuy() {
		BuyRequest request = new BuyRequest(CardSet.CLASSIC_SET);
		assertTrue(request.validSetToBuy());
	}

}
