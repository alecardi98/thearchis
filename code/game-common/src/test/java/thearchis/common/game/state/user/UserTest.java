package thearchis.common.game.state.user;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class UserTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente un user")
	void testValidUserCreation() {
		Collection collection = mock(Collection.class);
		DeckList deckList = new DeckList();

		User user = new User("nick", 100, collection, deckList, 1, 0);

		assertEquals("nick", user.getNickname());
		assertEquals(100, user.getCoins());
		assertSame(collection, user.getCollection());
		assertSame(deckList, user.getDeckList());
		assertEquals(1, user.getWins());
		assertEquals(0, user.getLosses());
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per nickname null o vuoto")
	void testConstructorInvalidNickname() {
		Collection collection = new Collection(0);
		DeckList deckList = new DeckList();

		assertThrows(IllegalArgumentException.class, () -> new User(null, 100, collection, deckList, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("   ", 100, collection, deckList, 0, 0));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per valori numerici negativi")
	void testConstructorNegativeNumbers() {
		Collection collection = new Collection(0);
		DeckList deckList = new DeckList();

		assertThrows(IllegalArgumentException.class, () -> new User("nick", -1, collection, deckList, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, deckList, -1, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, deckList, 0, -1));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per collection o deckList null")
	void testConstructorNullObjects() {
		Collection collection = new Collection(0);
		DeckList deckList = new DeckList();

		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, null, deckList, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, null, 0, 0));
	}

	@Test
	@DisplayName("setCollection: IllegalArgumentException se collection null")
	void testSetCollection() {
		DeckList deckList = new DeckList();
		Collection collection = new Collection(0);
		User user = new User("nick", 50, collection, deckList, 1, 1);
		Collection newCollection = new Collection(0);

		user.setCollection(newCollection);
		assertSame(newCollection, user.getCollection());

		assertThrows(IllegalArgumentException.class, () -> user.setCollection(null));
	}

	@Test
	@DisplayName("setDeckList: IllegalArgumentException se deckList null")
	void testSetDeckList() {
		DeckList deckList = new DeckList();
		Collection collection = new Collection(0);
		User user = new User("nick", 50, collection, deckList, 1, 1);

		DeckList newDeckList = new DeckList();

		user.setDeckList(newDeckList);
		assertSame(newDeckList, user.getDeckList());

		assertThrows(IllegalArgumentException.class, () -> user.setDeckList(null));
	}

	@Test
	@DisplayName("setCoins: aggiorna il saldo se positivo e lancia IllegalArgumentException se negativo")
	void testSetCoins() {
		User user = new User("nick", 50, new Collection(0), new DeckList(), 1, 1);

		user.setCoins(200);
		assertEquals(200, user.getCoins());

		assertThrows(IllegalArgumentException.class, () -> user.setCoins(-1));
		assertEquals(200, user.getCoins());
	}

	@Test
	@DisplayName("alterCoins: aggiorna coins, blocca sotto zero e gestisce overflow/underflow")
	void testAlterCoins() {
		User user = new User("nick", 100, new Collection(0), new DeckList(), 0, 0);

		assertTrue(user.alterCoins(50));
		assertEquals(150, user.getCoins());

		assertTrue(user.alterCoins(0));
		assertEquals(150, user.getCoins());

		assertFalse(user.alterCoins(-200));
		assertEquals(150, user.getCoins());

		assertTrue(user.alterCoins(-150));
		assertEquals(0, user.getCoins());

		assertFalse(user.alterCoins(Integer.MIN_VALUE));
		assertEquals(0, user.getCoins());

		User nearMax = new User("max", Integer.MAX_VALUE, new Collection(0), new DeckList(), 0, 0);
		assertFalse(nearMax.alterCoins(1));
		assertEquals(Integer.MAX_VALUE, nearMax.getCoins());
	}

	@Test
	@DisplayName("addWin e addLoss: incrementano i contatori e bloccano l'overflow")
	void testWinsAndLosses() {
		User user = new User("nick", 0, new Collection(0), new DeckList(), 0, 0);

		assertTrue(user.addWin());
		assertTrue(user.addLoss());
		assertEquals(1, user.getWins());
		assertEquals(1, user.getLosses());

		User maxed = new User("maxed", 0, new Collection(0), new DeckList(), Integer.MAX_VALUE, Integer.MAX_VALUE);
		assertFalse(maxed.addWin());
		assertFalse(maxed.addLoss());
		assertEquals(Integer.MAX_VALUE, maxed.getWins());
		assertEquals(Integer.MAX_VALUE, maxed.getLosses());
	}

}