package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;

@ExtendWith(MockitoExtension.class)
class DeckBuilderViewTest {

	@Mock
	private Client client;

	@Mock
	private GameState gameState;

	@Mock
	private User user;

	@Mock
	private Collection collection;

	@Mock
	private DeckList deckList;

	private Stage stage;
	private DeckBuilderView deckBuilderView;
	private Map<Integer, Integer> ownedCardsMap;
	private Deck savedHeroDeck;
	private HeroName playableHero;

	@BeforeAll
	static void initJavaFx() throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		try {
			Platform.startup(() -> {
				Platform.setImplicitExit(false);
				latch.countDown();
			});
		} catch (IllegalStateException e) {
			Platform.setImplicitExit(false);
			latch.countDown();
		}
		assertTrue(latch.await(5, TimeUnit.SECONDS), "JavaFX toolkit did not start in time");
	}

	@BeforeEach
	void setUp() throws Exception {
		playableHero = findFirstPlayableHero();
		ownedCardsMap = new HashMap<>();
		savedHeroDeck = new Deck(playableHero);
		savedHeroDeck.setBattleDeck(true);

		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);
		when(user.getDeckList()).thenReturn(deckList);
		lenient().when(user.getCollection()).thenReturn(collection);
		lenient().when(deckList.getDeckByHero(any(HeroName.class))).thenAnswer(inv -> {
			HeroName h = inv.getArgument(0);
			return h == playableHero ? savedHeroDeck : null;
		});
		lenient().when(collection.getCards()).thenReturn(ownedCardsMap);

		AtomicReference<Stage> stageRef = new AtomicReference<>();
		AtomicReference<DeckBuilderView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage createdStage = new Stage();
			ViewStageHelper createdStageHelper = new ViewStageHelper(createdStage);
			CardViewHelper createdCardViewHelper = new CardViewHelper();
			DeckBuilderView createdView = new DeckBuilderView(client, createdStageHelper, createdCardViewHelper);
			createdView.start();
			stageRef.set(createdStage);
			viewRef.set(createdView);
		});

		stage = stageRef.get();
		deckBuilderView = viewRef.get();
		assertNotNull(stage);
		assertNotNull(deckBuilderView);
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				try {
					if (window != null && window.isShowing()) {
						window.hide();
					}
				} catch (RuntimeException ignored) {
				}
			}
		});
	}

	@Test
	@DisplayName("start: mostra la schermata di selezione eroe con sottotitolo e pulsante Indietro")
	void testStartShowsHeroSelectionScreen() throws Exception {
		AtomicReference<Boolean> hasSubtitleRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		AtomicReference<Integer> heroButtonsCountRef = new AtomicReference<>(0);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (Node node : root.lookupAll(".label")) {
				if (node instanceof Label label && "Seleziona un eroe per comporre un mazzo".equals(label.getText())) {
					hasSubtitleRef.set(true);
				}
			}
			int heroBtns = 0;
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button btn) {
					if ("Indietro".equals(btn.getText())) {
						hasBackButtonRef.set(true);
					} else if (btn.getGraphic() != null || btn.getText() != null && !btn.getText().isBlank()) {
						heroBtns++;
					}
				}
			}
			heroButtonsCountRef.set(heroBtns);
		});

		assertTrue(hasSubtitleRef.get());
		assertTrue(hasBackButtonRef.get());
		assertTrue(heroButtonsCountRef.get() > 0);
	}

	@Test
	@DisplayName("Selezione eroe: apre l'editor del mazzo con conteggio iniziale e pulsanti azione")
	void testOpenDeckEditorInitializesControls() throws Exception {
		List<Card> heroCards = findCardsForHero(playableHero);
		if (!heroCards.isEmpty()) {
			ownedCardsMap.put(heroCards.get(0).getId(), 2);
			savedHeroDeck.addCard(heroCards.get(0).getId());
		}

		openPlayableHeroEditor();

		AtomicReference<String> deckCountTextRef = new AtomicReference<>();
		AtomicReference<Boolean> hasSaveBtnRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBattleBtnRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasDeleteBtnRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (Node node : root.lookupAll(".page-label")) {
				if (node instanceof Label label && label.getText() != null && label.getText().startsWith("Carte:")) {
					deckCountTextRef.set(label.getText());
				}
			}
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button btn) {
					switch (btn.getText()) {
					case "Salva mazzo" -> hasSaveBtnRef.set(true);
					case "Mazzo da battaglia" -> hasBattleBtnRef.set(true);
					case "Elimina mazzo" -> hasDeleteBtnRef.set(true);
					default -> {
					}
					}
				}
			}
		});

		int expectedQty = heroCards.isEmpty() ? 0 : 1;
		assertEquals("Carte: " + expectedQty, deckCountTextRef.get());
		assertTrue(hasSaveBtnRef.get());
		assertTrue(hasBattleBtnRef.get());
		assertTrue(hasDeleteBtnRef.get());
	}

	@Test
	@DisplayName("Aggiunta carta: aggiorna il mazzo, disabilita il pulsante battaglia per modifiche non salvate e salva")
	void testAddCardDisablesBattleDeckAndSaveSendsModifyDeckRequest() throws Exception {
		List<Card> heroCards = findCardsForHero(playableHero);
		if (heroCards.isEmpty()) {
			return;
		}
		int cardId = heroCards.get(0).getId();
		ownedCardsMap.put(cardId, 2);

		openPlayableHeroEditor();

		runOnFxThread(() -> {
			GridPane grid = findCardsGrid();
			assertNotNull(grid);
			for (Node child : grid.getChildren()) {
				if (child instanceof VBox entry && entry.getChildren().size() > 0) {
					Node cardVisual = entry.getChildren().get(0);
					if (cardVisual.getOnMouseClicked() != null) {
						cardVisual.getOnMouseClicked().handle(null);
						break;
					}
				}
			}
		});
		flushFxThread();

		AtomicReference<Boolean> battleDisabledRef = new AtomicReference<>(false);
		AtomicReference<String> countAfterAddRef = new AtomicReference<>();

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (Node node : root.lookupAll(".page-label")) {
				if (node instanceof Label label && label.getText() != null && label.getText().startsWith("Carte:")) {
					countAfterAddRef.set(label.getText());
				}
			}
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button btn && "Mazzo da battaglia".equals(btn.getText())) {
					battleDisabledRef.set(btn.isDisabled());
				}
				if (node instanceof Button btn && "Salva mazzo".equals(btn.getText())) {
					btn.fire();
				}
			}
		});
		flushFxThread();

		assertEquals("Carte: 1", countAfterAddRef.get());
		assertTrue(battleDisabledRef.get());

		ArgumentCaptor<Deck> deckCaptor = ArgumentCaptor.forClass(Deck.class);
		verify(client, times(1)).sendModifyDeckRequest(deckCaptor.capture());
		assertEquals(playableHero, deckCaptor.getValue().getHero());
		assertEquals(1, deckCaptor.getValue().getCards().get(cardId));
	}

	@Test
	@DisplayName("Elimina mazzo: invia un mazzo vuoto per l'eroe selezionato")
	void testDeleteDeckSendsEmptyDeckRequest() throws Exception {
		openPlayableHeroEditor();

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Elimina mazzo".equals(btn.getText())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		ArgumentCaptor<Deck> deckCaptor = ArgumentCaptor.forClass(Deck.class);
		verify(client, times(1)).sendModifyDeckRequest(deckCaptor.capture());
		assertEquals(playableHero, deckCaptor.getValue().getHero());
		assertTrue(deckCaptor.getValue().getCards().isEmpty());
	}

	@Test
	@DisplayName("Mazzo da battaglia: invia richiesta quando il mazzo è valido da 30 carte e salvato")
	void testBattleDeckButtonSendsRequestWhenSaved() throws Exception {
		fillDeckToBattleReady(savedHeroDeck, playableHero);
		openPlayableHeroEditor();

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Mazzo da battaglia".equals(btn.getText())) {
					assertFalse(btn.isDisabled());
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendBattleDeckRequest(playableHero);
	}

	@Test
	@DisplayName("reloadWorkingDeck: riallinea il mazzo di lavoro al deck salvato e riabilita il pulsante battaglia")
	void testReloadWorkingDeckSyncsWithSavedDeck() throws Exception {
		fillDeckToBattleReady(savedHeroDeck, playableHero);
		List<Card> removableCards = new ArrayList<>();
		for (Map.Entry<Integer, Integer> entry : savedHeroDeck.getCards().entrySet()) {
			Card card = MasterSet.getInstance().getCardById(entry.getKey());
			if (card != null && entry.getValue() != null && entry.getValue() > 0) {
				removableCards.add(card);
			}
		}
		if (removableCards.isEmpty()) {
			return;
		}
		int removableCardId = removableCards.get(0).getId();

		openPlayableHeroEditor();

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && btn.getStyleClass().contains("deck-card-row")
						&& btn.getText().startsWith(removableCards.get(0).getName())) {
					btn.fire();
					break;
				}
			}
			deckBuilderView.reloadWorkingDeck();
		});
		flushFxThread();

		AtomicReference<Boolean> battleDisabledRef = new AtomicReference<>(true);
		AtomicReference<String> deckCountRef = new AtomicReference<>();

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button btn && "Mazzo da battaglia".equals(btn.getText())) {
					battleDisabledRef.set(btn.isDisabled());
				}
			}
			for (Node node : root.lookupAll(".page-label")) {
				if (node instanceof Label label && label.getText() != null && label.getText().startsWith("Carte:")) {
					deckCountRef.set(label.getText());
				}
			}
		});

		assertFalse(battleDisabledRef.get());
		assertEquals("Carte: " + savedHeroDeck.getSize(), deckCountRef.get());
		assertTrue(savedHeroDeck.getCards().containsKey(removableCardId));
	}

	@Test
	@DisplayName("Mazzo da battaglia: resta disabilitato se il mazzo salvato non è pronto per la battaglia")
	void testBattleDeckButtonDisabledWhenDeckNotBattleReady() throws Exception {
		openPlayableHeroEditor();

		AtomicReference<Boolean> battleDisabledRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Mazzo da battaglia".equals(btn.getText())) {
					battleDisabledRef.set(btn.isDisabled());
					break;
				}
			}
		});

		assertTrue(battleDisabledRef.get());
	}

	private void fillDeckToBattleReady(Deck targetDeck, HeroName hero) {
		List<Card> pool = new ArrayList<>();
		pool.addAll(findCardsForHero(hero));
		pool.addAll(findCardsForHero(HeroName.NONE));

		for (Card card : pool) {
			if (card == null || targetDeck.getSize() >= targetDeck.getMaxDeckSize()) {
				break;
			}
			while (targetDeck.getSize() < targetDeck.getMaxDeckSize() && targetDeck.addCard(card.getId())) {
				ownedCardsMap.merge(card.getId(), 1, Integer::sum);
			}
		}
	}

	@Test
	@DisplayName("returnToHeroSelection: ripristina la schermata di selezione eroe")
	void testReturnToHeroSelectionRestoresHeroScreen() throws Exception {
		openPlayableHeroEditor();

		runOnFxThread(() -> deckBuilderView.returnToHeroSelection());
		flushFxThread();

		AtomicReference<Boolean> hasSubtitleRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".label")) {
				if (node instanceof Label label && "Seleziona un eroe per comporre un mazzo".equals(label.getText())) {
					hasSubtitleRef.set(true);
				}
			}
		});

		assertTrue(hasSubtitleRef.get());
	}

	private void openPlayableHeroEditor() throws Exception {
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button btn && btn.getGraphic() != null && !"Indietro".equals(btn.getText())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();
	}

	private GridPane findCardsGrid() {
		for (Node node : stage.getScene().getRoot().lookupAll("*")) {
			if (node instanceof GridPane grid) {
				return grid;
			}
		}
		return null;
	}

	private HeroName findFirstPlayableHero() {
		for (HeroName hero : HeroName.values()) {
			if (hero.isPlayable()) {
				return hero;
			}
		}
		return HeroName.values()[0];
	}

	private List<Card> findCardsForHero(HeroName hero) {
		List<Card> result = new ArrayList<>();
		for (Card card : MasterSet.getInstance().getCardsByHero(hero)) {
			if (card != null) {
				result.add(card);
			}
		}
		return result;
	}

	private void runOnFxThread(FxRunnable action) throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<Throwable> errorRef = new AtomicReference<>();
		Platform.runLater(() -> {
			try {
				action.run();
			} catch (Throwable t) {
				errorRef.set(t);
			} finally {
				latch.countDown();
			}
		});
		assertTrue(latch.await(5, TimeUnit.SECONDS));
		if (errorRef.get() != null) {
			if (errorRef.get() instanceof Exception ex) {
				throw ex;
			}
			if (errorRef.get() instanceof Error err) {
				throw err;
			}
			throw new RuntimeException(errorRef.get());
		}
	}

	private void flushFxThread() throws Exception {
		runOnFxThread(() -> {
		});
	}

	@FunctionalInterface
	private interface FxRunnable {
		void run() throws Exception;
	}

}