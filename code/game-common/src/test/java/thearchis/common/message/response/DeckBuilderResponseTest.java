package thearchis.common.message.response;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.user.DeckList;

class DeckBuilderResponseTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente la DeckBuilderResponse")
	void testValidDeckBuilderResponseCreation() {
		DeckList deckList = new DeckList();

		DeckBuilderResponse response = new DeckBuilderResponse(deckList);

		assertSame(deckList, response.getDeckList());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se deckList è null")
	void testNullDecksThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new DeckBuilderResponse(null));
	}

}