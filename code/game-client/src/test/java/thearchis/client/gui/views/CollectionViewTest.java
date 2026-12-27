package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.hero.HeroName;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;

@ExtendWith(MockitoExtension.class)
class CollectionViewTest {

	@Mock
	private Client client;

	@Mock
	private GameState gameState;

	@Mock
	private User user;

	@Mock
	private Collection collection;

	private Stage stage;
	private CollectionView collectionView;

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
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);
		when(user.getCollection()).thenReturn(collection);
		when(collection.getDust()).thenReturn(200);
		when(collection.getCardQuantity(anyInt())).thenReturn(0);

		AtomicReference<Stage> stageRef = new AtomicReference<>();
		AtomicReference<CollectionView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage createdStage = new Stage();
			ViewStageHelper createdStageHelper = new ViewStageHelper(createdStage);
			CardViewHelper createdCardViewHelper = new CardViewHelper();
			CollectionView createdView = new CollectionView(client, createdStageHelper, createdCardViewHelper);
			createdView.start();
			stageRef.set(createdStage);
			viewRef.set(createdView);
		});

		stage = stageRef.get();
		collectionView = viewRef.get();
		assertNotNull(stage);
		assertNotNull(collectionView);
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
	@DisplayName("start: inizializza scena e componenti della collezione")
	void testStartInitializesCollectionSceneAndComponents() throws Exception {
		AtomicReference<Integer> packCardsCountRef = new AtomicReference<>(0);
		AtomicReference<Boolean> hasDustLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasPageLabelRef = new AtomicReference<>(false);
		AtomicReference<Integer> selectedHeroCountRef = new AtomicReference<>(0);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			packCardsCountRef.set(root.lookupAll(".pack-card").size());
			selectedHeroCountRef.set(root.lookupAll(".hero-btn-selected").size());
			for (Node node : root.lookupAll(".balance-label")) {
				if (node instanceof Label label && "200".equals(label.getText())) {
					hasDustLabelRef.set(true);
				}
			}
			for (Node node : root.lookupAll(".page-label")) {
				if (node instanceof Label label && label.getText() != null && label.getText().contains("/")) {
					hasPageLabelRef.set(true);
				}
			}
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Indietro".equals(button.getText())) {
					hasBackButtonRef.set(true);
				}
			}
		});

		assertEquals(1, packCardsCountRef.get());
		assertEquals(1, selectedHeroCountRef.get());
		assertTrue(hasDustLabelRef.get());
		assertTrue(hasPageLabelRef.get());
		assertTrue(hasBackButtonRef.get());
	}

	@Test
	@DisplayName("updateDustBalance: aggiorna l'etichetta della polvere")
	void testUpdateDustBalanceUpdatesLabelText() throws Exception {
		runOnFxThread(() -> collectionView.updateDustBalance(950));
		flushFxThread();

		AtomicReference<String> dustTextRef = new AtomicReference<>();
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".balance-label")) {
				if (node instanceof Label label) {
					dustTextRef.set(label.getText());
					break;
				}
			}
		});

		assertEquals("950", dustTextRef.get());
	}

	@Test
	@DisplayName("Indietro: invia richiesta di navigazione indietro al client")
	void testBackButtonSendsBackNavigationRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button button && "Indietro".equals(button.getText())) {
					button.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendBackNavigationRequest();
	}

	@Test
	@DisplayName("Selezione eroe: aggiorna stile selezionato e azzera la pagina")
	void testHeroSelectionUpdatesSelectedStyleClassAndResetsPage() throws Exception {
		HeroName[] heroes = HeroName.values();
		if (heroes.length < 2) {
			return;
		}
		HeroName secondHero = heroes[1];

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && secondHero.equals(btn.getUserData())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		AtomicReference<Boolean> secondHeroSelectedRef = new AtomicReference<>(false);
		AtomicReference<Integer> selectedCountRef = new AtomicReference<>(0);
		AtomicReference<String> pageTextRef = new AtomicReference<>();

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			selectedCountRef.set(root.lookupAll(".hero-btn-selected").size());
			for (Node node : root.lookupAll(".button")) {
				if (node instanceof Button btn && secondHero.equals(btn.getUserData())) {
					secondHeroSelectedRef.set(btn.getStyleClass().contains("hero-btn-selected"));
				}
			}
			for (Node node : root.lookupAll(".page-label")) {
				if (node instanceof Label label) {
					pageTextRef.set(label.getText());
				}
			}
		});

		assertEquals(1, selectedCountRef.get());
		assertTrue(secondHeroSelectedRef.get());
		assertNotNull(pageTextRef.get());
		assertTrue(pageTextRef.get().startsWith("1 / "));
	}

	@Test
	@DisplayName("Paginazione: naviga tra le pagine tramite pulsanti avanti e indietro")
	void testPaginationNextAndPrevButtonsNavigatePagesWhenAvailable() throws Exception {
		HeroName targetHero = null;
		for (HeroName h : HeroName.values()) {
			if (MasterSet.getInstance().getCardsByHero(h).size() > 10) {
				targetHero = h;
				break;
			}
		}
		if (targetHero == null) {
			return;
		}

		HeroName heroToSelect = targetHero;
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && heroToSelect.equals(btn.getUserData())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		AtomicReference<String> pageBeforeRef = new AtomicReference<>();
		AtomicReference<String> pageAfterNextRef = new AtomicReference<>();
		AtomicReference<String> pageAfterPrevRef = new AtomicReference<>();

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".page-label")) {
				if (node instanceof Label label) {
					pageBeforeRef.set(label.getText());
				}
			}
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && ">".equals(btn.getText()) && !btn.isDisabled()) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".page-label")) {
				if (node instanceof Label label) {
					pageAfterNextRef.set(label.getText());
				}
			}
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "<".equals(btn.getText()) && !btn.isDisabled()) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".page-label")) {
				if (node instanceof Label label) {
					pageAfterPrevRef.set(label.getText());
				}
			}
		});

		assertNotNull(pageBeforeRef.get());
		assertTrue(pageBeforeRef.get().startsWith("1 / "));
		assertNotNull(pageAfterNextRef.get());
		assertTrue(pageAfterNextRef.get().startsWith("2 / "));
		assertEquals(pageBeforeRef.get(), pageAfterPrevRef.get());
	}

	@Test
	@DisplayName("Griglia carte: renderizza griglia ed etichette copie")
	void testCopiesLabelsAndGridRendered() throws Exception {
		AtomicReference<Integer> copiesCountRef = new AtomicReference<>(0);
		AtomicReference<Boolean> hasGridPaneRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			copiesCountRef.set(root.lookupAll(".copies-label").size());
			for (Node node : root.lookupAll("*")) {
				if (node instanceof GridPane grid) {
					hasGridPaneRef.set(!grid.getChildren().isEmpty());
					break;
				}
			}
		});

		assertTrue(hasGridPaneRef.get());
		assertTrue(copiesCountRef.get() > 0);
	}

	@Test
	@DisplayName("Craft: invia richiesta di creazione se confermato nel dialogo")
	void testCraftConfirmDialogSendsCraftRequestWhenConfirmed() throws Exception {
		AtomicReference<Card> targetCardRef = new AtomicReference<>();
		AtomicReference<Integer> targetPageRef = new AtomicReference<>(0);

		runOnFxThread(() -> {
			HeroName initialHero = HeroName.values()[0];
			List<Card> cards = new ArrayList<>(MasterSet.getInstance().getCardsByHero(initialHero));
			cards.sort(Comparator.comparingInt(Card::getId));
			for (int i = 0; i < cards.size(); i++) {
				if (!cards.get(i).isConstrained()) {
					targetCardRef.set(cards.get(i));
					targetPageRef.set(i / 10);
					break;
				}
			}
		});

		Card targetCard = targetCardRef.get();
		if (targetCard == null) {
			return;
		}

		when(collection.getDust()).thenReturn(targetCard.getCraftCost() + 50);
		when(collection.getCardQuantity(anyInt())).thenReturn(0);

		int targetPage = targetPageRef.get();
		for (int p = 0; p < targetPage; p++) {
			runOnFxThread(() -> {
				for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
					if (node instanceof Button btn && ">".equals(btn.getText()) && !btn.isDisabled()) {
						btn.fire();
						break;
					}
				}
			});
			flushFxThread();
		}

		runOnFxThread(() -> collectionView.refreshCollectionView());
		flushFxThread();

		AtomicReference<Button> clickedBtnRef = new AtomicReference<>();
		Platform.runLater(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".btn-primary")) {
				if (node instanceof Button btn && !btn.isDisabled()) {
					clickedBtnRef.set(btn);
					btn.fire();
					break;
				}
			}
		});

		clickDialogButtonWithRetry("Conferma");
		flushFxThread();

		assertNotNull(clickedBtnRef.get());
		verify(client, times(1)).sendCraftRequest(anyInt());
	}

	@Test
	@DisplayName("Craft: non invia richiesta se annullato nel dialogo")
	void testCraftConfirmDialogDoesNotSendRequestWhenCancelled() throws Exception {
		HeroName initialHero = HeroName.values()[0];
		List<Card> cards = new ArrayList<>(MasterSet.getInstance().getCardsByHero(initialHero));
		boolean hasCraftable = cards.stream().anyMatch(c -> !c.isConstrained());
		if (!hasCraftable) {
			return;
		}

		when(collection.getDust()).thenReturn(9999);
		runOnFxThread(() -> collectionView.refreshCollectionView());
		flushFxThread();

		runOnFxThread(() -> {
			Platform.runLater(() -> closeConfirmOrCancel("Annulla"));
			for (Node node : stage.getScene().getRoot().lookupAll(".btn-primary")) {
				if (node instanceof Button btn && !btn.isDisabled()) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, never()).sendCraftRequest(anyInt());
	}

	@Test
	@DisplayName("Disincanto: invia richiesta di disincanto se confermato nel dialogo")
	void testDisenchantConfirmDialogSendsDisenchantRequestWhenConfirmed() throws Exception {
		AtomicReference<Card> targetCardRef = new AtomicReference<>();
		AtomicReference<Integer> targetPageRef = new AtomicReference<>(0);

		runOnFxThread(() -> {
			HeroName initialHero = HeroName.values()[0];
			List<Card> cards = new ArrayList<>(MasterSet.getInstance().getCardsByHero(initialHero));
			cards.sort(Comparator.comparingInt(Card::getId));
			for (int i = 0; i < cards.size(); i++) {
				if (!cards.get(i).isConstrained()) {
					targetCardRef.set(cards.get(i));
					targetPageRef.set(i / 10);
					break;
				}
			}
		});

		Card targetCard = targetCardRef.get();
		if (targetCard == null) {
			return;
		}

		when(collection.getCardQuantity(anyInt()))
				.thenAnswer(inv -> ((int) inv.getArgument(0)) == targetCard.getId() ? 2 : 0);

		int targetPage = targetPageRef.get();
		for (int p = 0; p < targetPage; p++) {
			runOnFxThread(() -> {
				for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
					if (node instanceof Button btn && ">".equals(btn.getText()) && !btn.isDisabled()) {
						btn.fire();
						break;
					}
				}
			});
			flushFxThread();
		}

		runOnFxThread(() -> collectionView.refreshCollectionView());
		flushFxThread();

		AtomicReference<Button> clickedBtnRef = new AtomicReference<>();
		Platform.runLater(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".btn-secondary")) {
				if (node instanceof Button btn && !btn.isDisabled() && !"<".equals(btn.getText())
						&& !">".equals(btn.getText()) && !"Indietro".equals(btn.getText())
						&& btn.getUserData() == null) {
					clickedBtnRef.set(btn);
					btn.fire();
					break;
				}
			}
		});

		clickDialogButtonWithRetry("Conferma");
		flushFxThread();

		assertNotNull(clickedBtnRef.get());
		verify(client, times(1)).sendDisenchantRequest(targetCard.getId());
	}

	private void clickDialogButtonWithRetry(String buttonText) throws Exception {
		long deadline = System.currentTimeMillis() + 3000;
		while (System.currentTimeMillis() < deadline) {
			AtomicReference<Boolean> clickedRef = new AtomicReference<>(false);
			runOnFxThread(() -> {
				List<Window> openWindows = new ArrayList<>(Window.getWindows());
				for (int i = openWindows.size() - 1; i >= 0; i--) {
					Window window = openWindows.get(i);
					if (window != null && window != stage && window.isShowing() && window.getScene() != null
							&& window.getScene().getRoot() instanceof DialogPane pane) {
						for (ButtonType bt : pane.getButtonTypes()) {
							if (buttonText.equals(bt.getText())) {
								var btnNode = pane.lookupButton(bt);
								if (btnNode instanceof Button btn) {
									btn.fire();
									clickedRef.set(true);
									break;
								}
							}
						}
						if (clickedRef.get()) {
							break;
						}
					}
				}
			});
			if (clickedRef.get()) {
				return;
			}
			Thread.sleep(25);
		}
	}

	private void closeConfirmOrCancel(String buttonText) {
		List<Window> openWindows = new ArrayList<>(Window.getWindows());
		for (int i = openWindows.size() - 1; i >= 0; i--) {
			Window window = openWindows.get(i);
			if (window != null && window != stage && window.isShowing() && window.getScene() != null
					&& window.getScene().getRoot() instanceof DialogPane pane) {
				for (ButtonType bt : pane.getButtonTypes()) {
					if (buttonText.equals(bt.getText())) {
						var btnNode = pane.lookupButton(bt);
						if (btnNode instanceof Button btn) {
							btn.fire();
							break;
						}
					}
				}
			}
		}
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