package thearchis.common.game.state.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;

class DeckListTest {

	private HeroName getFirstPlayableHero() {
		for (HeroName hero : HeroName.values()) {
			if (hero != HeroName.NONE) {
				return hero;
			}
		}
		throw new IllegalStateException("Nessun HeroName giocabile trovato");
	}

	private HeroName getSecondPlayableHero() {
		HeroName first = getFirstPlayableHero();
		for (HeroName hero : HeroName.values()) {
			if (hero != HeroName.NONE && hero != first) {
				return hero;
			}
		}
		return null;
	}

	private long expectedPlayableHeroesCount() {
		int count = 0;
		for (HeroName hero : HeroName.values()) {
			if (hero != HeroName.NONE) {
				count++;
			}
		}
		return count;
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se deckList è null")
	void testConstructorNullList() {
		assertThrows(IllegalArgumentException.class, () -> new DeckList(null));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se deckList contiene un elemento null")
	void testConstructorNullElement() {
		List<Deck> decks = new ArrayList<>();
		decks.add(null);

		assertThrows(IllegalArgumentException.class, () -> new DeckList(decks));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se un mazzo ha eroe null o HeroName.NONE")
	void testConstructorInvalidHero() {
		Deck nullHeroDeck = mock(Deck.class);
		when(nullHeroDeck.getHero()).thenReturn(null);
		assertThrows(IllegalArgumentException.class, () -> new DeckList(List.of(nullHeroDeck)));

		Deck noneHeroDeck = mock(Deck.class);
		when(noneHeroDeck.getHero()).thenReturn(HeroName.NONE);
		assertThrows(IllegalArgumentException.class, () -> new DeckList(List.of(noneHeroDeck)));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se ci sono mazzi duplicati per lo stesso eroe")
	void testConstructorDuplicateHero() {
		HeroName hero = getFirstPlayableHero();
		List<Deck> decks = new ArrayList<>();
		decks.add(new Deck(hero, new HashMap<>()));
		decks.add(new Deck(hero, new HashMap<>()));

		assertThrows(IllegalArgumentException.class, () -> new DeckList(decks));
	}

	@Test
	@DisplayName("Costruttore: con lista vuota crea un mazzo per ogni eroe giocabile (escluso NONE)")
	void testConstructorEmptyListNormalizesAllPlayableHeroes() {
		DeckList deckList = new DeckList(new ArrayList<>());

		assertEquals(expectedPlayableHeroesCount(), deckList.getDecks().size());
		for (Deck deck : deckList.getDecks()) {
			assertNotNull(deck);
			assertTrue(deck.getHero() != null && deck.getHero() != HeroName.NONE);
			assertTrue(deck.getCards().isEmpty());
		}
	}

	@Test
	@DisplayName("Costruttore: preserva i mazzi passati e completa gli eroi mancanti")
	void testConstructorPreservesExistingDecksAndFillsMissing() {
		HeroName hero = getFirstPlayableHero();
		HashMap<Integer, Integer> cards = new HashMap<>();
		cards.put(1, 2);
		Deck providedDeck = new Deck(hero, cards);

		List<Deck> input = new ArrayList<>();
		input.add(providedDeck);

		DeckList deckList = new DeckList(input);

		assertEquals(expectedPlayableHeroesCount(), deckList.getDecks().size());
		Deck found = deckList.getDecks().stream().filter(d -> d.getHero() == hero).findFirst().orElse(null);
		assertSame(providedDeck, found);
		assertEquals(2, found.getCards().get(1));
	}

	@Test
	@DisplayName("getDecks: restituisce una lista non modificabile")
	void testGetDecksIsUnmodifiable() {
		DeckList deckList = new DeckList(new ArrayList<>());
		List<Deck> decks = deckList.getDecks();

		assertThrows(UnsupportedOperationException.class,
				() -> decks.add(new Deck(getFirstPlayableHero(), new HashMap<>())));
		assertThrows(UnsupportedOperationException.class, decks::clear);
	}

	@Test
	@DisplayName("useAsBattleDeck: imposta a true solo il mazzo dell'eroe selezionato e a false gli altri")
	void testUseAsBattleDeck() {
		DeckList deckList = new DeckList(new ArrayList<>());
		HeroName targetHero = getFirstPlayableHero();

		deckList.useAsBattleDeck(targetHero);

		for (Deck deck : deckList.getDecks()) {
			if (deck.getHero() == targetHero) {
				assertTrue(deck.isBattleDeck());
			} else {
				assertFalse(deck.isBattleDeck());
			}
		}

		HeroName secondHero = getSecondPlayableHero();
		if (secondHero != null) {
			deckList.useAsBattleDeck(secondHero);
			for (Deck deck : deckList.getDecks()) {
				if (deck.getHero() == secondHero) {
					assertTrue(deck.isBattleDeck());
				} else {
					assertFalse(deck.isBattleDeck());
				}
			}
		}
	}

	@Test
	@DisplayName("useAsBattleDeck: ignora null o HeroName.NONE senza alterare lo stato")
	void testUseAsBattleDeckIgnoresNullAndNone() {
		DeckList deckList = new DeckList(new ArrayList<>());
		HeroName targetHero = getFirstPlayableHero();
		deckList.useAsBattleDeck(targetHero);

		deckList.useAsBattleDeck(null);
		deckList.useAsBattleDeck(HeroName.NONE);

		for (Deck deck : deckList.getDecks()) {
			if (deck.getHero() == targetHero) {
				assertTrue(deck.isBattleDeck());
			} else {
				assertFalse(deck.isBattleDeck());
			}
		}
	}

}