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
		Pack pack = new Pack(validSet, "Nome", "Descrizione", 100);

		assertNotNull(pack);
		assertEquals(validSet, pack.getSet());
		assertEquals("Nome", pack.getName());
		assertEquals("Descrizione", pack.getDescription());
		assertEquals(100, pack.getCost());
		assertEquals(5, pack.getCardsPerPack());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se cardSet è null o BASE_SET")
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

}