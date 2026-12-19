package thearchis.common.game.shop;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;

class PackTest {

	private CardSet getValidPackSet() {
		for (CardSet set : CardSet.values()) {
			if (set.validSetToBuy()) {
				return set;
			}
		}
		fail("Deve esistere almeno un CardSet acquistabile");
		return null;
	}

	private Card mockCard(int id, CardRarity rarity, boolean constrained) {
		Card card = mock(Card.class);
		lenient().when(card.getId()).thenReturn(id);
		lenient().when(card.getRarity()).thenReturn(rarity);
		lenient().when(card.isConstrained()).thenReturn(constrained);
		return card;
	}

	@Test
	@DisplayName("Costruttore: crea correttamente un Pack")
	void testValidPackCreation() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "Nome", "Descrizione", 100);

		assertNotNull(pack);
		assertEquals(validSet, pack.getSet());
		assertEquals("Nome", pack.getName());
		assertEquals("Descrizione", pack.getDescription());
		assertEquals(100, pack.getCost());
		assertEquals(5, pack.getCardsPerPack());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cardSet è null o non acquistabile")
	void testInvalidCardSet() {
		assertThrows(IllegalArgumentException.class, () -> new Pack(null, "Nome", "Descrizione", 100));
		assertThrows(IllegalArgumentException.class, () -> new Pack(CardSet.BASE_SET, "Nome", "Descrizione", 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se name è null o vuoto")
	void testInvalidName() {
		CardSet validSet = getValidPackSet();
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, null, "Descrizione", 100));
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, " ", "Descrizione", 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se description è null o vuota")
	void testInvalidDescription() {
		CardSet validSet = getValidPackSet();
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, "Nome", null, 100));
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, "Nome", " ", 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cost < 0")
	void testInvalidCost() {
		CardSet validSet = getValidPackSet();
		assertDoesNotThrow(() -> new Pack(validSet, "Nome", "Descrizione", 0));
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, "Nome", "Descrizione", -50));
	}

	@Test
	@DisplayName("generatePack: lancia IllegalStateException se non ci sono carte sbustabili nel set")
	void testGeneratePackEmptyPoolThrows() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "Nome", "Descrizione", 100);
		Card constrainedCard = mockCard(1, CardRarity.COMMON, true);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardsBySet(validSet)).thenReturn(List.of(constrainedCard));

			assertThrows(IllegalStateException.class, pack::generatePack);
		}
	}

	@Test
	@DisplayName("generatePack: esclude carte constrained e garantisce almeno una RARE o superiore")
	void testGeneratePackSuccessAndGuarantee() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "Nome", "Descrizione", 100);

		Card constrainedRare = mockCard(99, CardRarity.RARE, true);
		Card common = mockCard(1, CardRarity.COMMON, false);
		Card rare = mockCard(2, CardRarity.RARE, false);
		Card epic = mockCard(3, CardRarity.EPIC, false);
		Card legendary = mockCard(4, CardRarity.LEGENDARY, false);

		try (MockedStatic<MasterSet> mockedMasterSet = mockStatic(MasterSet.class)) {
			MasterSet mockMasterSet = mock(MasterSet.class);
			mockedMasterSet.when(MasterSet::getInstance).thenReturn(mockMasterSet);
			when(mockMasterSet.getCardsBySet(validSet))
					.thenReturn(List.of(constrainedRare, common, rare, epic, legendary));

			pack.generatePack();
		}

		List<Card> drawn = pack.getCards();
		assertNotNull(drawn);
		assertEquals(pack.getCardsPerPack(), drawn.size());
		assertFalse(drawn.contains(constrainedRare));
		assertTrue(drawn.stream().anyMatch(c -> c.getRarity() != CardRarity.COMMON));
	}

	@Test
	@DisplayName("rollRarity: con guaranteedRareOrHigher non restituisce mai COMMON")
	void testRollRarityGuaranteedRareOrHigher() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "Nome", "Descrizione", 100);
		Random random = new Random(42L);

		for (int i = 0; i < 200; i++) {
			CardRarity rolled = pack.rollRarity(random, true);
			assertTrue(rolled != CardRarity.COMMON);
		}
	}

	@Test
	@DisplayName("pickCardFromPool: applica fallback su RARE e poi su COMMON se la rarità richiesta manca")
	void testPickCardFromPoolFallback() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "Nome", "Descrizione", 100);
		Random random = new Random(42L);

		Card rare = mockCard(2, CardRarity.RARE, false);
		Map<CardRarity, List<Card>> rareOnlyPool = Map.of(CardRarity.RARE, List.of(rare));
		assertEquals(rare, pack.pickCardFromPool(rareOnlyPool, CardRarity.LEGENDARY, validSet, random));

		Card common = mockCard(1, CardRarity.COMMON, false);
		Map<CardRarity, List<Card>> commonOnlyPool = Map.of(CardRarity.COMMON, List.of(common));
		assertEquals(common, pack.pickCardFromPool(commonOnlyPool, CardRarity.EPIC, validSet, random));
	}

}