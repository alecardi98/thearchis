package thearchis.common.game.state.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class UserTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente un user")
	void testValidUserCreation() {
		Collection collection = mock(Collection.class);
		List<Deck> decks = new ArrayList<>();
		decks.add(mock(Deck.class));

		User user = new User("nick", 100, collection, decks, 1, 0);

		assertEquals("nick", user.getNickname());
		assertEquals(100, user.getCoins());
		assertSame(collection, user.getCollection());
		assertSame(decks, user.getDecks());
		assertSame(1, user.getWins());
		assertSame(0, user.getLosses());
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per nickname null o vuoto")
	void testConstructorInvalidNickname() {
		Collection collection = mock(Collection.class);
		List<Deck> decks = Collections.emptyList();

		assertThrows(IllegalArgumentException.class, () -> new User(null, 100, collection, decks, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("   ", 100, collection, decks, 0, 0));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per valori numerici negativi")
	void testConstructorNegativeNumbers() {
		Collection collection = mock(Collection.class);
		List<Deck> decks = Collections.emptyList();

		assertThrows(IllegalArgumentException.class, () -> new User("nick", -1, collection, decks, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, decks, -1, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, decks, 0, -1));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per collection o decks null")
	void testConstructorNullObjects() {
		Collection collection = mock(Collection.class);
		List<Deck> decks = Collections.emptyList();

		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, null, decks, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, null, 0, 0));
	}

	@Test
	@DisplayName("setNickname: IllegalArgumentException se nickname null o vuoto")
	void testSetNickname() {
		User user = new User("nick", 50, mock(Collection.class), Collections.emptyList(), 1, 1);

		user.setNickname("user");
		assertEquals("user", user.getNickname());

		assertThrows(IllegalArgumentException.class, () -> user.setNickname(null));
		assertThrows(IllegalArgumentException.class, () -> user.setNickname("  "));
	}

	@Test
	@DisplayName("setCollection: IllegalArgumentException se collection null")
	void testSetCollection() {
		User user = new User("nick", 50, mock(Collection.class), Collections.emptyList(), 1, 1);
		Collection newCollection = mock(Collection.class);

		user.setCollection(newCollection);
		assertSame(newCollection, user.getCollection());

		assertThrows(IllegalArgumentException.class, () -> user.setCollection(null));
	}

	@Test
	@DisplayName("setCoins: IllegalArgumentException se coins < 0")
	void testSetCoins() {
		User user = new User("nick", 50, mock(Collection.class), Collections.emptyList(), 1, 1);

		user.setCoins(120);
		assertEquals(120, user.getCoins());

		assertThrows(IllegalArgumentException.class, () -> user.setCoins(-1));
	}

	@Test
	@DisplayName("setDecks: IllegalArgumentException se decks null")
	void testSetDecks() {
		User user = new User("nick", 50, mock(Collection.class), Collections.emptyList(), 1, 1);
		List<Deck> newDecks = new ArrayList<>();
		newDecks.add(mock(Deck.class));

		user.setDecks(newDecks);
		assertSame(newDecks, user.getDecks());

		assertThrows(IllegalArgumentException.class, () -> user.setDecks(null));
	}

}