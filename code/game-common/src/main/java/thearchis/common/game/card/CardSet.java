package thearchis.common.game.card;

public enum CardSet {
	BASE_SET, CLASSIC_SET;

	public boolean validSetToBuy() {
		return this != BASE_SET;
	}
}
