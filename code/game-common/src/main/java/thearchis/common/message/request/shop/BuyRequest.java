package thearchis.common.message.request.shop;

import java.io.Serializable;

import thearchis.common.game.card.CardSet;

public class BuyRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private CardSet set;

	public BuyRequest(CardSet set) {
		if (set == null || !set.validSetToBuy()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : set non può essere non acquistabile o null.");
		}
		this.set = set;
	}

	/*
	 * Getter & Setter
	 */
	public CardSet getSet() {
		return set;
	}

}