package thearchis.common.game.shop;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import thearchis.common.game.card.CardSet;

import static org.junit.jupiter.api.Assertions.*;

class PackTest {

	private CardSet getValidPackSet() {
		for (CardSet set : CardSet.values()) {
			if (set != CardSet.BASE_SET) {
				return set;
			}
		}
		fail("Deve esistere almeno un CardSet diverso da BASE_SET");
		return null;
	}

	@Test
	@DisplayName("Costruttore: crea correttamente un Pack")
	void testValidPackCreation() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "Pacchetto espansione", 100);

		assertNotNull(pack);
		assertEquals(validSet, pack.getSet());
		assertEquals("Pacchetto espansione", pack.getDescription());
		assertEquals(100, pack.getCost());
		assertEquals(5, pack.getCardsPerPack());
	}

	@Test
	@DisplayName("Costruttore: accetta description vuota")
	void testValidPackWithEmptyDescription() {
		CardSet validSet = getValidPackSet();
		Pack pack = new Pack(validSet, "", 50);

		assertNotNull(pack);
		assertEquals("", pack.getDescription());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cardSet è null o BASE_SET")
	void testInvalidCardSet() {
		assertThrows(IllegalArgumentException.class, () -> new Pack(null, "Descrizione", 100));
		assertThrows(IllegalArgumentException.class, () -> new Pack(CardSet.BASE_SET, "Descrizione", 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se description è null")
	void testNullDescription() {
		CardSet validSet = getValidPackSet();
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, null, 100));
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cost <= 0")
	void testInvalidCost() {
		CardSet validSet = getValidPackSet();
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, "Descrizione", 0));
		assertThrows(IllegalArgumentException.class, () -> new Pack(validSet, "Descrizione", -50));
	}

}