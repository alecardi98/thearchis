package thearchis.common.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.user.Deck;

class DeckBuilderResponseTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente la lista di mazzi e la restituisce con getDecks()")
	void testValidDeckBuilderResponseCreation() {
		List<Deck> decks = new ArrayList<>();
		decks.add(mock(Deck.class));

		DeckBuilderResponse response = new DeckBuilderResponse(decks);

		assertSame(decks, response.getDecks());
		assertEquals(1, response.getDecks().size());
	}

	@Test
	@DisplayName("Costruttore: accetta una lista vuota di mazzi")
	void testEmptyDecksList() {
		List<Deck> emptyDecks = Collections.emptyList();

		DeckBuilderResponse response = new DeckBuilderResponse(emptyDecks);

		assertSame(emptyDecks, response.getDecks());
		assertEquals(0, response.getDecks().size());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se decks è null")
	void testNullDecksThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new DeckBuilderResponse(null));
	}

}