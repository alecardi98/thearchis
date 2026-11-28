package thearchis.common.message.request;

import java.io.Serializable;

import thearchis.common.game.card.Card;

public class CollectionRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	public static final int COLLECTION_REQUEST_VALUE = 0;
	
	private int cardId;

	public CollectionRequest(int cardId) {
		if (cardId < Card.MINIMUM_ID) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : cardId non può essere < " + Card.MINIMUM_ID + ".");
		}
		this.cardId = cardId;
	}

	public CollectionRequest() {
		this.cardId = COLLECTION_REQUEST_VALUE;
	}

	/*
	 * Getter & Setter
	 */
	public int getCardId() {
		return cardId;
	}

	public static int getCollectionRequestValue() {
		return COLLECTION_REQUEST_VALUE;
	}
}
