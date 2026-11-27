package thearchis.common.message;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.message.request.AuthenticationRequest;

class MessageTest {

	@Test
	@DisplayName("Costruttore: inizializza correttamente type e data")
	void testConstructor() {

		AuthenticationRequest data = new AuthenticationRequest("user", "psw");
		Message message = new Message(MessageType.LOGIN_REQUEST, data);
		assertNotNull(message);
		assertEquals(MessageType.LOGIN_REQUEST, message.getType());
		assertEquals(data, message.getData());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se type è null")
	void testConstructorInvalidFields() {

		assertDoesNotThrow(() -> new Message(MessageType.COLLECTION_REQUEST, null));
		assertThrows(IllegalArgumentException.class, () -> new Message(null, null));
	}

}
