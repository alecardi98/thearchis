package thearchis.common.message.request;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.ClientState;
import thearchis.common.message.request.BackNavigationRequest;

class BackNavigationRequestTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente destination")
	void testConstructor() {
		BackNavigationRequest backNavigationData = new BackNavigationRequest(ClientState.MAIN_MENU);
		assertNotNull(backNavigationData);
		assertEquals(ClientState.MAIN_MENU, backNavigationData.getDestination());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se destination è null")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new BackNavigationRequest(null));
	}

}
