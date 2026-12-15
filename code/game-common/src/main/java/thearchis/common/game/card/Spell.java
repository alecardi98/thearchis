package thearchis.common.game.card;

import thearchis.common.game.hero.HeroName;

public class Spell extends Card {

	private static final long serialVersionUID = 1L;

	public Spell(int id, String name, int manaCost, CardRarity rarity, HeroName hero, CardSet set, String description,
			Boolean constrained) {
		super(id, name, manaCost, CardType.SPELL, rarity, hero, set, description, constrained);
	}

}
