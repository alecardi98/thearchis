package thearchis.common.game.state.user;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;

public class DeckList implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final int DECK_NUMBER = HeroName.getNumberOfPlayableHeroes();

	private final List<Deck> decks;

	public DeckList() {
		this.decks = new ArrayList<>(DECK_NUMBER);
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				decks.add(new Deck(hero));
			}
		}
	}

	public boolean modifyDeck(Deck newDeck) {
		if (newDeck == null || !newDeck.isValid()) {
			return false;
		}

		HeroName hero = newDeck.getHero();
		for (int i = 0; i < decks.size(); i++) {
			if (decks.get(i).getHero() == hero) {
				newDeck.setBattleDeck(false);
				decks.set(i, newDeck);
				return true;
			}
		}
		return false;
	}

	public boolean writeDeck(Deck deck) {
		if (deck == null || !deck.isValid()) {
			return false;
		}

		HeroName hero = deck.getHero();
		for (int i = 0; i < decks.size(); i++) {
			if (decks.get(i).getHero() == hero) {
				decks.set(i, deck);
				return true;
			}
		}
		return false;
	}

	public boolean useAsBattleDeck(HeroName hero) {
		if (hero == null || !hero.isPlayable()) {
			return false;
		}

		Deck deckToUse = getDeckByHero(hero);
		if (deckToUse == null || !deckToUse.isBattleDeckReady()) {
			return false;
		}

		for (Deck deck : decks) {
			deck.setBattleDeck(deck.getHero() == hero);
		}
		return true;
	}

	/*
	 * Getter & Setter
	 */
	public List<Deck> getDecks() {
		return Collections.unmodifiableList(decks);
	}

	public Deck getDeckByHero(HeroName hero) {
		if (hero == null || !hero.isPlayable()) {
			return null;
		}

		for (Deck deck : decks) {
			if (deck.getHero() == hero) {
				return deck;
			}
		}
		return null;
	}

}