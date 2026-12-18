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
}
