package thearchis.common.message.request;

import java.io.Serializable;

public class CollectionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private int cardId;

	public CollectionRequest(int cardId) {
		if (cardId < 1) {
			throw new IllegalArgumentException(this.getClass().getPackageName() + " : cardId non può essere < 1.");
		}
		this.cardId = cardId;
	}

	public CollectionRequest() {
		this.cardId = 0;
	}

	/*
	 * Getter & Setter
	 */
	public int getCardId() {
		return cardId;
	}
}
