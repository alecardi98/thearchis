package thearchis.common.game.state.user;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;

public class Collection implements Serializable {

	private static final long serialVersionUID = 1L;

	private final Map<Integer, Integer> cards; // cardId, quantity
	private int dust;

	public Collection(int dust) {
		if (dust < 0) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : dust non può essere < 0.");
		}
		this.dust = dust;

		cards = new HashMap<>();
	}

	public void addCard(int cardId) {
		Card card = MasterSet.getInstance().getCardById(cardId);
		if (card == null) {
			return;
		}
		cards.put(cardId, cards.getOrDefault(cardId, 0) + 1);
	}

	public boolean removeCard(int cardId) {
		int currentCount = cards.getOrDefault(cardId, 0);

		if (currentCount <= 0) {
			return false;
		}

		if (currentCount == 1) {
			cards.remove(cardId);
		} else {
			cards.put(cardId, currentCount - 1);
		}

		return true;
	}

	public boolean alterDust(int value) {
		try {
			int updatedDust = Math.addExact(dust, value);
			if (updatedDust < 0) {
				return false;
			}
			dust = updatedDust;
			return true;
		} catch (ArithmeticException e) {
			return false;
		}
	}

	/*
	 * Getter & Setter
	 */
	public int getCardQuantity(int cardId) {
		return cards.getOrDefault(cardId, 0);
	}

	public Map<Integer, Integer> getCards() {
		return Collections.unmodifiableMap(cards);
	}

	public int getDust() {
		return dust;
	}
}