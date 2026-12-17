package thearchis.common.game.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.user.User;

class GameStateTest {

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se state è null")
	void testConstructorNullStateThrows() {
		assertThrows(IllegalArgumentException.class, () -> new GameState(null));
	}

	@Test
	@DisplayName("setState: lancia IllegalArgumentException se state è null")
	void testSetStateNullThrows() {
		GameState gameState = new GameState(ClientState.NOT_AUTHENTICATED);

		assertThrows(IllegalArgumentException.class, () -> gameState.setState(null));
		assertEquals(ClientState.NOT_AUTHENTICATED, gameState.getState());
	}

	@Test
	@DisplayName("Getter&Setter: verifica i metodi getter e setter")
	void testGetterSetter() {
		User user = mock(User.class);
		GameState gameState = new GameState(ClientState.NOT_AUTHENTICATED);

		assertEquals(gameState.getUser(), null);
		assertEquals(gameState.getState(), ClientState.NOT_AUTHENTICATED);

		gameState.setUser(user);
		gameState.setState(ClientState.IN_COLLECTION);
		assertEquals(gameState.getUser(), user);
		assertEquals(gameState.getState(), ClientState.IN_COLLECTION);
	}

}