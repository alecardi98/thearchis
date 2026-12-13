package thearchis.common.game.card;

import thearchis.common.game.hero.HeroName;

public class Creature extends Card {

	private static final long serialVersionUID = 1L;

	private static final int MINIMUM_ATK = 0;
	private static final int MINIMUM_DEF = 1;

	private final CreatureSubtype subtype;
	private boolean summoningSickness;
	private int atk;
	private int def;

	public Creature(int id, String name, int manaCost, CardRarity rarity, HeroName hero, CardSet set,
			String description, boolean constrained, CreatureSubtype subtype, int atk, int def) {
		super(id, name, manaCost, CardType.CREATURE, rarity, hero, set, description, constrained);

		if (subtype == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : subtype non può essere null.");
		}
		this.subtype = subtype;

		summoningSickness = true;

		if (atk < MINIMUM_ATK) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : atk non può essere < " + MINIMUM_ATK + ".");
		}
		this.atk = atk;

		if (def < MINIMUM_DEF) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : def non può essere < " + MINIMUM_DEF + ".");
		}
		this.def = def;
	}

	/*
	 * Getter & Setter
	 */
	public CreatureSubtype getSubtype() {
		return subtype;
	}

	public int getAtk() {
		return atk;
	}

	public int getDef() {
		return def;
	}

}
