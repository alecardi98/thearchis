package thearchis.common.message.response;

import java.io.Serializable;

import thearchis.common.game.state.user.DeckList;

public class DeckBuilderResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private final DeckList deckList;

	public DeckBuilderResponse(DeckList deckList) {
		if (deckList == null) {
			throw new IllegalArgumentException(
					DeckBuilderResponse.class.getSimpleName() + " : deckList non può essere null.");
		}
		this.deckList = deckList;
	}

	/*
	 * Getter & Setter
	 */
	public DeckList getDeckList() {
		return deckList;
	}

}