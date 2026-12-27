package thearchis.common.game.deck;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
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

	private final HeroName hero;
	private boolean battleDeck;
	private final Map<Integer, Integer> cards; // cardId,quantity

	public Deck(HeroName hero) {
		if (hero == null || !hero.isPlayable()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : hero non può essere null o non giocabile.");
		}
		this.hero = hero;

		this.cards = new HashMap<>();
		this.battleDeck = false;
	}

	public boolean addCard(int cardId) {
		Card card = MasterSet.getInstance().getCardById(cardId);
		if (card == null) {
			return false;
		}

		HeroName cardHero = card.getHero();
		CardRarity cardRarity = card.getRarity();
		int cardLimit = (cardRarity == CardRarity.LEGENDARY ? MAX_COPIES_LEGENDARY : MAX_COPIES_STANDARD);

		if (getSize() < MAX_DECK_SIZE && (cardHero == HeroName.NONE || cardHero == this.hero)) {
			int currentCount = cards.getOrDefault(cardId, 0);
			if (currentCount < cardLimit) {
				cards.put(cardId, currentCount + 1);
				return true;
			}
		}
		return false;
	}

	public boolean removeCard(int cardId) {
		Card card = MasterSet.getInstance().getCardById(cardId);
		if (card == null) {
			return false;
		}

		if (cards.containsKey(cardId)) {
			int currentCount = cards.getOrDefault(cardId, 0);
			if (currentCount > 1) {
				cards.put(cardId, currentCount - 1);
				return true;
			} else {
				cards.remove(cardId);
				return true;
			}
		}

		return false;
	}

	public boolean isValid() {
		for (Map.Entry<Integer, Integer> entry : cards.entrySet()) {
			Integer cardId = entry.getKey();
			Integer quantity = entry.getValue();

			Card card = MasterSet.getInstance().getCardById(cardId);
			if (card == null) {
				return false;
			}

			HeroName cardHero = card.getHero();
			if (cardHero.isPlayable() && cardHero != hero) {
				return false;
			}

			int maxCopies = (card.getRarity() == CardRarity.LEGENDARY) ? MAX_COPIES_LEGENDARY : MAX_COPIES_STANDARD;
			if (quantity > maxCopies || quantity < 1) {
				return false;
			}
		}

		if (getSize() > MAX_DECK_SIZE) {
			return false;
		}

		return true;
	}

	public boolean isBattleDeckReady() {
		return isValid() && getSize() == MAX_DECK_SIZE;

	}

	public int getSize() {
		int size = 0;
		for (int quantity : cards.values()) {
			size += quantity;
		}
		return size;
	}

	/*
	 * Getter & Setter
	 */
	public int getMaxDeckSize() {
		return MAX_DECK_SIZE;
	}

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
		return Collections.unmodifiableMap(cards);
	}

}