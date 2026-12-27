package thearchis.common.message.request.deckbuilder;

import java.io.Serializable;

import thearchis.common.game.hero.HeroName;

public class BattleDeckRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private HeroName hero;

	public BattleDeckRequest(HeroName hero) {
		if (hero == null || !hero.isPlayable()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : hero non può essere null o non giocabile.");
		}
		this.hero = hero;
	}

	/*
	 * Getter & Setter
	 */
	public HeroName getHero() {
		return hero;
	}

}