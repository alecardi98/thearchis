package thearchis.common.message.request.deckbuilder;

import java.io.Serializable;

import thearchis.common.game.deck.Deck;

public class ModifyDeckRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private Deck deck;

	public ModifyDeckRequest(Deck deck) {
		if (deck == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : deck non può essere null.");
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
