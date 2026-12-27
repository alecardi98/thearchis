package thearchis.common.game.hero;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

class HeroNameTest {

	@Test
	@DisplayName("isPlayable: ritorna false se HeroName non è giocabile e true negli altri casi")
	void testIsPlayable() {
		assertTrue(HeroName.AETHELGARD.isPlayable());
		assertTrue(HeroName.BRAKKAR.isPlayable());
		assertTrue(HeroName.LYRA.isPlayable());
		assertTrue(HeroName.MALAKOR.isPlayable());
		assertFalse(HeroName.NONE.isPlayable());
	}

	@Test
	@DisplayName("getNumberOfPlayableHeroes: restituisce il numero esatto di eroi giocabili")
	void testGetPlayableHeroesNumber() {
		assertEquals(4, HeroName.getNumberOfPlayableHeroes());
	}

}