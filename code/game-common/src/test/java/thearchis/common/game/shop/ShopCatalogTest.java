package thearchis.common.game.shop;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;

import thearchis.common.game.card.CardSet;

class ShopCatalogTest {

	private static ShopCatalog shopCatalog;

	private CardSet getFirstBuyableSet() {
		return Arrays.stream(CardSet.values()).filter(CardSet::isSetBuyable).findFirst()
				.orElseThrow(() -> new IllegalStateException("Nessun CardSet acquistabile trovato"));
	}

	private long countBuyableSets() {
		return Arrays.stream(CardSet.values()).filter(CardSet::isSetBuyable).count();
	}

	private void assertSamePackValues(Pack expected, Pack actual) {
		assertNotNull(expected);
		assertNotNull(actual);
		assertEquals(expected.getSet(), actual.getSet());
		assertEquals(expected.getName(), actual.getName());
		assertEquals(expected.getDescription(), actual.getDescription());
		assertEquals(expected.getCost(), actual.getCost());
	}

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
		assertEquals(countBuyableSets(), packs.size(), "Deve esserci un pacchetto per ogni CardSet acquistabile");
		assertEquals(packs.size(), shopCatalog.getNumberOfBuyablePacks(),
				"getNumberOfBuyablePacks() deve corrispondere al numero di pacchetti disponibili");

		Pack dummy = new Pack(getFirstBuyableSet(), "Test", "Desc", 10);
		assertThrows(UnsupportedOperationException.class, () -> packs.add(dummy));
		assertThrows(UnsupportedOperationException.class, () -> packs.remove(0),
				"La lista restituita da getAvailablePacks() deve essere non modificabile");
		assertThrows(UnsupportedOperationException.class, packs::clear);
	}

	@Test
	@DisplayName("loadPacksFromJson: seconda chiamata non ricarica i pacchetti")
	void testLoadPacksFromJsonIsIdempotent() {
		List<Pack> firstLoadPacks = shopCatalog.getAvailablePacks();
		CardSet firstSet = getFirstBuyableSet();
		Pack samplePackBefore = shopCatalog.getPackBySet(firstSet);

		shopCatalog.loadPacksFromJson();

		List<Pack> secondLoadPacks = shopCatalog.getAvailablePacks();
		assertEquals(firstLoadPacks.size(), secondLoadPacks.size());
		assertSamePackValues(samplePackBefore, shopCatalog.getPackBySet(firstSet));
	}

	@Test
	@DisplayName("getPackBySet: restituisce una copia difensiva con gli stessi dati")
	void testGetPackBySetReturnsDefensiveCopy() {
		CardSet firstSet = getFirstBuyableSet();
		Pack firstCopy = shopCatalog.getPackBySet(firstSet);
		Pack secondCopy = shopCatalog.getPackBySet(firstSet);

		assertNotSame(firstCopy, secondCopy);
		assertSamePackValues(firstCopy, secondCopy);
	}

	@Test
	@DisplayName("Recupero pacchetto esistente tramite CardSet")
	void testGetPackBySetSuccess() {
		for (CardSet set : CardSet.values()) {
			if (set.isSetBuyable()) {
				Pack pack = shopCatalog.getPackBySet(set);
				assertNotNull(pack, "Il pacchetto per il set " + set + " deve esistere nel catalogo");
				assertEquals(set, pack.getSet());
				assertTrue(pack.getCost() > 0);
				assertNotNull(pack.getName());
				assertFalse(pack.getName().isBlank(), "Il nome del pacchetto non deve essere vuoto o solo spazi");
				assertNotNull(pack.getDescription());
				assertFalse(pack.getDescription().isBlank(),
						"La descrizione del pacchetto non deve essere vuota o solo spazi");
			}
		}
	}

	@Test
	@DisplayName("Recupero pacchetto per set non acquistabile o null restituisce null")
	void testGetPackBySetNotFound() {
		Arrays.stream(CardSet.values()).filter(set -> !set.isSetBuyable()).findFirst()
				.ifPresent(nonBuyableSet -> assertNull(shopCatalog.getPackBySet(nonBuyableSet),
						nonBuyableSet + " non deve avere un pacchetto acquistabile nello shop"));

		assertNull(shopCatalog.getPackBySet(null), "Passare null a getPackBySet deve restituire null");
	}

	@Test
	@DisplayName("getNumberOfBuyablePacks: ignora eventuali voci non acquistabili o null nella mappa")
	@SuppressWarnings("unchecked")
	void testGetNumberOfBuyablePacksFiltersNonBuyableEntries() throws Exception {
		Field packsMapField = ShopCatalog.class.getDeclaredField("packsMap");
		packsMapField.setAccessible(true);
		Map<CardSet, Pack> originalMap = (Map<CardSet, Pack>) packsMapField.get(shopCatalog);

		Map<CardSet, Pack> snapshot = new EnumMap<>(CardSet.class);
		snapshot.putAll(originalMap);

		try {
			Arrays.stream(CardSet.values()).filter(set -> !set.isSetBuyable()).findFirst().ifPresent(nonBuyable -> {
				Pack fakeNonBuyablePack = Mockito.mock(Pack.class);
				Mockito.when(fakeNonBuyablePack.getSet()).thenReturn(nonBuyable);
				originalMap.put(nonBuyable, fakeNonBuyablePack);
			});

			assertEquals(countBuyableSets(), shopCatalog.getNumberOfBuyablePacks());
		} finally {
			originalMap.clear();
			originalMap.putAll(snapshot);
		}
	}

	@Test
	@DisplayName("Tutti i pacchetti caricati nello ShopCatalog devono essere validi")
	void testAllLoadedPacksAreValid() {
		List<Pack> packs = shopCatalog.getAvailablePacks();
		for (Pack pack : packs) {
			assertNotNull(pack);
			assertNotNull(pack.getSet());
			assertTrue(pack.getSet().isSetBuyable());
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