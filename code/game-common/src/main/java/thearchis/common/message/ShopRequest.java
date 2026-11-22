package thearchis.common.message;

import java.io.Serializable;

import thearchis.common.game.card.CardSet;

public class ShopRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private CardSet set;

	public ShopRequest(CardSet set) {
		if (set == CardSet.BASE_SET || set == null) {
			throw new IllegalArgumentException("ShopRequest : set non può essere BASE_SET o null.");
		}
		this.set = set;
	}

	public ShopRequest() {
	}

	public CardSet getSet() {
		return set;
	}
}