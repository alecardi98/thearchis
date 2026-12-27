package thearchis.common.game.card;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import thearchis.common.game.hero.HeroName;

class MasterSetTest {

	private static MasterSet masterSet;

	@BeforeAll
	static void setUp() {
		masterSet = MasterSet.getInstance();
		masterSet.loadAllSetsFromJson();
	}

	@Test
	@DisplayName("Tutti i file JSON dei CardSet devono esistere nel classpath")
	void testAllCardSetFilesExist() {
		for (CardSet set : CardSet.values()) {
			String filePath = "/cards/" + set.name() + ".json";
			assertNotNull(MasterSet.class.getResourceAsStream(filePath),
					"Il file JSON per il set " + set + " (" + filePath + ") deve esistere nel classpath");
		}
	}

	@Test
	@DisplayName("Il MasterSet deve caricare correttamente il catalogo da tutti i CardSet")
	void testMasterSetLoading() {
		assertNotNull(masterSet, "L'istanza del MasterSet non deve essere null");
		Map<Integer, Card> cards = masterSet.getAllCards();
		assertFalse(cards.isEmpty(), "La mappa delle carte non deve essere vuota");
		assertThrows(UnsupportedOperationException.class, () -> cards.put(999999, null),
				"La mappa restituita da getAllCards() deve essere non modificabile");
	}

	@Test
	@DisplayName("loadAllSetsFromJson: seconda chiamata non ricarica le carte")
	void testLoadAllSetsFromJsonIsIdempotent() {
		Map<Integer, Card> firstLoadCards = masterSet.getAllCards();
		Card sampleCardBefore = masterSet.getCardById(2);

		masterSet.loadAllSetsFromJson();

		Map<Integer, Card> secondLoadCards = masterSet.getAllCards();
		assertEquals(firstLoadCards.size(), secondLoadCards.size());
		assertSame(sampleCardBefore, masterSet.getCardById(2));
	}

	@Test
	@DisplayName("getCardsBySet: restituisce carte valide per ogni CardSet e lista vuota per null")
	void testGetCardsBySet() {
		int totalFromSets = 0;

		for (CardSet set : CardSet.values()) {
			List<Card> setCards = masterSet.getCardsBySet(set);
			assertNotNull(setCards, "La lista per il set " + set + " non deve essere null");
			assertFalse(setCards.isEmpty(), "La lista per il set " + set + " non deve essere vuota");
			assertThrows(UnsupportedOperationException.class, () -> setCards.remove(0),
					"La lista restituita per " + set + " deve essere non modificabile");
			totalFromSets += setCards.size();
		}

		assertEquals(masterSet.getAllCards().size(), totalFromSets,
				"La somma delle carte nei singoli set deve coincidere con il totale in getAllCards()");
		assertTrue(masterSet.getCardsBySet(null).isEmpty(),
				"Passare null a getCardsBySet deve restituire una lista vuota");
	}

	@Test
	@DisplayName("Recupero carta esistente tramite ID")
	void testGetCardByIdSuccess() {
		Card card = masterSet.getCardById(2);
		assertNotNull(card, "La carta con ID 2 deve esistere nei set caricati");
		assertEquals(2, card.getId());
	}

	@Test
	@DisplayName("Recupero carta inesistente restituisce null")
	void testGetCardByIdNotFound() {
		assertNull(masterSet.getCardById(999999), "Una carta non presente nel catalogo deve restituire null");
	}

	@Test
	@DisplayName("Tutte le carte caricate nel MasterSet devono essere istanze valide di Creature o Spell")
	void testAllLoadedCardsAreValid() {
		Map<Integer, Card> cards = masterSet.getAllCards();
		for (Map.Entry<Integer, Card> entry : cards.entrySet()) {
			Card card = entry.getValue();
			assertNotNull(card);
			assertEquals(entry.getKey(), card.getId());
			assertTrue(card.getId() > 0);
			assertTrue(card instanceof Creature || card instanceof Spell);
		}
	}

	@Test
	@DisplayName("getInstance: restituisce lo stesso singleton")
	void testGetInstance() {
		assertSame(masterSet, MasterSet.getInstance());
	}

	@Test
	@DisplayName("getCardsByHero: restituisce solo carte con stesso HeroName, tutte, e lista vuota per null")
	void testGetCardsByHero() {
		assertTrue(masterSet.getCardsByHero(null).isEmpty());

		HeroName heroToSearch = HeroName.NONE;
		List<Card> cards = masterSet.getCardsByHero(heroToSearch);

		for (Card card : cards) {
			assertEquals(heroToSearch, card.getHero());
		}

		Map<Integer, Card> masterSetCards = masterSet.getAllCards();
		for (Card card : masterSetCards.values()) {
			if (card.getHero() == heroToSearch) {
				assertTrue(cards.contains(card));
			}
		}
	}

}