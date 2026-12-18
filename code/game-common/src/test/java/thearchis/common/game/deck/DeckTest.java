package thearchis.common.game.deck;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.hero.HeroName;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class DeckTest {

	@Test
	@DisplayName("Costruttore: crea correttamente un Deck")
	void testValidDeckCreation() {
		Map<Integer, Integer> cards = new HashMap<>();
		cards.put(1, 2);

		Deck deck = assertDoesNotThrow(() -> new Deck(HeroName.AETHELGARD, cards));
		assertNotNull(deck);
		assertFalse(deck.isBattleDeck());
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException se hero è null o NONE")
	void testConstructorInvalidHero() {
		Map<Integer, Integer> cards = new HashMap<>();
		assertThrows(IllegalArgumentException.class, () -> new Deck(null, cards));
		assertThrows(IllegalArgumentException.class, () -> new Deck(HeroName.NONE, cards));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException se cards è null")
	void testConstructorNullCards() {
		assertThrows(IllegalArgumentException.class, () -> new Deck(HeroName.LYRA, null));
	}

	@Test
	@DisplayName("addCard: aggiunge una carta se esiste già nella mappa o se non esiste, e non fa nulla se quantità <= 0")
	void testAddCard() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.AETHELGARD, cards);

		deck.addCard(10, 0);
		assertFalse(deck.getCards().containsKey(10));

		deck.addCard(10, -2);
		assertFalse(deck.getCards().containsKey(10));

		deck.addCard(10, 1);
		assertTrue(deck.getCards().containsKey(10));

		deck.addCard(10, 1);
		assertEquals(2, deck.getCards().get(10));
	}

	@Test
	@DisplayName("Getter&Setter: verifica che i getter ed i setter funzionino")
	void testGetterSetter() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.AETHELGARD, cards);

		assertEquals(HeroName.AETHELGARD, deck.getHero());
		assertEquals(cards, deck.getCards());
		assertFalse(deck.isBattleDeck());

		deck.setBattleDeck(true);
		assertTrue(deck.isBattleDeck());
	}

}