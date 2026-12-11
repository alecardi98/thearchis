package thearchis.common.game.shop;

import java.io.Serializable;
import thearchis.common.game.card.CardSet;

public class Pack implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final int CARDS_PER_PACK = 5;

	private final CardSet set;
	private final String name;
	private final String description;
	private final int cost;

	public Pack(CardSet set, String name, String description, int cost) {
		if (set == null || set == CardSet.BASE_SET) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : set non può essere null o " + CardSet.BASE_SET + ".");
		}
		this.set = set;

		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : name non può essere null o vuoto.");
		}
		this.name = name;

		if (description == null || description.isBlank()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : description non può essere null o vuota.");
		}
		this.description = description;

		if (cost < 0) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : cost non può essere < 0.");
		}
		this.cost = cost;
	}

	/*
	 * Getter & Setter
	 */
	public int getCardsPerPack() {
		return CARDS_PER_PACK;
	}

	public CardSet getSet() {
		return set;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public int getCost() {
		return cost;
	}

}