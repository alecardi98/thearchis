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
	@DisplayName("Costruttore: lancia IllegalArgumentException se set null o non acquistabile")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new BuyRequest(null));
		for (CardSet set : CardSet.values()) {
			if (!set.validSetToBuy()) {
				assertThrows(IllegalArgumentException.class, () -> new BuyRequest(CardSet.BASE_SET));
			}
		}
	}

}
