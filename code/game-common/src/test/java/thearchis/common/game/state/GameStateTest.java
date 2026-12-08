package thearchis.common.game.state;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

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

}