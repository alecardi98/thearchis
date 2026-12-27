package thearchis.common.game.hero;

public enum HeroName {
	BRAKKAR, // la bestia
	MALAKOR, // il demone
	AETHELGARD, // la divinità
	LYRA, // l'umana
	NONE; // classe generica

	public boolean isPlayable() {
		return this != NONE;
	}

	public static int getNumberOfPlayableHeroes() {
		int count = 0;
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				count++;
			}
		}
		if (count == 0) {
			throw new IllegalStateException(HeroName.class.getSimpleName() + " non ha eroi giocabili.");
		}

		return count;
	}
}
