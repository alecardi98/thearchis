package thearchis.common.game.state.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.card.Spell;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;

class DeckListTest {

	private Card realCard(int id, HeroName hero, CardRarity rarity) {
		return new Spell(id, "Card-" + id, 1, rarity, hero, CardSet.BASE_SET, "description", true);
	}

	private HeroName getFirstPlayableHero() {
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				return hero;
			}
		}
		throw new IllegalStateException("Nessun HeroName giocabile trovato");
	}

	private HeroName getSecondPlayableHero() {
		HeroName first = getFirstPlayableHero();
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable() && hero != first) {
				return hero;
			}
		}
		return null;
	}

	private Deck buildReadyDeck(HeroName hero, MockedStatic<MasterSet> mockedMasterSet) {
		MasterSet masterSet = mock(MasterSet.class);
		mockedMasterSet.when(MasterSet::getInstance).thenReturn(masterSet);
		when(masterSet.getCardById(anyInt()))
				.thenAnswer(inv -> realCard(inv.getArgument(0), HeroName.NONE, CardRarity.COMMON));

		Deck deck = new Deck(hero);
		for (int id = 1; id <= 15; id++) {
			deck.addCard(id);
			deck.addCard(id);
		}
		return deck;
	}

	@Test
	@DisplayName("Costruttore: inizializza DeckList con la lista dei mazzi di tutti gli eroi giocabili")
	void testConstructor() {
		DeckList deckList = new DeckList();
		assertNotNull(deckList.getDecks());
		assertEquals(HeroName.getNumberOfPlayableHeroes(), deckList.getDecks().size());
	}

	@Test
	@DisplayName("getDecks: restituisce una lista non modificabile con i deck di tutti gli eroi giocabili")
	void testGetDecksIsUnmodifiable() {
		DeckList deckList = new DeckList();
		List<Deck> decks = deckList.getDecks();

		assertThrows(UnsupportedOperationException.class, () -> decks.add(new Deck(getFirstPlayableHero())));
		assertThrows(UnsupportedOperationException.class, decks::clear);
	}

	@Test
	@DisplayName("getDeckByHero: restituisce il deck per eroe giocabile e null per null o non giocabile")
	void testGetDeckByHero() {
		DeckList deckList = new DeckList();
		HeroName playable = getFirstPlayableHero();

		assertNull(deckList.getDeckByHero(null));
		assertNull(deckList.getDeckByHero(HeroName.NONE));

		Deck deck = deckList.getDeckByHero(playable);
		assertNotNull(deck);
		assertEquals(playable, deck.getHero());
	}

	@Test
	@DisplayName("modifyDeck: rifiuta null o deck non valido e sostituisce il deck per un deck valido")
	void testModifyDeck() {
		DeckList deckList = new DeckList();
		HeroName targetHero = getFirstPlayableHero();
		Deck original = deckList.getDeckByHero(targetHero);

		assertFalse(deckList.modifyDeck(null));
		assertSame(original, deckList.getDeckByHero(targetHero));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			Deck replacement = buildReadyDeck(targetHero, mockedMasterSet);
			assertTrue(deckList.modifyDeck(replacement));
			assertSame(replacement, deckList.getDeckByHero(targetHero));

			Deck invalidReplacement = new Deck(targetHero);
			invalidReplacement.addCard(1);

			MasterSet masterSet = MasterSet.getInstance();
			when(masterSet.getCardById(1)).thenReturn(null);

			assertFalse(deckList.modifyDeck(invalidReplacement));
			assertSame(replacement, deckList.getDeckByHero(targetHero));
		}
	}

	@Test
	@DisplayName("useAsBattleDeck: blocca mazzi non pronti e ignora null o eroe non giocabile")
	void testUseAsBattleDeckBlocksIncompleteAndInvalidHeroes() {
		DeckList deckList = new DeckList();
		HeroName targetHero = getFirstPlayableHero();

		assertFalse(deckList.useAsBattleDeck(targetHero));
		assertFalse(deckList.useAsBattleDeck(null));
		assertFalse(deckList.useAsBattleDeck(HeroName.NONE));

		for (Deck deck : deckList.getDecks()) {
			assertFalse(deck.isBattleDeck());
		}
	}

	@Test
	@DisplayName("useAsBattleDeck: imposta a true solo il mazzo pronto dell'eroe selezionato")
	void testUseAsBattleDeckSwitchesActiveDeck() {
		DeckList deckList = new DeckList();
		HeroName firstHero = getFirstPlayableHero();
		HeroName secondHero = getSecondPlayableHero();

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			Deck firstReady = buildReadyDeck(firstHero, mockedMasterSet);
			assertTrue(deckList.modifyDeck(firstReady));

			assertTrue(deckList.useAsBattleDeck(firstHero));
			assertTrue(deckList.getDeckByHero(firstHero).isBattleDeck());
			for (Deck deck : deckList.getDecks()) {
				if (deck.getHero() != firstHero) {
					assertFalse(deck.isBattleDeck());
				}
			}

			if (secondHero != null) {
				Deck secondReady = buildReadyDeck(secondHero, mockedMasterSet);
				assertTrue(deckList.modifyDeck(secondReady));

				assertTrue(deckList.useAsBattleDeck(secondHero));
				assertTrue(deckList.getDeckByHero(secondHero).isBattleDeck());
				assertFalse(deckList.getDeckByHero(firstHero).isBattleDeck());
			}
		}
	}

	@Test
	@DisplayName("modifyDeck: imposta battleDeck a false sul mazzo sostitutivo")
	void testModifyDeckResetsBattleDeckFlag() {
		DeckList deckList = new DeckList();
		HeroName targetHero = getFirstPlayableHero();

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			Deck replacement = buildReadyDeck(targetHero, mockedMasterSet);
			replacement.setBattleDeck(true);

			assertTrue(deckList.modifyDeck(replacement));
			assertFalse(replacement.isBattleDeck());
			assertFalse(deckList.getDeckByHero(targetHero).isBattleDeck());
		}
	}

	@Test
	@DisplayName("modifyDeck: restituisce false se l'eroe del deck valido non è presente nella lista")
	void testModifyDeckHeroNotFoundReturnsFalse() {
		DeckList deckList = new DeckList();
		DeckList spyDeckList = org.mockito.Mockito.spy(deckList);

		Deck validUnlistedDeck = mock(Deck.class);
		when(validUnlistedDeck.isValid()).thenReturn(true);
		when(validUnlistedDeck.getHero()).thenReturn(HeroName.NONE);

		assertFalse(spyDeckList.modifyDeck(validUnlistedDeck));
	}

	@Test
	@DisplayName("writeDeck: rifiuta null o deck non valido e preserva battleDeck per un deck valido")
	void testWriteDeck() {
		DeckList deckList = new DeckList();
		HeroName targetHero = getFirstPlayableHero();
		Deck original = deckList.getDeckByHero(targetHero);

		assertFalse(deckList.writeDeck(null));
		assertSame(original, deckList.getDeckByHero(targetHero));

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			Deck replacement = buildReadyDeck(targetHero, mockedMasterSet);
			replacement.setBattleDeck(true);

			assertTrue(deckList.writeDeck(replacement));
			assertSame(replacement, deckList.getDeckByHero(targetHero));
			assertTrue(replacement.isBattleDeck());
			assertTrue(deckList.getDeckByHero(targetHero).isBattleDeck());

			Deck invalidReplacement = new Deck(targetHero);
			invalidReplacement.addCard(1);

			MasterSet masterSet = MasterSet.getInstance();
			when(masterSet.getCardById(1)).thenReturn(null);

			assertFalse(deckList.writeDeck(invalidReplacement));
			assertSame(replacement, deckList.getDeckByHero(targetHero));
		}
	}

	@Test
	@DisplayName("writeDeck: restituisce false se l'eroe del deck valido non è presente nella lista")
	void testWriteDeckHeroNotFoundReturnsFalse() {
		DeckList deckList = new DeckList();

		Deck validUnlistedDeck = mock(Deck.class);
		when(validUnlistedDeck.isValid()).thenReturn(true);
		when(validUnlistedDeck.getHero()).thenReturn(HeroName.NONE);

		assertFalse(deckList.writeDeck(validUnlistedDeck));
	}

	@Test
	@DisplayName("useAsBattleDeck: restituisce false se getDeckByHero restituisce null")
	void testUseAsBattleDeckWhenDeckIsNullReturnsFalse() {
		DeckList deckList = new DeckList();
		DeckList spyDeckList = org.mockito.Mockito.spy(deckList);
		HeroName targetHero = getFirstPlayableHero();

		when(spyDeckList.getDeckByHero(targetHero)).thenReturn(null);

		assertFalse(spyDeckList.useAsBattleDeck(targetHero));
	}

}