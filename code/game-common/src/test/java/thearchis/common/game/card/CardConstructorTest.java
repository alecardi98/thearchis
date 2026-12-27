package thearchis.common.game.card;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.hero.HeroName;

import static org.junit.jupiter.api.Assertions.*;

class CardConstructorTest {

	@Test
	@DisplayName("Costruttore Spell: accetta dati validi")
	void testValidSpellCreation() {
		Spell spell = new Spell(1, "Fulmine", 2, CardRarity.COMMON, HeroName.NONE, CardSet.BASE_SET, "Danno", true);
		assertEquals(1, spell.getId());
		assertTrue(spell.isConstrained());
	}

	@Test
	@DisplayName("Costruttore Creature: accetta dati validi")
	void testValidCreatureCreation() {
		Creature creature = new Creature(2, "Scudiero", 0, CardRarity.COMMON, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Difensore", false, CreatureSubtype.HUMAN, 0, 1);
		assertEquals(2, creature.getId());
		assertFalse(creature.isConstrained());
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per id < 1")
	void testInvalidIdThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new Spell(0, "Palla di Fuoco", 3, CardRarity.RARE,
				HeroName.NONE, CardSet.BASE_SET, "Desc", true));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per name null o vuoto")
	void testInvalidNameThrowsException() {
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, null, 3, CardRarity.RARE, HeroName.NONE, CardSet.BASE_SET, "Desc", true));
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "   ", 3, CardRarity.RARE, HeroName.NONE, CardSet.BASE_SET, "Desc", true));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per manaCost fuori range")
	void testInvalidManaCostThrowsException() {
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "Super Spell", -1, CardRarity.EPIC, HeroName.NONE, CardSet.BASE_SET, "Desc", false));
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "Super Spell", 15, CardRarity.EPIC, HeroName.NONE, CardSet.BASE_SET, "Desc", false));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per rarity null")
	void testInvalidRarityException() {
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "Super Spell", 1, null, HeroName.NONE, CardSet.BASE_SET, "Desc", false));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per hero null")
	void testInvalidHeroException() {
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "Super Spell", 1, CardRarity.COMMON, null, CardSet.BASE_SET, "Desc", false));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per set null")
	void testInvalidSetException() {
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "Super Spell", 1, CardRarity.COMMON, HeroName.NONE, null, "Desc", false));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per description null")
	void testInvalidDescriptionException() {
		assertThrows(IllegalArgumentException.class,
				() -> new Spell(1, "Super Spell", 1, CardRarity.COMMON, HeroName.NONE, CardSet.BASE_SET, null, false));
	}

	@Test
	@DisplayName("Costruttore Card: IllegalArgumentException per constrained null")
	void testConstrainedNullThrowsException() {
		IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> new Spell(1, "Palla di Fuoco",
				3, CardRarity.RARE, HeroName.NONE, CardSet.BASE_SET, "Desc", null));

		assertTrue(ex.getMessage().contains("constrained"));
	}

	@Test
	@DisplayName("Costruttore Creature: IllegalArgumentException per subtype null")
	void testInvalidSubtypeThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new Creature(2, "Guerriero", 2, CardRarity.COMMON,
				HeroName.NONE, CardSet.BASE_SET, "Desc", true, null, 2, 2));
	}

	@Test
	@DisplayName("Costruttore Creature: IllegalArgumentException per difesa <= 0")
	void testInvalidDefenseThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new Creature(2, "Guerriero", 2, CardRarity.COMMON,
				HeroName.NONE, CardSet.BASE_SET, "Desc", true, CreatureSubtype.HUMAN, 2, 0));
	}

	@Test
	@DisplayName("Costruttore Creature: IllegalArgumentException per attacco < 0")
	void testNegativeAttackThrowsException() {
		assertThrows(IllegalArgumentException.class, () -> new Creature(3, "Bestia", 2, CardRarity.COMMON,
				HeroName.NONE, CardSet.BASE_SET, "Desc", true, CreatureSubtype.BEAST, -1, 3));
	}

	@Test
	@DisplayName("Getters: verifica che i getter ritornino i valori corretti.")
	void testGetters() {
		Creature creature = new Creature(2, "Scudiero", 0, CardRarity.COMMON, HeroName.AETHELGARD, CardSet.BASE_SET,
				"Difensore", false, CreatureSubtype.HUMAN, 0, 1);

		assertEquals(creature.getCraftCost(), creature.getRarity().getCraftCost());
		assertEquals(creature.getDisenchantValue(), creature.getRarity().getDisenchantValue());
		assertEquals(creature.getRarity(), CardRarity.COMMON);
		assertEquals(creature.getName(), "Scudiero");
		assertEquals(creature.getManaCost(), 0);
		assertEquals(creature.getType(), CardType.CREATURE);
		assertEquals(creature.getHero(), HeroName.AETHELGARD);
		assertEquals(creature.getSet(), CardSet.BASE_SET);
		assertEquals(creature.getDescription(), "Difensore");
		assertEquals(creature.getSubtype(), CreatureSubtype.HUMAN);
		assertEquals(creature.getAtk(), 0);
		assertEquals(creature.getDef(), 1);
	}

}
