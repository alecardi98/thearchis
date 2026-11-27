package thearchis.common.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.withSettings;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.ObjectInputStream;
import java.io.ObjectOutputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.card.Card;
import thearchis.common.game.user.Collection;

class BuyResponseTest {

	@Test
	@DisplayName("Costruttore: imposta correttamente coins, collection e cards (anche con coins = 0)")
	void testValidConstructorAndGetters() {
		Collection collection = new Collection(new HashMap<>(), 100);
		Card mockCard = mock(Card.class);
		List<Card> cards = List.of(mockCard);

		BuyResponse response = new BuyResponse(0, collection, cards);

		assertEquals(0, response.getCoins());
		assertSame(collection, response.getCollection());
		assertSame(cards, response.getCards());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException per coins negativi, collection null o cards null")
	void testInvalidConstructorArguments() {
		Collection collection = new Collection(new HashMap<>(), 50);
		List<Card> cards = List.of();

		assertThrows(IllegalArgumentException.class, () -> new BuyResponse(-1, collection, cards));
		assertThrows(IllegalArgumentException.class, () -> new BuyResponse(100, null, cards));
		assertThrows(IllegalArgumentException.class, () -> new BuyResponse(100, collection, null));
	}

}