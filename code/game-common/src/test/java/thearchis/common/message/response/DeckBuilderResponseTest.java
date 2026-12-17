package thearchis.common.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.ArrayList;
import java.util.HashMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.user.DeckList;

class DeckBuilderResponseTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente la DeckList e la restituisce con getDeckList()")
	void testValidDeckBuilderResponseCreation() {
		HeroName validHero = HeroName.values()[0] != HeroName.NONE ? HeroName.values()[0] : HeroName.values()[1];
		Deck deck = new Deck(validHero, new HashMap<>());
		ArrayList<Deck> decks = new ArrayList<>();
		decks.add(deck);
		DeckList deckList = new DeckList(decks);

		DeckBuilderResponse response = new DeckBuilderResponse(deckList);

		assertSame(deckList, response.getDeckList());
		assertEquals(HeroName.values().length - 1, response.getDeckList().getDecks().size());
	}

	@Test
	@DisplayName("Costruttore: accetta una DeckList costruita da lista vuota e la normalizza")
	void testEmptyDecksList() {
		DeckList emptyDeckList = new DeckList(new ArrayList<>());

		DeckBuilderResponse response = new DeckBuilderResponse(emptyDeckList);

		assertSame(emptyDeckList, response.getDeckList());
		assertEquals(HeroName.values().length - 1, response.getDeckList().getDecks().size());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se deckList è null")
	void testNullDecksThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new DeckBuilderResponse(null));
	}

}