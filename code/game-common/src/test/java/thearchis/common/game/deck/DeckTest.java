package thearchis.common.game.deck;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Arrays;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.card.Spell;
import thearchis.common.game.hero.HeroName;

class DeckTest {

	private Card realCard(int id, HeroName hero, CardRarity rarity) {
		return new Spell(id, "Card-" + id, 1, rarity, hero, CardSet.BASE_SET, "description", true);
	}

	private HeroName getPlayableHero() {
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				return hero;
			}
		}
		fail("Non esiste un HeroName giocabile");
		return null;
	}

	@Test
	@DisplayName("Costruttore: crea correttamente un Deck")
	void testConstructorValidHero() {
		HeroName hero = getPlayableHero();
		Deck deck = assertDoesNotThrow(() -> new Deck(hero));
		assertNotNull(deck);
		assertEquals(hero, deck.getHero());
		assertNotNull(deck.getCards());
		assertTrue(deck.getCards().isEmpty());
		assertEquals(0, deck.getSize());
		assertFalse(deck.isBattleDeck());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se hero è null o non giocabile")
	void testConstructorInvalidHero() {
		assertThrows(IllegalArgumentException.class, () -> new Deck(null));

		for (HeroName hero : HeroName.values()) {
			if (!hero.isPlayable()) {
				assertThrows(IllegalArgumentException.class, () -> new Deck(hero));
			}
		}
	}

	@Test
	@DisplayName("addCard: ignora carte assenti, eroi incompatibili, eccesso copie e oltre 30 carte")
	void testAddCardRules() {
		HeroName hero = getPlayableHero();
		HeroName otherHero = Arrays.stream(HeroName.values()).filter(h -> h.isPlayable() && h != hero).findFirst()
				.orElse(HeroName.NONE);

		Deck deck = new Deck(hero);

		Card commonClass = realCard(1, hero, CardRarity.COMMON);
		Card legendaryNeutral = realCard(2, HeroName.NONE, CardRarity.LEGENDARY);
		Card otherHeroCard = (otherHero != HeroName.NONE) ? realCard(3, otherHero, CardRarity.COMMON) : null;
		Card neutralCommon = realCard(10, HeroName.NONE, CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet masterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(masterSet);

			when(masterSet.getCardById(anyInt())).thenAnswer(inv -> {
				int id = inv.getArgument(0);
				if (id == 0)
					return null;
				if (id == 1)
					return commonClass;
				if (id == 2)
					return legendaryNeutral;
				if (id == 3)
					return otherHeroCard;
				return neutralCommon;
			});

			deck.addCard(0);
			if (otherHeroCard != null) {
				deck.addCard(3);
			}
			assertEquals(0, deck.getSize());

			deck.addCard(1);
			deck.addCard(1);
			deck.addCard(1);
			assertEquals(2, deck.getCards().get(1));

			deck.addCard(2);
			deck.addCard(2);
			assertEquals(1, deck.getCards().get(2));

			for (int id = 10; id < 22; id++) {
				deck.addCard(id);
				deck.addCard(id);
			}

			deck.addCard(30);
			deck.addCard(30);
			deck.addCard(31);
			assertEquals(30, deck.getSize());

			deck.addCard(31);
			assertEquals(30, deck.getSize());
			assertEquals(1, deck.getCards().get(31));
		}
	}

	@Test
	@DisplayName("removeCard: restituisce false se la carta non è nel mazzo o non esiste, decrementa o rimuove se presente")
	void testRemoveCard() {
		HeroName hero = getPlayableHero();
		Deck deck = new Deck(hero);

		Card card = realCard(1, hero, CardRarity.COMMON);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet masterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(masterSet);
			when(masterSet.getCardById(1)).thenReturn(card);
			when(masterSet.getCardById(999)).thenReturn(null);

			assertFalse(deck.removeCard(999));
			assertFalse(deck.removeCard(1));

			deck.addCard(1);
			deck.addCard(1);
			assertEquals(2, deck.getSize());

			assertTrue(deck.removeCard(1));
			assertEquals(1, deck.getSize());
			assertEquals(1, deck.getCards().get(1));

			assertTrue(deck.removeCard(1));
			assertEquals(0, deck.getSize());
			assertFalse(deck.getCards().containsKey(1));
		}
	}

	@Test
	@DisplayName("isDeckValid: true se vuoto o valido, false se una carta presente sparisce dal MasterSet")
	void testIsDeckValid() {
		HeroName hero = getPlayableHero();
		Deck emptyDeck = new Deck(hero);
		assertTrue(emptyDeck.isValid());

		Card validClass = realCard(1, hero, CardRarity.COMMON);
		Card validLegendary = realCard(2, HeroName.NONE, CardRarity.LEGENDARY);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet masterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(masterSet);
			when(masterSet.getCardById(1)).thenReturn(validClass);
			when(masterSet.getCardById(2)).thenReturn(validLegendary);

			Deck deck = new Deck(hero);
			deck.addCard(1);
			deck.addCard(1);
			deck.addCard(2);

			assertEquals(3, deck.getSize());
			assertTrue(deck.isValid());

			when(masterSet.getCardById(2)).thenReturn(null);
			assertFalse(deck.isValid());
		}
	}

	@Test
	@DisplayName("isBattleDeckReady: false se incompleto o non valido, true con 30 carte valide")
	void testIsBattleDeckReady() {
		HeroName hero = getPlayableHero();
		Deck incomplete = new Deck(hero);
		assertFalse(incomplete.isBattleDeckReady());

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet masterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(masterSet);
			when(masterSet.getCardById(anyInt())).thenAnswer(inv -> {
				int id = inv.getArgument(0);
				return realCard(id, HeroName.NONE, CardRarity.COMMON);
			});

			Deck ready = new Deck(hero);
			for (int id = 1; id <= 15; id++) {
				ready.addCard(id);
				ready.addCard(id);
			}

			assertEquals(30, ready.getSize());
			assertTrue(ready.isBattleDeckReady());

			when(masterSet.getCardById(1)).thenReturn(null);
			assertFalse(ready.isBattleDeckReady());
		}
	}

	@Test
	@DisplayName("getMaxGetSize: restituisce MAX_GET_SIZE")
	void testGetMaxDeckSize() {
		HeroName hero = getPlayableHero();
		Deck deck = new Deck(hero);
		assertEquals(30, deck.getMaxDeckSize());
	}

	@Test
	@DisplayName("getHero: restituisce l'eroe del mazzo")
	void testGetHero() {
		HeroName hero = getPlayableHero();
		Deck deck = new Deck(hero);
		assertEquals(hero, deck.getHero());
	}

	@Test
	@DisplayName("getCards: restituisce una mappa non modificabile")
	void testGetCardsUnmodifiable() {
		HeroName hero = getPlayableHero();
		Deck deck = new Deck(hero);
		Map<Integer, Integer> cards = deck.getCards();

		assertTrue(cards.isEmpty());
		assertThrows(UnsupportedOperationException.class, () -> cards.put(1, 1));
	}

	@Test
	@DisplayName("isBattleDeck e setBattleDeck: aggiornano e leggono il flag")
	void testBattleDeckGetterSetter() {
		HeroName hero = getPlayableHero();
		Deck deck = new Deck(hero);

		assertFalse(deck.isBattleDeck());
		deck.setBattleDeck(true);
		assertTrue(deck.isBattleDeck());
		deck.setBattleDeck(false);
		assertFalse(deck.isBattleDeck());
	}

}