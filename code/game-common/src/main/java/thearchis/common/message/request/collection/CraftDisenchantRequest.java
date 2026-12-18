package thearchis.common.message.request.collection;

import java.io.Serializable;

import thearchis.common.game.card.Card;

public class CraftDisenchantRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private int cardId;

	public CraftDisenchantRequest(int cardId) {
		if (cardId < Card.MINIMUM_ID) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : cardId non può essere < " + Card.MINIMUM_ID + ".");
		}
		this.cardId = cardId;
	}

	/*
	 * Getter & Setter
	 */
	public int getCardId() {
		return cardId;
	}

}
