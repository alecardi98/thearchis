package thearchis.common.game.shop;

import java.io.Serializable;
import thearchis.common.game.card.CardSet;

public class Pack implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final int CARDS_PER_PACK = 5;

	private final CardSet set;
	private final String description;
	private final int cost;

	public Pack(CardSet set, String description, int cost) {
		if (set == null || set == CardSet.BASE_SET) {
			throw new IllegalArgumentException("Pack : cardSet non può essere null o BASE_SET.");
		}
		this.set = set;

		if (description == null) {
			throw new IllegalArgumentException("Pack : description non può essere null.");
		}
		this.description = description;

		if (cost <= 0) {
			throw new IllegalArgumentException("Pack : cost non può essere <= 0.");
		}
		this.cost = cost;
	}

	public int getCardsPerPack() {
		return CARDS_PER_PACK;
	}

	public CardSet getSet() {
		return set;
	}

	public String getDescription() {
		return description;
	}

	public int getCost() {
		return cost;
	}

}