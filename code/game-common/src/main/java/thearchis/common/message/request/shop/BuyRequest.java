package thearchis.common.message.request.shop;

import java.io.Serializable;

import thearchis.common.game.card.CardSet;

public class BuyRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private CardSet set;

	public BuyRequest(CardSet set) {
		this.set = set;
		if (!this.validSetToBuy()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : set non può essere BASE_SET o null.");
		}
	}

	public boolean validSetToBuy() {
		return set != CardSet.BASE_SET && set != null;
	}

	/*
	 * Getter & Setter
	 */
	public CardSet getSet() {
		return set;
	}

}