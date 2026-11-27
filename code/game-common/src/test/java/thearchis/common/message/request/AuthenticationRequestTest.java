package thearchis.common.message.request;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.message.request.AuthenticationRequest;

import static org.junit.jupiter.api.Assertions.*;

class AuthenticationRequestTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente nickname e password")
	void testConstructor() {
		AuthenticationRequest authData = new AuthenticationRequest("user", "psw");
		assertNotNull(authData);
		assertEquals("user", authData.getNickname());
		assertEquals("psw", authData.getPassword());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se nickname o password sono null o vuoti")
	void testConstructorInvalidFields() {
		assertThrows(IllegalArgumentException.class, () -> new AuthenticationRequest(null, "psw"));
		assertThrows(IllegalArgumentException.class, () -> new AuthenticationRequest("", "psw"));
		assertThrows(IllegalArgumentException.class, () -> new AuthenticationRequest("   ", "psw"));
		assertThrows(IllegalArgumentException.class, () -> new AuthenticationRequest("user", null));
		assertThrows(IllegalArgumentException.class, () -> new AuthenticationRequest("user", ""));
		assertThrows(IllegalArgumentException.class, () -> new AuthenticationRequest("user", "   "));
	}

}