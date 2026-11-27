package thearchis.common.game.card;

public enum CardRarity {
	COMMON(40, 5, 75.0, 0.0), RARE(100, 20, 20.0, 80.0), EPIC(400, 100, 4.0, 16.0), LEGENDARY(1600, 400, 1.0, 4.0);

	private final int craftCost;
	private final int disenchantValue;
	private final double standardDropChance;
	private final double guaranteedDropChance;

	CardRarity(int craftCost, int disenchantValue, double standardDropChance, double guaranteedDropChance) {
		this.craftCost = craftCost;
		this.disenchantValue = disenchantValue;
		this.standardDropChance = standardDropChance;
		this.guaranteedDropChance = guaranteedDropChance;
	}

	public int getCraftCost() {
		return craftCost;
	}

	public int getDisenchantValue() {
		return disenchantValue;
	}

	public double getStandardDropChance() {
		return standardDropChance;
	}

	public double getGuaranteedDropChance() {
		return guaranteedDropChance;
	}

}