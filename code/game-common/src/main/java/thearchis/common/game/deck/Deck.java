package thearchis.common.game.deck;

import java.io.Serializable;
import java.util.Map;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.hero.HeroName;

public class Deck implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final int MAX_DECK_SIZE = 30;
	private static final int MAX_COPIES_STANDARD = 2;
	private static final int MAX_COPIES_LEGENDARY = 1;

	private HeroName hero;
	private boolean battleDeck;
	private Map<Integer, Integer> cards; // cardId,quantity

	public Deck(HeroName hero, Map<Integer, Integer> cards) {
		if (hero == null || !hero.isPlayable()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : hero non può essere null o non giocabile.");
		}
		this.hero = hero;

		if (cards == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : cards non può essere null.");
		}
		this.cards = cards;

		this.battleDeck = false;
	}

	public void addCard(int cardId) {
		if (cards.containsKey(cardId)) {
			cards.put(cardId, cards.get(cardId) + 1);
		} else {
			cards.put(cardId, 1);
		}
	}

	public boolean isDeckValid() {
		int totalCards = 0;

		for (Map.Entry<Integer, Integer> entry : cards.entrySet()) {
			Integer cardId = entry.getKey();
			Integer quantity = entry.getValue();

			totalCards += quantity;
			if (totalCards > MAX_DECK_SIZE) {
				return false;
			}

			Card card = MasterSet.getInstance().getCardById(cardId);
			if (card == null) {
				return false;
			}

			HeroName cardHero = card.getHero();
			if (cardHero != HeroName.NONE && cardHero != hero) {
				return false;
			}

			int maxCopies = (card.getRarity() == CardRarity.LEGENDARY) ? MAX_COPIES_LEGENDARY : MAX_COPIES_STANDARD;
			if (quantity > maxCopies) {
				return false;
			}
		}

		return true;
	}

	public boolean isBattleDeckReady() {
		int totalCards = 0;
		for (Integer quantity : cards.values()) {
			totalCards += quantity;
		}

		if (totalCards != MAX_DECK_SIZE) {
			return false;
		}

		return true;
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