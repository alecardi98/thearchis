package thearchis.common.message.request;

import java.io.Serializable;

import thearchis.common.game.card.CardSet;

public class ShopRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private CardSet set;

	public ShopRequest(CardSet set) {
		// Costruttore della BUY_REQUEST
		if (!validSetToBuy(set)) {
			throw new IllegalArgumentException(
					this.getClass().getPackageName() + " : set non può essere BASE_SET o null.");
		}
		this.set = set;
	}

	public ShopRequest() {
		// Costruttore della SHOP_REQUEST
	}

	public CardSet getSet() {
		return set;
	}

	public boolean validSetToBuy(CardSet set) {
		if (set == CardSet.BASE_SET || set == null) {
			return false;
		}
		return true;
	}

}