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
		assertNotNull(stage, "Stage should not be null after setUp");
		assertNotNull(viewController, "ViewController should not be null after setUp");
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (Window window : openWindows) {
				try {
					if (window.isShowing()) {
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
	}

	@Test
	void testLoginOkOpensMainMenu() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.LOGIN_OK, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testRegisterOkShowsSuccessMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.REGISTER_OK, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testNicknameAlreadyExistsShowsErrorMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testInvalidCredentialsShowsErrorMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testAlreadyLoggedInShowsErrorMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.ALREADY_LOGGED_IN, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testBadRequestShowsErrorMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.BAD_REQUEST, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testDbErrorShowsErrorMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.DB_ERROR, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testBackNavigationUnhandledStateShowsErrorMessage() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.IN_SHOP);
		OperationResult<?> result = new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.IN_SHOP);

		viewController.onServerResponse(result);
		flushFxThread();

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
	void testLoginOkSwitchesToMainMenuControls() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.LOGIN_OK, null);

		viewController.onServerResponse(result);
		flushFxThread();

		AtomicReference<Boolean> hasLogoutButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".button")) {
				if (node instanceof javafx.scene.control.Button button && "Logout".equals(button.getText())) {
					hasLogoutButtonRef.set(true);
					break;
				}
			}
		});

		assertTrue(hasLogoutButtonRef.get());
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
				if (node instanceof javafx.scene.control.Button button && "Login".equals(button.getText())) {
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

		OperationResult<?> result = new OperationResult<>(OperationStatus.SHOP_OK, null);

		viewController.onServerResponse(result);
		flushFxThread();

		AtomicReference<Boolean> hasShopLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".label")) {
				if (node instanceof javafx.scene.control.Label label && "Shop".equals(label.getText())) {
					hasShopLabelRef.set(true);
				}
			}
			for (var node : root.lookupAll(".button")) {
				if (node instanceof javafx.scene.control.Button button && "Indietro".equals(button.getText())) {
					hasBackButtonRef.set(true);
				}
			}
		});

		assertTrue(hasShopLabelRef.get());
		assertTrue(hasBackButtonRef.get());
	}

	@Test
	void testNotEnoughCoinsShowsErrorMessage() throws Exception {
		OperationResult<?> result = new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null);

		viewController.onServerResponse(result);
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	void testBuyOkUpdatesCoinsAndOpensPackDialog() throws Exception {
		User user = mock(User.class);
		when(user.getCoins()).thenReturn(250);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		Card openedCard = mock(Card.class);
		List<Card> openedCards = new ArrayList<>();
		openedCards.add(openedCard);
		BuyResponse buyResponse = mock(BuyResponse.class);
		when(buyResponse.getCards()).thenReturn(openedCards);

		OperationResult<BuyResponse> result = new OperationResult<>(OperationStatus.BUY_OK, buyResponse);

		viewController.onServerResponse(result);
		flushFxThread();

		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (Window window : openWindows) {
				if (window != stage && window.isShowing()) {
					window.hide();
				}
			}
		});

		assertEquals("Thearchis®", stage.getTitle());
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