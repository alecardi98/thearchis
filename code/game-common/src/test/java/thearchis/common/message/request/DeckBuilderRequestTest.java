package thearchis.common.message.request;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.user.Deck;

class DeckBuilderRequestTest {

	@Test
	@DisplayName("Costruttore con deck valido: imposta correttamente il deck")
	void testConstructorWithValidDeck() {
		Deck mockDeck = mock(Deck.class);

		DeckBuilderRequest request = new DeckBuilderRequest(mockDeck);

		assertEquals(mockDeck, request.getDeck());
	}

	@Test
	@DisplayName("Costruttore con deck null: lancia IllegalArgumentException")
	void testConstructorWithNullDeck() {
		assertThrows(IllegalArgumentException.class, () -> new DeckBuilderRequest(null));
	}

}