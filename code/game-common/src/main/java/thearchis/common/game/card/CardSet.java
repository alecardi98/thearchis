package thearchis.common.game.card;

public enum CardSet {
	BASE_SET, CLASSIC_SET;

	public boolean isSetBuyable() {
		return this != BASE_SET;
	}
}
