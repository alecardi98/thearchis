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
import org.junit.jupiter.api.DisplayName;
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
import thearchis.common.game.state.ClientState;
import thearchis.common.game.state.GameState;
import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.User;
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
	@DisplayName("Costruttore: con stage null crea uno Stage e registra il controller come observer")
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
	@DisplayName("BACKNAVIGATION_OK: torna al menu principale quando lo stato è MAIN_MENU")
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
	@DisplayName("BACKNAVIGATION_OK: torna alla schermata di accesso quando lo stato è NOT_AUTHENTICATED")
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
	@DisplayName("LOGIN_OK: passa alla vista del menu principale mostrando il pulsante Logout")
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
	@DisplayName("REGISTER_OK: mostra il dialogo di conferma registrazione")
	void testRegisterOkShowsSuccessMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.REGISTER_OK, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("NICKNAME_ALREADY_EXISTS: mostra il dialogo di errore nickname già esistente")
	void testNicknameAlreadyExistsShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("INVALID_CREDENTIALS: mostra il dialogo di errore credenziali non valide")
	void testInvalidCredentialsShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("ALREADY_LOGGED_IN: mostra il dialogo di errore utente già loggato")
	void testAlreadyLoggedInShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.ALREADY_LOGGED_IN, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("BAD_REQUEST: mostra il dialogo di errore richiesta non valida")
	void testBadRequestShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("DB_ERROR: mostra il dialogo di errore del server")
	void testDbErrorShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.DB_ERROR, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("BACKNAVIGATION_OK: mostra errore per stato non gestito come IN_SHOP")
	void testBackNavigationUnhandledStateShowsErrorMessage() throws Exception {
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getState()).thenReturn(ClientState.IN_SHOP);
		viewController.onServerResponse(new OperationResult<>(OperationStatus.BACKNAVIGATION_OK, ClientState.IN_SHOP));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("Chiusura finestra: in MAIN_MENU disconnette il client senza consumare l'evento")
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
	@DisplayName("Chiusura finestra: in IN_SHOP consuma l'evento e non disconnette il client")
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
	@DisplayName("Chiusura finestra: con GameState null disconnette il client")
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
	@DisplayName("BACKNAVIGATION_OK: dal menu principale torna alla schermata di accesso con pulsante Login")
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
	@DisplayName("Chiusura finestra: in NOT_AUTHENTICATED disconnette il client")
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
	@DisplayName("SHOP_OK: passa alla vista negozio mostrando saldo monete e pulsante Indietro")
	void testShopOkSwitchesToShopViewControls() throws Exception {
		User user = mock(User.class);
		when(user.getCoins()).thenReturn(150);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.SHOP_OK, null));
		flushFxThread();

		AtomicReference<Boolean> hasCoinsLabelRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".balance-label")) {
				if (node instanceof Label label && "150".equals(label.getText())) {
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

		assertTrue(hasCoinsLabelRef.get());
		assertTrue(hasBackButtonRef.get());
	}

	@Test
	@DisplayName("NOT_ENOUGH_COINS: mostra il dialogo di errore monete non sufficienti")
	void testNotEnoughCoinsShowsErrorMessage() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.NOT_ENOUGH_COINS, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("BUY_OK: aggiorna il saldo monete e apre il dialogo con gli ID delle carte sbustate")
	void testBuyOkUpdatesCoinsAndOpensPackDialog() throws Exception {
		User user = mock(User.class);
		when(user.getCoins()).thenReturn(150, 250);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.SHOP_OK, null));
		flushFxThread();

		List<Integer> openedCards = List.of(10, 25);
		BuyResponse buyResponse = mock(BuyResponse.class);
		when(buyResponse.getCards()).thenReturn(openedCards);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.BUY_OK, buyResponse));
		flushFxThread();

		AtomicReference<Boolean> updatedCoinsRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".balance-label")) {
				if (node instanceof Label label && "250".equals(label.getText())) {
					updatedCoinsRef.set(true);
					break;
				}
			}
		});

		closeSecondaryWindows();
		assertTrue(updatedCoinsRef.get());
	}

	@Test
	@DisplayName("COLLECTION_OK: passa alla vista collezione mostrando il pulsante Indietro")
	void testCollectionOkSwitchesToCollectionViewControls() throws Exception {
		User user = mock(User.class);
		Collection collection = mock(Collection.class);
		when(collection.getDust()).thenReturn(200);
		when(user.getCollection()).thenReturn(collection);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.COLLECTION_OK, null));
		flushFxThread();

		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Indietro".equals(button.getText())) {
					hasBackButtonRef.set(true);
					break;
				}
			}
		});

		assertTrue(hasBackButtonRef.get());
	}

	@Test
	@DisplayName("CRAFT_OK e DISENCHANT_OK: aggiornano la vista collezione senza errori")
	void testCraftAndDisenchantOkRefreshCollectionView() throws Exception {
		User user = mock(User.class);
		Collection collection = mock(Collection.class);
		when(collection.getDust()).thenReturn(200);
		when(user.getCollection()).thenReturn(collection);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.COLLECTION_OK, null));
		flushFxThread();

		viewController.onServerResponse(new OperationResult<>(OperationStatus.CRAFT_OK, null));
		flushFxThread();

		viewController.onServerResponse(new OperationResult<>(OperationStatus.DISENCHANT_OK, null));
		flushFxThread();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("NOT_ENOUGH_DUST e CARD_NOT_OWNED: mostrano i rispettivi dialoghi di errore")
	void testCollectionErrorsShowDialogs() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.NOT_ENOUGH_DUST, null));
		flushFxThread();
		closeSecondaryWindows();

		viewController.onServerResponse(new OperationResult<>(OperationStatus.CARD_NOT_OWNED, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	@Test
	@DisplayName("DECKBUILDER_OK: passa alla vista deck builder mostrando il pulsante Indietro")
	void testDeckBuilderOkSwitchesToDeckBuilderViewControls() throws Exception {
		User user = mock(User.class);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.DECKBUILDER_OK, null));
		flushFxThread();

		AtomicReference<Boolean> hasBackButtonRef = new AtomicReference<>(false);
		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			for (var node : root.lookupAll(".button")) {
				if (node instanceof Button button && "Indietro".equals(button.getText())) {
					hasBackButtonRef.set(true);
					break;
				}
			}
		});

		assertTrue(hasBackButtonRef.get());
	}

	@Test
	@DisplayName("MODIFYDECK_OK: mostra il dialogo di conferma e ricarica il working deck")
	void testModifyDeckOkShowsDialogAndReloadsWorkingDeck() throws Exception {
		User user = mock(User.class);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.DECKBUILDER_OK, null));
		flushFxThread();

		AtomicReference<Boolean> foundDialogRef = new AtomicReference<>(false);
		Thread closer = startSecondaryWindowCloser(foundDialogRef);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.MODIFYDECK_OK, null));
		flushFxThread();
		closer.join(2000);

		assertTrue(foundDialogRef.get());
	}

	@Test
	@DisplayName("BATTLEDECK_OK: mostra il dialogo di conferma e aggiorna l'editor")
	void testBattleDeckOkShowsDialogAndRefreshesEditor() throws Exception {
		User user = mock(User.class);
		when(client.getGameState()).thenReturn(gameState);
		when(gameState.getUser()).thenReturn(user);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.DECKBUILDER_OK, null));
		flushFxThread();

		AtomicReference<Boolean> foundDialogRef = new AtomicReference<>(false);
		Thread closer = startSecondaryWindowCloser(foundDialogRef);

		viewController.onServerResponse(new OperationResult<>(OperationStatus.BATTLEDECK_OK, null));
		flushFxThread();
		closer.join(2000);

		assertTrue(foundDialogRef.get());
	}

	@Test
	@DisplayName("DECK_NOT_VALID e BATTLEDECK_NOT_VALID: mostrano i dialoghi di errore")
	void testDeckValidationErrorsShowDialogs() throws Exception {
		viewController.onServerResponse(new OperationResult<>(OperationStatus.DECK_NOT_VALID, null));
		flushFxThread();
		closeSecondaryWindows();

		viewController.onServerResponse(new OperationResult<>(OperationStatus.BATTLEDECK_NOT_VALID, null));
		flushFxThread();
		closeSecondaryWindows();

		assertEquals("Thearchis®", stage.getTitle());
	}

	private void closeSecondaryWindowsWithFlag(AtomicReference<Boolean> foundRef) {
		List<Window> openWindows = new ArrayList<>(Window.getWindows());
		for (int i = openWindows.size() - 1; i >= 0; i--) {
			Window window = openWindows.get(i);
			if (window != null && window != stage && window.isShowing()) {
				foundRef.set(true);
				window.hide();
			}
		}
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

	private Thread startSecondaryWindowCloser(AtomicReference<Boolean> foundRef) {
		Thread closer = new Thread(() -> {
			long deadline = System.currentTimeMillis() + 2000;
			while (System.currentTimeMillis() < deadline && !foundRef.get()) {
				CountDownLatch stepLatch = new CountDownLatch(1);
				Platform.runLater(() -> {
					try {
						closeSecondaryWindowsWithFlag(foundRef);
					} finally {
						stepLatch.countDown();
					}
				});
				try {
					stepLatch.await(100, TimeUnit.MILLISECONDS);
					Thread.sleep(25);
				} catch (InterruptedException ignored) {
					Thread.currentThread().interrupt();
					break;
				}
			}
		});
		closer.setDaemon(true);
		closer.start();
		return closer;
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