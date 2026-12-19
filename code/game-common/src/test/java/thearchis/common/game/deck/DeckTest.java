package thearchis.common.game.deck;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.hero.HeroName;

class DeckTest {

	private Deck buildDeckWithCards(HeroName hero, int distinctCards, int copiesPerCard) {
		Map<Integer, Integer> cards = new HashMap<>();
		for (int id = 1; id <= distinctCards; id++) {
			cards.put(id, copiesPerCard);
		}
		return new Deck(hero, cards);
	}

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
	@DisplayName("addCard: aggiunge una carta se non esiste e aumenta la quantita se esiste")
	void testAddCard() {
		Map<Integer, Integer> cards = new HashMap<>();
		Deck deck = new Deck(HeroName.AETHELGARD, cards);
		int cardId = 10;

		assertFalse(deck.getCards().containsKey(cardId));

		deck.addCard(cardId);
		assertTrue(deck.getCards().containsKey(cardId));

		deck.addCard(cardId);
		assertEquals(2, deck.getCards().get(cardId));
	}

	@Test
	@DisplayName("isDeckValid: accetta un mazzo vuoto o valido con carte neutre e di classe")
	void testIsDeckValidSuccess() {
		Deck emptyDeck = new Deck(HeroName.AETHELGARD, new HashMap<>());
		assertTrue(emptyDeck.isDeckValid());

		Deck deck = buildDeckWithCards(HeroName.AETHELGARD, 2, 1);
		Card neutralCommon = mock(Card.class);
		when(neutralCommon.getHero()).thenReturn(HeroName.NONE);
		when(neutralCommon.getRarity()).thenReturn(CardRarity.COMMON);

		Card classLegendary = mock(Card.class);
		when(classLegendary.getHero()).thenReturn(HeroName.AETHELGARD);
		when(classLegendary.getRarity()).thenReturn(CardRarity.LEGENDARY);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(1)).thenReturn(neutralCommon);
			when(mockMasterSet.getCardById(2)).thenReturn(classLegendary);

			assertTrue(deck.isDeckValid());
		}
	}

	@Test
	@DisplayName("isDeckValid: rifiuta mazzo oltre le 30 carte")
	void testIsDeckValidExceedsMaxSize() {
		Deck deck = buildDeckWithCards(HeroName.AETHELGARD, 16, 2);
		deck.getCards().put(16, 1); // 31 carte totali

		Card card = mock(Card.class);
		when(card.getHero()).thenReturn(HeroName.NONE);
		when(card.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(anyInt())).thenReturn(card);

			assertFalse(deck.isDeckValid());
		}
	}

	@Test
	@DisplayName("isDeckValid: rifiuta carta assente in MasterSet")
	void testIsDeckValidUnknownCard() {
		Deck deck = new Deck(HeroName.AETHELGARD, Map.of(999, 1));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(999)).thenReturn(null);

			assertFalse(deck.isDeckValid());
		}
	}

	@Test
	@DisplayName("isDeckValid: rifiuta carta di un altro eroe")
	void testIsDeckValidIncompatibleHero() {
		Deck deck = new Deck(HeroName.AETHELGARD, Map.of(10, 1));

		Card card = mock(Card.class);
		when(card.getHero()).thenReturn(HeroName.LYRA);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(10)).thenReturn(card);

			assertFalse(deck.isDeckValid());
		}
	}

	@Test
	@DisplayName("isDeckValid: rifiuta più di 1 copia per carta leggendaria")
	void testIsDeckValidTooManyLegendaryCopies() {
		Deck deck = new Deck(HeroName.AETHELGARD, Map.of(20, 2));

		Card legendary = mock(Card.class);
		when(legendary.getHero()).thenReturn(HeroName.AETHELGARD);
		when(legendary.getRarity()).thenReturn(CardRarity.LEGENDARY);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(20)).thenReturn(legendary);

			assertFalse(deck.isDeckValid());
		}
	}

	@Test
	@DisplayName("isDeckValid: rifiuta più di 2 copie per carta non leggendaria")
	void testIsDeckValidTooManyStandardCopies() {
		Deck deck = new Deck(HeroName.AETHELGARD, Map.of(20, 3));

		Card common = mock(Card.class);
		when(common.getHero()).thenReturn(HeroName.AETHELGARD);
		when(common.getRarity()).thenReturn(CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardById(20)).thenReturn(common);

			assertFalse(deck.isDeckValid());
		}
	}

	@Test
	@DisplayName("isBattleDeckReady: true solo con esattamente 30 carte")
	void testIsBattleDeckReady() {
		Deck incomplete = new Deck(HeroName.AETHELGARD, Map.of(1, 2));
		assertFalse(incomplete.isBattleDeckReady());

		Deck ready = buildDeckWithCards(HeroName.AETHELGARD, 15, 2);
		assertTrue(ready.isBattleDeckReady());

		Map<Integer, Integer> overSizedCards = new HashMap<>();
		for (int id = 1; id <= 15; id++) {
			overSizedCards.put(id, 2);
		}
		overSizedCards.put(16, 1);
		Deck overSized = new Deck(HeroName.AETHELGARD, overSizedCards);
		assertFalse(overSized.isBattleDeckReady());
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