package thearchis.common.message.request.deckbuilder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.hero.HeroName;

class BattleDeckRequestTest {

	@Test
	@DisplayName("Costruttore: istanzia BattleDeckRequest se l'eroe è giocabile")
	void testConstructorPlayableHero() {
		HeroName playableHero = findFirstPlayableHero();
		BattleDeckRequest request = new BattleDeckRequest(playableHero);

		assertEquals(playableHero, request.getHero());
	}

	@Test
	@DisplayName("Costruttore: lancia IllegalArgumentException se l'eroe è null o non giocabile")
	void testConstructorInvalidHero() {
		assertThrows(IllegalArgumentException.class, () -> new BattleDeckRequest(null));
		assertThrows(IllegalArgumentException.class, () -> new BattleDeckRequest(HeroName.NONE));
	}

	private HeroName findFirstPlayableHero() {
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				return hero;
			}
		}
		assertTrue(false, "Nessun HeroName giocabile trovato");
		return null;
	}
}