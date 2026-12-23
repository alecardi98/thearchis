package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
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
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.shop.Pack;
import thearchis.common.game.shop.ShopCatalog;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.User;

@ExtendWith(MockitoExtension.class)
class ShopViewTest {

	@Mock
	private Client client;

	@Mock
	private GameState gameState;

	@Mock
	private User user;

	private Stage stage;
	private ShopView shopView;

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
		when(user.getCoins()).thenReturn(500);

		AtomicReference<Stage> stageRef = new AtomicReference<>();
		AtomicReference<ShopView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage createdStage = new Stage();
			ViewStageHelper createdStageHelper = new ViewStageHelper(createdStage);
			CardViewHelper createdCardViewHelper = new CardViewHelper();
			ShopView createdView = new ShopView(client, createdStageHelper, createdCardViewHelper);
			createdView.start();
			stageRef.set(createdStage);
			viewRef.set(createdView);
		});

		stage = stageRef.get();
		shopView = viewRef.get();
		assertNotNull(stage);
		assertNotNull(shopView);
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
	@DisplayName("start: inizializza la scena del negozio, le card dei pacchetti, il saldo e il pulsante Indietro")
	void testStartInitializesShopSceneAndPackCards() throws Exception {
		int expectedPacks = ShopCatalog.getInstance().getAvailablePacks().size();
		AtomicReference<Integer> packCardCountRef = new AtomicReference<>(0);
		AtomicReference<Boolean> hasCoinsLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			packCardCountRef.set(root.lookupAll(".pack-card").size());
			for (var node : root.lookupAll(".balance-label")) {
				if (node instanceof Label label && "500".equals(label.getText())) {
					hasCoinsLabelRef.set(true);
					break;
				}
			}
			for (var node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Indietro".equals(button.getText())) {
					hasBackButtonRef.set(true);
				}
			}
		});

		assertEquals(expectedPacks, packCardCountRef.get());
		assertTrue(hasCoinsLabelRef.get());
		assertTrue(hasBackButtonRef.get());
	}

	@Test
	@DisplayName("Pulsante Indietro: invia la richiesta di navigazione indietro al client")
	void testBackButtonSendsBackNavigationRequest() throws Exception {
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".button")) {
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
	@DisplayName("updateCoinsBalance: aggiorna il testo dell'etichetta monete")
	void testUpdateCoinsBalanceUpdatesLabelText() throws Exception {
		runOnFxThread(() -> shopView.updateCoinsBalance(1250));
		flushFxThread();

		AtomicReference<String> updatedTextRef = new AtomicReference<>();
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".balance-label")) {
				if (node instanceof Label label) {
					updatedTextRef.set(label.getText());
					break;
				}
			}
		});

		assertEquals("1250", updatedTextRef.get());
	}

	@Test
	@DisplayName("Conferma acquisto: con Conferma invia la richiesta di acquisto per il set del pacchetto")
	void testPurchaseConfirmDialogConfirmsAndSendsBuyRequest() throws Exception {
		List<Pack> availablePacks = ShopCatalog.getInstance().getAvailablePacks();
		assertTrue(availablePacks != null && !availablePacks.isEmpty());
		Pack targetPack = availablePacks.get(0);

		runOnFxThread(() -> {
			Platform.runLater(() -> closeConfirmOrCancel("Conferma"));

			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".btn-primary")) {
				if (node instanceof Button button) {
					button.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendBuyRequest(targetPack.getSet());
	}

	@Test
	@DisplayName("Conferma acquisto: con Annulla non invia alcuna richiesta di acquisto")
	void testPurchaseConfirmDialogCancelsWithoutSendingBuyRequest() throws Exception {
		runOnFxThread(() -> {
			Platform.runLater(() -> closeConfirmOrCancel("Annulla"));

			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".btn-primary")) {
				if (node instanceof Button button) {
					button.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, never()).sendBuyRequest(any(CardSet.class));
	}

	@Test
	@DisplayName("Informazioni pacchetto: apre e chiude il dialogo informativo")
	void testPackInfoDialogOpensAndCloses() throws Exception {
		AtomicReference<Boolean> foundInfoDialogRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			Platform.runLater(() -> {
				List<Window> openWindows = new ArrayList<>(Window.getWindows());
				for (int i = openWindows.size() - 1; i >= 0; i--) {
					Window window = openWindows.get(i);
					if (window != null && window != stage && window.isShowing()) {
						foundInfoDialogRef.set(true);
						window.hide();
					}
				}
			});

			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".btn-secondary")) {
				if (node instanceof Button button && "Informazioni".equals(button.getText())) {
					button.fire();
					break;
				}
			}
		});
		flushFxThread();

		assertTrue(foundInfoDialogRef.get());
	}

	@Test
	@DisplayName("handlePackOpening: mostra le carte trovate nel dialogo e lo chiude")
	void testHandlePackOpeningDisplaysOpenedCardsAndCloses() throws Exception {
		List<Integer> openedCardIds = List.of(10, 25);
		AtomicReference<Boolean> foundDialogRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			Platform.runLater(() -> {
				List<Window> openWindows = new ArrayList<>(Window.getWindows());
				for (int i = openWindows.size() - 1; i >= 0; i--) {
					Window window = openWindows.get(i);
					if (window != null && window != stage && window.isShowing()) {
						foundDialogRef.set(true);
						window.hide();
					}
				}
			});
			shopView.handlePackOpening(openedCardIds);
		});

		assertTrue(foundDialogRef.get());
	}

	@Test
	@DisplayName("handlePackOpening: gestisce lista null o vuota senza errori")
	void testHandlePackOpeningWithNullOrEmptyListDoesNotFail() throws Exception {
		runOnFxThread(() -> {
			Platform.runLater(this::hideSecondaryWindowsNow);
			shopView.handlePackOpening(null);
		});

		runOnFxThread(() -> {
			Platform.runLater(this::hideSecondaryWindowsNow);
			shopView.handlePackOpening(new ArrayList<>());
		});

		assertNotNull(stage.getScene());
	}

	@Test
	@DisplayName("handlePackOpening: con CardViewHelper null gestisce la lista di ID in sicurezza")
	void testViewWithNullCardViewHelperHandlesPackOpeningSafely() throws Exception {
		AtomicReference<ShopView> customViewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage localStage = new Stage();
			ViewStageHelper helper = new ViewStageHelper(localStage);
			ShopView view = new ShopView(client, helper, null);
			view.start();
			customViewRef.set(view);
		});
		flushFxThread();

		List<Integer> cardIds = List.of(10);
		runOnFxThread(() -> {
			Platform.runLater(this::hideAllWindowsNow);
			customViewRef.get().handlePackOpening(cardIds);
		});

		assertNotNull(customViewRef.get());
	}

	private void hideSecondaryWindowsNow() {
		List<Window> openWindows = new ArrayList<>(Window.getWindows());
		for (int i = openWindows.size() - 1; i >= 0; i--) {
			Window window = openWindows.get(i);
			if (window != null && window != stage && window.isShowing()) {
				window.hide();
			}
		}
	}

	private void hideAllWindowsNow() {
		List<Window> openWindows = new ArrayList<>(Window.getWindows());
		for (int i = openWindows.size() - 1; i >= 0; i--) {
			Window window = openWindows.get(i);
			if (window != null && window.isShowing()) {
				window.hide();
			}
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