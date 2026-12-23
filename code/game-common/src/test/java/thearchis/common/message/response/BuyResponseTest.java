package thearchis.common.message.response;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.state.user.Collection;

class BuyResponseTest {

	@Test
	@DisplayName("Costruttore: imposta correttamente coins, collection e cards")
	void testValidConstructorAndGetters() {
		Collection collection = new Collection(0);
		List<Integer> cards = List.of(101);

		BuyResponse response = new BuyResponse(0, collection, cards);

		assertEquals(0, response.getCoins());
		assertSame(collection, response.getCollection());
		assertEquals(cards, response.getCards());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException per coins negativi, collection null o cards null")
	void testInvalidConstructorArguments() {
		Collection collection = new Collection(0);
		List<Integer> cards = List.of();

		assertThrows(IllegalArgumentException.class, () -> new BuyResponse(-1, collection, cards));
		assertThrows(IllegalArgumentException.class, () -> new BuyResponse(100, null, cards));
		assertThrows(IllegalArgumentException.class, () -> new BuyResponse(100, collection, null));
	}

	@Test
	@DisplayName("getCards: restituisce una vista non modificabile")
	void testGetCardsIsUnmodifiable() {
		BuyResponse response = new BuyResponse(50, new Collection(0), List.of(1));
		List<Integer> view = response.getCards();

		assertThrows(UnsupportedOperationException.class, () -> view.add(2));
		assertThrows(UnsupportedOperationException.class, view::clear);
	}

}