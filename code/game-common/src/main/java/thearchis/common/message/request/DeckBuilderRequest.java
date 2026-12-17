package thearchis.common.message.request;

import java.io.Serializable;

import thearchis.common.game.state.user.Deck;

public class DeckBuilderRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private Deck deck;

	public DeckBuilderRequest() {
	}

	public DeckBuilderRequest(Deck deck) {
		if (deck == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : deck non può essere null .");
		}
		this.deck = deck;
	}

	/*
	 * Getter & Setter
	 */
	public Deck getDeck() {
		return deck;
	}

}
