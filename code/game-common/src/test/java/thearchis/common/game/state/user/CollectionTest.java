package thearchis.common.game.state.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;

class CollectionTest {

	private MockedStatic<MasterSet> stubMasterSetWithAnyCard() {
		MockedStatic<MasterSet> mocked = mockStatic(MasterSet.class);
		MasterSet masterSet = mock(MasterSet.class);
		mocked.when(MasterSet::getInstance).thenReturn(masterSet);
		when(masterSet.getCardById(anyInt())).thenReturn(mock(Card.class));
		return mocked;
	}

	@Test
	@DisplayName("Costruttore: crea correttamente una Collection")
	void testValidCollectionCreation() {
		Collection collection = new Collection(0);
		assertEquals(0, collection.getDust());
		assertNotNull(collection.getCards());
		assertTrue(collection.getCards().isEmpty());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se dust < 0")
	void testConstructorNegativeDust() {
		assertThrows(IllegalArgumentException.class, () -> new Collection(-1));
	}

	@Test
	@DisplayName("addCard: ignora carte inesistenti e incrementa la quantità se presenti")
	void testAddCard() {
		Collection collection = new Collection(0);
		assertEquals(0, collection.getCardQuantity(10));

		try (MockedStatic<MasterSet> mocked = mockStatic(MasterSet.class)) {
			MasterSet masterSet = mock(MasterSet.class);
			mocked.when(MasterSet::getInstance).thenReturn(masterSet);
			when(masterSet.getCardById(999)).thenReturn(null);
			when(masterSet.getCardById(10)).thenReturn(mock(Card.class));

			collection.addCard(999);
			assertEquals(0, collection.getCardQuantity(999));

			collection.addCard(10);
			assertEquals(1, collection.getCardQuantity(10));

			collection.addCard(10);
			assertEquals(2, collection.getCardQuantity(10));
		}
	}

	@Test
	@DisplayName("removeCard: gestisce carta assente, copia singola e copie multiple")
	void testRemoveCard() {
		Collection collection = new Collection(0);
		assertFalse(collection.removeCard(1));

		try (MockedStatic<MasterSet> ignored = stubMasterSetWithAnyCard()) {
			collection.addCard(1);
			collection.addCard(1);
		}

		assertTrue(collection.removeCard(1));
		assertEquals(1, collection.getCardQuantity(1));

		assertTrue(collection.removeCard(1));
		assertEquals(0, collection.getCardQuantity(1));
		assertFalse(collection.getCards().containsKey(1));
	}

	@Test
	@DisplayName("alterDust: aggiorna dust, blocca sotto zero e gestisce overflow")
	void testAlterDust() {
		Collection collection = new Collection(100);

		assertTrue(collection.alterDust(50));
		assertEquals(150, collection.getDust());

		assertTrue(collection.alterDust(0));
		assertEquals(150, collection.getDust());

		assertFalse(collection.alterDust(-200));
		assertEquals(150, collection.getDust());

		assertTrue(collection.alterDust(-150));
		assertEquals(0, collection.getDust());

		assertFalse(collection.alterDust(Integer.MIN_VALUE));
		assertEquals(0, collection.getDust());

		Collection nearMax = new Collection(Integer.MAX_VALUE);
		assertFalse(nearMax.alterDust(1));
		assertEquals(Integer.MAX_VALUE, nearMax.getDust());
	}

	@Test
	@DisplayName("getCards: ritorna una vista non modificabile di cards")
	void testGetCards() {
		Collection collection = new Collection(0);

		try (MockedStatic<MasterSet> ignored = stubMasterSetWithAnyCard()) {
			collection.addCard(10);
			collection.addCard(10);
			collection.addCard(20);
		}

		Map<Integer, Integer> expected = Map.of(10, 2, 20, 1);
		assertEquals(expected, collection.getCards());

		Map<Integer, Integer> view = collection.getCards();
		assertThrows(UnsupportedOperationException.class, () -> view.put(30, 1));
		assertThrows(UnsupportedOperationException.class, () -> view.remove(10));
	}

}