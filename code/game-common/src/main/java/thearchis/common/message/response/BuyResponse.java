package thearchis.common.message.response;

import java.io.Serializable;
import java.util.Collections;
import java.util.List;

import thearchis.common.game.state.user.Collection;

public class BuyResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private int coins;
	private Collection collection;
	private List<Integer> cards;

	public BuyResponse(int coins, Collection collection, List<Integer> cards) {
		if (coins < 0) {
			throw new IllegalArgumentException(BuyResponse.class.getSimpleName() + " : coins non può essere negativo.");
		}
		this.coins = coins;

		if (collection == null) {
			throw new IllegalArgumentException(
					BuyResponse.class.getSimpleName() + " : collection non può essere null.");
		}
		this.collection = collection;

		if (cards == null) {
			throw new IllegalArgumentException(BuyResponse.class.getSimpleName() + " : cards non può essere null.");
		}
		this.cards = cards;
	}

	/*
	 * Getter & Setter
	 */
	public int getCoins() {
		return coins;
	}

	public Collection getCollection() {
		return collection;
	}

	public List<Integer> getCards() {
		return Collections.unmodifiableList(cards);
	}

}
