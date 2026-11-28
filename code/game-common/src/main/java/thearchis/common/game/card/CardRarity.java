package thearchis.common.game.card;

public enum CardRarity {
	COMMON(40, 5, 75.0), RARE(100, 20, 20.0), EPIC(400, 100, 4.0), LEGENDARY(1600, 400, 1.0);

	private final int craftCost;
	private final int disenchantValue;
	private final double dropChance;

	CardRarity(int craftCost, int disenchantValue, double dropChance) {
		this.craftCost = craftCost;
		this.disenchantValue = disenchantValue;
		this.dropChance = dropChance;
	}

	public int getCraftCost() {
		return craftCost;
	}

	public int getDisenchantValue() {
		return disenchantValue;
	}

	public double getDropChance() {
		return dropChance;
	}

}