package thearchis.common.message.request.collection;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.card.Card;

class CraftDisenchantRequestTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente cardId")
	void testConstructor() {
		CraftDisenchantRequest request = new CraftDisenchantRequest(Card.MINIMUM_ID);
		assertNotNull(request);
		assertEquals(Card.MINIMUM_ID, request.getCardId());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cardId < Card.MINIMUM_ID")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new CraftDisenchantRequest(Card.MINIMUM_ID - 1));
	}

}