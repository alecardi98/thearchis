package thearchis.common.game.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.user.User;

class GameStateTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente GameState e defaultUser")
	void testConstructor() {
		GameState gameState = new GameState();
		assertEquals(ClientState.NOT_AUTHENTICATED, gameState.getState());

		User defaultUser = gameState.getUser();
		assertNotNull(defaultUser);
		assertEquals("defaultUser", defaultUser.getNickname());
		assertEquals(0, defaultUser.getCoins());
		assertEquals(0, defaultUser.getWins());
		assertEquals(0, defaultUser.getLosses());
		assertNotNull(defaultUser.getCollection());
		assertEquals(0, defaultUser.getCollection().getDust());
		assertNotNull(defaultUser.getDeckList());
	}

	@Test
	@DisplayName("setState: lancia IllegalArgumentException se state è null")
	void testSetStateNullThrows() {
		GameState gameState = new GameState();

		assertThrows(IllegalArgumentException.class, () -> gameState.setState(null));
		assertEquals(ClientState.NOT_AUTHENTICATED, gameState.getState());
	}

	@Test
	@DisplayName("setUser: lancia IllegalArgumentException se user è null")
	void testSetUserNullThrows() {
		GameState gameState = new GameState();
		User initialUser = gameState.getUser();

		assertThrows(IllegalArgumentException.class, () -> gameState.setUser(null));
		assertSame(initialUser, gameState.getUser());
	}

	@Test
	@DisplayName("Getter&Setter: verifica i metodi getter e setter")
	void testGetterSetter() {
		User user = mock(User.class);
		GameState gameState = new GameState();

		assertEquals("defaultUser", gameState.getUser().getNickname());
		assertEquals(ClientState.NOT_AUTHENTICATED, gameState.getState());

		gameState.setUser(user);
		gameState.setState(ClientState.IN_COLLECTION);
		assertSame(user, gameState.getUser());
		assertEquals(ClientState.IN_COLLECTION, gameState.getState());
	}

}