package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.DialogPane;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.gui.helpers.CardViewHelper;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.shop.Pack;
import thearchis.common.game.shop.ShopCatalog;
import thearchis.common.game.state.GameState;
import thearchis.common.game.user.User;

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
			ShopView createdView = new ShopView(createdStage, client, createdStageHelper, createdCardViewHelper);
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
	void testStartInitializesShopSceneAndPackCards() throws Exception {
		int expectedPacks = ShopCatalog.getInstance().getAvailablePacks().size();
		AtomicReference<Integer> packCardCountRef = new AtomicReference<>(0);
		AtomicReference<Boolean> hasShopLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasCoinsLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			packCardCountRef.set(root.lookupAll(".pack-card").size());
			for (var node : root.lookupAll(".label")) {
				if (node instanceof Label label) {
					if ("Shop".equals(label.getText())) {
						hasShopLabelRef.set(true);
					}
					if ("500".equals(label.getText())) {
						hasCoinsLabelRef.set(true);
					}
				}
			}
			for (var node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Indietro".equals(button.getText())) {
					hasBackButtonRef.set(true);
				}
			}
		});

		assertEquals(expectedPacks, packCardCountRef.get());
		assertTrue(hasShopLabelRef.get());
		assertTrue(hasCoinsLabelRef.get());
		assertTrue(hasBackButtonRef.get());
	}

	@Test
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
	void testUpdateCoinsBalanceUpdatesLabelText() throws Exception {
		runOnFxThread(() -> shopView.updateCoinsBalance(1250));
		flushFxThread();

		AtomicReference<String> updatedTextRef = new AtomicReference<>();
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".coins-label")) {
				if (node instanceof Label label) {
					updatedTextRef.set(label.getText());
					break;
				}
			}
		});

		assertEquals("Monete: 1250", updatedTextRef.get());
	}

	@Test
	void testShowErrorDialogOpensErrorAlert() throws Exception {
		runOnFxThread(() -> shopView.showErrorDialog("Errore di test"));

		AtomicReference<Boolean> foundAlertRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				if (window != null && window != stage && window.isShowing()) {
					foundAlertRef.set(true);
					window.hide();
				}
			}
		});

		assertTrue(foundAlertRef.get());
	}

	@Test
	void testHandlePackOpeningDisplaysOpenedCardsAndCloses() throws Exception {
		Card cardOne = mock(Card.class);
		Card cardTwo = mock(Card.class);
		List<Card> openedCards = new ArrayList<>();
		openedCards.add(cardOne);
		openedCards.add(cardTwo);

		runOnFxThread(() -> shopView.handlePackOpening(openedCards));

		AtomicReference<Boolean> foundDialogRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				if (window != null && window != stage && window.isShowing()) {
					foundDialogRef.set(true);
					window.hide();
				}
			}
		});

		assertTrue(foundDialogRef.get());
	}

	@Test
	void testHandlePackOpeningWithNullOrEmptyListDoesNotFail() throws Exception {
		runOnFxThread(() -> shopView.handlePackOpening(null));

		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				if (window != null && window != stage && window.isShowing()) {
					window.hide();
				}
			}
		});

		List<Card> emptyList = new ArrayList<>();
		runOnFxThread(() -> shopView.handlePackOpening(emptyList));

		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				if (window != null && window != stage && window.isShowing()) {
					window.hide();
				}
			}
		});

		assertNotNull(stage.getScene());
	}

	@Test
	void testViewWithNullStageAndNullCardViewHelperHandlesPackOpeningSafely() throws Exception {
		AtomicReference<ShopView> customViewRef = new AtomicReference<>();
		runOnFxThread(() -> {
			Stage owner = new Stage();
			ViewStageHelper helper = new ViewStageHelper(owner) {
				@Override
				public Rectangle2D prepareStage(boolean fullScreen) {
					return new Rectangle2D(0, 0, 1280, 720);
				}
			};
			ShopView view = new ShopView(null, client, helper, null);
			view.start();
			customViewRef.set(view);
		});
		flushFxThread();

		List<Card> cards = new ArrayList<>();
		cards.add(mock(Card.class));
		runOnFxThread(() -> customViewRef.get().handlePackOpening(cards));

		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				if (window != null && window.isShowing()) {
					window.hide();
				}
			}
		});

		assertNotNull(customViewRef.get());
	}

	@Test
	void testPurchaseConfirmDialogConfirmsAndSendsBuyRequest() throws Exception {
		List<Pack> availablePacks = ShopCatalog.getInstance().getAvailablePacks();
		assertFalseOrProceed(availablePacks);
		Pack targetPack = availablePacks.get(0);

		runOnFxThread(() -> {
			Platform.runLater(() -> {
				List<Window> openWindows = new ArrayList<>(Window.getWindows());
				for (int i = openWindows.size() - 1; i >= 0; i--) {
					Window window = openWindows.get(i);
					if (window != null && window != stage && window.isShowing() && window.getScene() != null
							&& window.getScene().getRoot() instanceof DialogPane pane) {
						for (ButtonType bt : pane.getButtonTypes()) {
							if ("Conferma".equals(bt.getText())) {
								var btnNode = pane.lookupButton(bt);
								if (btnNode instanceof Button confirmBtn) {
									confirmBtn.fire();
									break;
								}
							}
						}
					}
				}
			});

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
	void testPurchaseConfirmDialogCancelsWithoutSendingBuyRequest() throws Exception {
		runOnFxThread(() -> {
			Platform.runLater(() -> {
				List<Window> openWindows = new ArrayList<>(Window.getWindows());
				for (int i = openWindows.size() - 1; i >= 0; i--) {
					Window window = openWindows.get(i);
					if (window != null && window != stage && window.isShowing() && window.getScene() != null
							&& window.getScene().getRoot() instanceof DialogPane pane) {
						for (ButtonType bt : pane.getButtonTypes()) {
							if ("Annulla".equals(bt.getText())) {
								var btnNode = pane.lookupButton(bt);
								if (btnNode instanceof Button cancelBtn) {
									cancelBtn.fire();
									break;
								}
							}
						}
					}
				}
			});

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

	private void assertFalseOrProceed(List<Pack> packs) {
		assertTrue(packs != null && !packs.isEmpty());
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
		assertTrue(latch.await(5, TimeUnit.SECONDS), "Timed out waiting for JavaFX Application Thread");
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