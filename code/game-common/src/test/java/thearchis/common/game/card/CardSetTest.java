package thearchis.common.game.card;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class CardSetTest {

	@Test
	@DisplayName("validSetToBuy: restituisce false per i set non acquistabili")
	void testBaseSetIsNotValidToBuy() {
		assertFalse(CardSet.BASE_SET.validSetToBuy());
	}

	@Test
	@DisplayName("validSetToBuy: restituisce true per i set acquistabili")
	void testClassicSetIsValidToBuy() {
		assertTrue(CardSet.CLASSIC_SET.validSetToBuy());
	}
}