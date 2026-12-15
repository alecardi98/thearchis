package thearchis.common.message.response;

import java.io.Serializable;
import java.util.List;

import thearchis.common.game.state.user.Deck;

public class DeckBuilderResponse implements Serializable {

	private static final long serialVersionUID = 1L;

	private List<Deck> decks;

	public DeckBuilderResponse(List<Deck> decks) {
		if (decks == null) {
			throw new IllegalArgumentException(
					DeckBuilderResponse.class.getSimpleName() + " : decks non può essere null.");
		}
		this.decks = decks;
	}

	public List<Deck> getDecks() {
		return decks;
	}

}
