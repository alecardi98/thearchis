package thearchis.common.game.shop;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import thearchis.common.game.card.CardSet;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class ShopCatalogTest {

	private static ShopCatalog shopCatalog;

	@BeforeAll
	static void setUp() {
		shopCatalog = ShopCatalog.getInstance();
	}

	@Test
	@DisplayName("Il file JSON dei pacchetti deve esistere nel classpath")
	void testPacksFileExists() {
		String filePath = "/packs/PACKS.json";
		assertNotNull(ShopCatalog.class.getResourceAsStream(filePath),
				"Il file JSON dello shop (" + filePath + ") deve esistere nel classpath");
	}

	@Test
	@DisplayName("Lo ShopCatalog deve caricare correttamente tutti i pacchetti disponibili")
	void testShopCatalogLoading() {
		assertNotNull(shopCatalog, "L'istanza dello ShopCatalog non deve essere null");
		List<Pack> packs = shopCatalog.getAvailablePacks();
		assertFalse(packs.isEmpty(), "La lista dei pacchetti disponibili non deve essere vuota");
		assertEquals(CardSet.values().length - 1, packs.size(),
				"Deve esserci un pacchetto per ogni CardSet acquistabile (escluso BASE_SET)");
		assertThrows(UnsupportedOperationException.class, () -> packs.remove(0),
				"La lista restituita da getAvailablePacks() deve essere non modificabile");
	}

	@Test
	@DisplayName("Recupero pacchetto esistente tramite CardSet")
	void testGetPackBySetSuccess() {
		for (CardSet set : CardSet.values()) {
			if (set != CardSet.BASE_SET) {
				Pack pack = shopCatalog.getPackBySet(set);
				assertNotNull(pack, "Il pacchetto per il set " + set + " deve esistere nel catalogo");
				assertEquals(set, pack.getSet());
				assertTrue(pack.getCost() > 0);
				assertNotNull(pack.getName());
				assertFalse(pack.getName().isBlank(), "Il nome del pacchetto non deve essere vuoto o solo spazi");
				assertFalse(pack.getDescription().isBlank(), "La descrizione del pacchetto non deve essere vuota o solo spazi");
				assertNotNull(pack.getDescription());
			}
		}
	}

	@Test
	@DisplayName("Recupero pacchetto per BASE_SET o null restituisce null")
	void testGetPackBySetNotFound() {
		assertNull(shopCatalog.getPackBySet(CardSet.BASE_SET),
				"BASE_SET non deve avere un pacchetto acquistabile nello shop");
		assertNull(shopCatalog.getPackBySet(null), "Passare null a getPackBySet deve restituire null");
	}

	@Test
	@DisplayName("Tutti i pacchetti caricati nello ShopCatalog devono essere validi")
	void testAllLoadedPacksAreValid() {
		List<Pack> packs = shopCatalog.getAvailablePacks();
		for (Pack pack : packs) {
			assertNotNull(pack);
			assertNotNull(pack.getSet());
			assertNotEquals(CardSet.BASE_SET, pack.getSet());
			assertNotNull(pack.getDescription());
			assertTrue(pack.getCost() > 0);
		}
	}

	@Test
	@DisplayName("getInstance: restituisce lo stesso singleton")
	void testGetInstance() {
		assertSame(shopCatalog, ShopCatalog.getInstance());
	}

}