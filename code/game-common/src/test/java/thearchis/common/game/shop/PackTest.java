package thearchis.common.game.shop;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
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

class PackTest {

	private CardSet getBuyableSet() {
		for (CardSet set : CardSet.values()) {
			if (set.isSetBuyable()) {
				return set;
			}
		}
		fail("Non esiste un CardSet acquistabile");
		return null;
	}

	private CardSet getNonBuyableSet() {
		for (CardSet set : CardSet.values()) {
			if (!set.isSetBuyable()) {
				return set;
			}
		}
		fail("Non esiste un CardSet non acquistabile");
		return null;
	}

	private Card realCard(int id, CardSet set, CardRarity rarity, boolean constrained) {
		return new Spell(id, "Card-" + id, 1, rarity, HeroName.NONE, set, "Desc", constrained);
	}

	@Test
	@DisplayName("Costruttore: crea correttamente un Pack")
	void testValidPackCreation() {
		CardSet set = getBuyableSet();
		Pack pack = new Pack(set, "Nome", "Descrizione", 100);

		assertNotNull(pack);
		assertEquals(set, pack.getSet());
		assertEquals("Nome", pack.getName());
		assertEquals("Descrizione", pack.getDescription());
		assertEquals(100, pack.getCost());
		assertEquals(5, pack.getCardsPerPack());
		assertNotNull(pack.getCards());
		assertTrue(pack.getCards().isEmpty());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cardSet è null o non acquistabile")
	void testInvalidCardSet() {
		assertThrows(IllegalArgumentException.class, () -> new Pack(null, "Nome", "Descrizione", 100));

		CardSet nonBuyable = getNonBuyableSet();
		if (nonBuyable != null) {
			assertThrows(IllegalArgumentException.class, () -> new Pack(nonBuyable, "Nome", "Descrizione", 100));
		}
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se name è null o vuoto")
	void testInvalidName() {
		CardSet set = getBuyableSet();
		assertThrows(IllegalArgumentException.class, () -> new Pack(set, null, "Descrizione", 100));
		assertThrows(IllegalArgumentException.class, () -> new Pack(set, " ", "Descrizione", 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se description è null o vuota")
	void testInvalidDescription() {
		CardSet set = getBuyableSet();
		assertThrows(IllegalArgumentException.class, () -> new Pack(set, "Nome", null, 100));
		assertThrows(IllegalArgumentException.class, () -> new Pack(set, "Nome", " ", 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cost < 0")
	void testInvalidCost() {
		CardSet set = getBuyableSet();
		assertDoesNotThrow(() -> new Pack(set, "Nome", "Descrizione", 0));
		assertThrows(IllegalArgumentException.class, () -> new Pack(set, "Nome", "Descrizione", -50));
	}

	@Test
	@DisplayName("generatePack: lancia IllegalStateException se non ci sono carte sbustabili nel set")
	void testGeneratePackEmptyPoolThrows() {
		CardSet set = getBuyableSet();
		Pack pack = new Pack(set, "Nome", "Descrizione", 100);
		Card constrainedCard = realCard(1, set, CardRarity.COMMON, true);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardsBySet(set)).thenReturn(List.of(constrainedCard));

			assertThrows(IllegalStateException.class, pack::generatePack);
		}
	}

	@Test
	@DisplayName("generatePack: esclude carte constrained e garantisce almeno una RARE o superiore")
	void testGeneratePackSuccessAndGuarantee() {
		CardSet set = getBuyableSet();
		Pack pack = new Pack(set, "Nome", "Descrizione", 100);

		Card constrainedRare = realCard(99, set, CardRarity.RARE, true);
		Card common = realCard(1, set, CardRarity.COMMON, false);
		Card rare = realCard(2, set, CardRarity.RARE, false);
		Card epic = realCard(3, set, CardRarity.EPIC, false);
		Card legendary = realCard(4, set, CardRarity.LEGENDARY, false);

		Map<Integer, Card> cardsById = Map.of(99, constrainedRare, 1, common, 2, rare, 3, epic, 4, legendary);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardsBySet(set)).thenReturn(List.of(constrainedRare, common, rare, epic, legendary));

			pack.generatePack();
		}

		List<Integer> drawn = pack.getCards();
		assertNotNull(drawn);
		assertEquals(pack.getCardsPerPack(), drawn.size());
		assertFalse(drawn.contains(constrainedRare.getId()));
		assertTrue(drawn.stream().map(cardsById::get).anyMatch(c -> c != null && c.getRarity() != CardRarity.COMMON));
	}

	@Test
	@DisplayName("generatePack: applica il fallback se il pool contiene solo COMMON")
	void testGeneratePackFallbackOnlyCommon() {
		CardSet set = getBuyableSet();
		Pack pack = new Pack(set, "Nome", "Descrizione", 100);

		Card common1 = realCard(1, set, CardRarity.COMMON, false);
		Card common2 = realCard(2, set, CardRarity.COMMON, false);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardsBySet(set)).thenReturn(List.of(common1, common2));

			assertDoesNotThrow(pack::generatePack);
			assertEquals(pack.getCardsPerPack(), pack.getCards().size());
		}
	}

	@Test
	@DisplayName("getCards: restituisce una lista non modificabile")
	void testGetCardsUnmodifiable() {
		CardSet set = getBuyableSet();
		Pack pack = new Pack(set, "Nome", "Descrizione", 100);
		List<Integer> cards = pack.getCards();

		assertThrows(UnsupportedOperationException.class, () -> cards.add(1));
	}

}