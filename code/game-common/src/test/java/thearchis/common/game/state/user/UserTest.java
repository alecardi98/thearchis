package thearchis.common.game.state.user;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;

import java.util.ArrayList;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class UserTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente un user")
	void testValidUserCreation() {
		Collection collection = mock(Collection.class);
		HeroName validHero = HeroName.values()[0] != HeroName.NONE ? HeroName.values()[0] : HeroName.values()[1];
		ArrayList<Deck> decks = new ArrayList<>();
		decks.add(new Deck(validHero, new HashMap<>()));
		DeckList deckList = new DeckList(decks);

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
		Collection collection = mock(Collection.class);
		DeckList deckList = new DeckList(new ArrayList<>());

		assertThrows(IllegalArgumentException.class, () -> new User(null, 100, collection, deckList, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("   ", 100, collection, deckList, 0, 0));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per valori numerici negativi")
	void testConstructorNegativeNumbers() {
		Collection collection = mock(Collection.class);
		DeckList deckList = new DeckList(new ArrayList<>());

		assertThrows(IllegalArgumentException.class, () -> new User("nick", -1, collection, deckList, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, deckList, -1, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, deckList, 0, -1));
	}

	@Test
	@DisplayName("Costruttore: IllegalArgumentException per collection o deckList null")
	void testConstructorNullObjects() {
		Collection collection = mock(Collection.class);
		DeckList deckList = new DeckList(new ArrayList<>());

		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, null, deckList, 0, 0));
		assertThrows(IllegalArgumentException.class, () -> new User("nick", 100, collection, null, 0, 0));
	}

	@Test
	@DisplayName("setNickname: IllegalArgumentException se nickname null o vuoto")
	void testSetNickname() {
		DeckList deckList = new DeckList(new ArrayList<>());
		User user = new User("nick", 50, mock(Collection.class), deckList, 1, 1);

		user.setNickname("user");
		assertEquals("user", user.getNickname());

		assertThrows(IllegalArgumentException.class, () -> user.setNickname(null));
		assertThrows(IllegalArgumentException.class, () -> user.setNickname("  "));
	}

	@Test
	@DisplayName("setCollection: IllegalArgumentException se collection null")
	void testSetCollection() {
		DeckList deckList = new DeckList(new ArrayList<>());
		User user = new User("nick", 50, mock(Collection.class), deckList, 1, 1);
		Collection newCollection = mock(Collection.class);

		user.setCollection(newCollection);
		assertSame(newCollection, user.getCollection());

		assertThrows(IllegalArgumentException.class, () -> user.setCollection(null));
	}

	@Test
	@DisplayName("setCoins: IllegalArgumentException se coins < 0")
	void testSetCoins() {
		DeckList deckList = new DeckList(new ArrayList<>());
		User user = new User("nick", 50, mock(Collection.class), deckList, 1, 1);

		user.setCoins(120);
		assertEquals(120, user.getCoins());

		assertThrows(IllegalArgumentException.class, () -> user.setCoins(-1));
	}

	@Test
	@DisplayName("setDeckList: IllegalArgumentException se deckList null")
	void testSetDeckList() {
		DeckList initialDeckList = new DeckList(new ArrayList<>());
		User user = new User("nick", 50, mock(Collection.class), initialDeckList, 1, 1);
		HeroName validHero = HeroName.values()[0] != HeroName.NONE ? HeroName.values()[0] : HeroName.values()[1];
		ArrayList<Deck> decks = new ArrayList<>();
		decks.add(new Deck(validHero, new HashMap<>()));
		DeckList newDeckList = new DeckList(decks);

		user.setDeckList(newDeckList);
		assertSame(newDeckList, user.getDeckList());

		assertThrows(IllegalArgumentException.class, () -> user.setDeckList(null));
	}

}