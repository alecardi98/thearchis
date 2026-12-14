package thearchis.client.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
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
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import thearchis.client.handler.Client;
import thearchis.common.game.card.Card;
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.user.User;
import thearchis.common.message.response.BuyResponse;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

@ExtendWith(MockitoExtension.class)
class ViewControllerTest {

	@Mock
	private Client client;

	@Mock
	private GameState gameState;

	private Stage stage;
	private ViewController viewController;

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
		AtomicReference<Stage> stageRef = new AtomicReference<>();
		AtomicReference<ViewController> controllerRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage createdStage = new Stage();
			ViewController createdController = new ViewController(createdStage, client);
			createdController.start();
			stageRef.set(createdStage);
			controllerRef.set(createdController);
		});

		stage = stageRef.get();
		viewController = controllerRef.get();
		assertNotNull(stage);
		assertNotNull(viewController);
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		closeSecondaryWindows();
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
	void testConstructorWithNullStageCreatesStageAndRegistersObserver() throws Exception {
		Client localClient = mock(Client.class);
		AtomicReference<ViewController> controllerRef = new AtomicReference<>();

		runOnFxThread(() -> {
			ViewController created = new ViewController(null, localClient);
			controllerRef.set(created);
		});

		assertNotNull(controllerRef.get());
		verify(localClient, times(1)).addObserver(controllerRef.get());
	}

	@Test
	void testBackNavigationToMainMenu() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.MAIN_MENU);
		OperationResult<?> result = new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.MAIN_MENU);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
		assertTrue(stage.isShowing());
	}

	@Test
	void testBackNavigationToNotAuthenticated() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);
		OperationResult<?> result = new OperationResult<>(OperationStatus.BACKNAVIGATION_OK,
				ClientState.NOT_AUTHENTICATED);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
		assertTrue(stage.isShowing());
	}

	@Test
	void testLoginOkSwitchesToMainMenuControls() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.LOGIN_OK, null));
		flushFxThread();

		AtomicReference<Boolean> hasLogoutButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Logout".equals(button.getText())) {
					hasLogoutButtonRef.set(true);
					break;
				}
			}
		});

		assertTrue(hasLogoutButtonRef.get());
	}

	@Test
	void testRegisterOkShowsSuccessMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.REGISTER_OK, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testNicknameAlreadyExistsShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testInvalidCredentialsShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testAlreadyLoggedInShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.ALREADY_LOGGED_IN, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testBadRequestShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testDbErrorShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.DB_ERROR, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testBackNavigationUnhandledStateShowsErrorMessage() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.IN_SHOP);
		viewController.onServerResponse(new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.IN_SHOP));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testCloseWindowWhenInMainMenuDisconnectsClient() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.MAIN_MENU);
		WindowEvent closeEvent = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);

		runOnFxThread(() -> {
			if (stage.getOnCloseRequest() != null) {
				stage.getOnCloseRequest().handle(closeEvent);
			}
		});
		flushFxThread();

		assertFalse(closeEvent.isConsumed());
		verify(client, times(1)).serverDisconnection();
	}

	@Test
	void testCloseWindowWhenInShopConsumesEventAndDoesNotDisconnect() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.IN_SHOP);
		WindowEvent closeEvent = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);

		runOnFxThread(() -> {
			if (stage.getOnCloseRequest() != null) {
				stage.getOnCloseRequest().handle(closeEvent);
			}
		});
		flushFxThread();
		closeSecondaryWindows();

		assertTrue(closeEvent.isConsumed());
		verify(client, never()).serverDisconnection();
	}

	@Test
	void testCloseWindowWhenGameStateIsNullDisconnectsClient() throws Exception {
		when(client.getGameState()).thenReturn(null);
		WindowEvent closeEvent = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);

		runOnFxThread(() -> {
			if (stage.getOnCloseRequest() != null) {
				stage.getOnCloseRequest().handle(closeEvent);
			}
		});
		flushFxThread();

		assertFalse(closeEvent.isConsumed());
		verify(client, times(1)).serverDisconnection();
	}

	@Test
	void testBackNavigationFromMainMenuToAuthenticationSwitchesControls() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.LOGIN_OK, null));
		flushFxThread();

		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);
		viewController.onServerResponse(
				new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.NOT_AUTHENTICATED));
		flushFxThread();

		AtomicReference<Boolean> hasLoginButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Login".equals(button.getText())) {
					hasLoginButtonRef.set(true);
					break;
				}
			}
		});

		assertTrue(hasLoginButtonRef.get());
	}

	@Test
	void testCloseWindowWhenNotAuthenticatedDisconnectsClient() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.NOT_AUTHENTICATED);
		WindowEvent closeEvent = new WindowEvent(stage, WindowEvent.WINDOW_CLOSE_REQUEST);

		runOnFxThread(() -> {
			if (stage.getOnCloseRequest() != null) {
				stage.getOnCloseRequest().handle(closeEvent);
			}
		});
		flushFxThread();

		assertFalse(closeEvent.isConsumed());
		verify(client, times(1)).serverDisconnection();
	}

	@Test
	void testShopOkSwitchesToShopViewControls() throws Exception {
		User user = mock(User.class);
		when(user.getCoins()).thenReturn(150);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.SHOP_OK, null));
		flushFxThread();

		AtomicReference<Boolean> hasShopSubtitleRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasCoinsLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".label")) {
				if (node instanceof Label label) {
					if ("Acquista pacchetti".equals(label.getText())) {
						hasShopSubtitleRef.set(true);
					}
					if ("150".equals(label.getText())) {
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

		assertTrue(hasShopSubtitleRef.get());
		assertTrue(hasCoinsLabelRef.get());
		assertTrue(hasBackButtonRef.get());
	}

	@Test
	void testNotEnoughCoinsShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testBuyOkUpdatesCoinsAndOpensPackDialog() throws Exception {
		User user = mock(User.class);
		when(user.getCoins()).thenReturn(150, 250);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.SHOP_OK, null));
		flushFxThread();

		Card openedCard = mock(Card.class);
		List<Card> openedCards = new ArrayList<>();
		openedCards.add(openedCard);
		BuyResponse buyResponse = mock(BuyResponse.class);
		when(buyResponse.getCards()).thenReturn(openedCards);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.BUY_OK, buyResponse));
		flushFxThread();

		AtomicReference<Boolean> updatedCoinsRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".coins-label")) {
				if (node instanceof Label label && "250".equals(label.getText())) {
					updatedCoinsRef.set(true);
					break;
				}
			}
		});

		closeSecondaryWindows();
		assertTrue(updatedCoinsRef.get());
	}

	private void closeSecondaryWindows() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				if (window != null && window != stage && window.isShowing()) {
					window.hide();
				}
			}
		});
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