package thearchis.common.message.request.deckbuilder;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.deck.Deck;

class ModifyDeckRequestTest {

	@Test
	@DisplayName("Costruttore con deck valido: imposta correttamente il deck")
	void testConstructorWithValidDeck() {
		Deck mockDeck = mock(Deck.class);

		ModifyDeckRequest request = new ModifyDeckRequest(mockDeck);

		assertSame(mockDeck, request.getDeck());
	}

	@Test
	@DisplayName("Costruttore con deck null: lancia IllegalArgumentException")
	void testConstructorWithNullDeck() {
		assertThrows(IllegalArgumentException.class, () -> new ModifyDeckRequest(null));
	}

}