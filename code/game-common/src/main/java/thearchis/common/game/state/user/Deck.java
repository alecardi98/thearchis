package thearchis.common.game.state.user;

import java.io.Serializable;
import java.util.Map;

import thearchis.common.game.hero.HeroName;

public class Deck implements Serializable {

	private static final long serialVersionUID = 1L;

	private HeroName hero;
	private boolean battleDeck;
	private Map<Integer, Integer> cards; // cardId,quantity

	public Deck(HeroName hero, Map<Integer, Integer> cards) {
		if (hero == null || hero == HeroName.NONE) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : hero non può essere null o " + HeroName.NONE + ".");
		}
		this.hero = hero;

		if (cards == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : cards non può essere null.");
		}
		this.cards = cards;

		this.battleDeck = false;
	}

	public void addCard(int cardId, int quantity) {
		if (quantity > 0) {
			cards.put(cardId, cards.getOrDefault(cardId, 0) + quantity);
		}
	}

	/*
	 * Getter & Setter
	 */
	public HeroName getHero() {
		return hero;
	}

	public void setBattleDeck(boolean battleDeck) {
		this.battleDeck = battleDeck;
	}

	public boolean isBattleDeck() {
		return battleDeck;
	}

	public Map<Integer, Integer> getCards() {
		return cards;
	}

}