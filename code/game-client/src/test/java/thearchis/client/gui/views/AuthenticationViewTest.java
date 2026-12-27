package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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
import javafx.event.ActionEvent;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;

@ExtendWith(MockitoExtension.class)
class AuthenticationViewTest {

	@Mock
	private Client client;

	private Stage stage;
	private AuthenticationView view;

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
		AtomicReference<AuthenticationView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage s = new Stage();
			ViewStageHelper helper = new ViewStageHelper(s);
			AuthenticationView v = new AuthenticationView(client, helper);
			v.start();
			stageRef.set(s);
			viewRef.set(v);
		});

		stage = stageRef.get();
		view = viewRef.get();
		assertNotNull(stage);
		assertNotNull(view);
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (Window window : openWindows) {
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
	@DisplayName("start: inizializza stage, stile e controlli di autenticazione")
	void testStartInitializesStageAndControls() throws Exception {
		AtomicReference<String> titleRef = new AtomicReference<>();
		AtomicReference<Boolean> showingRef = new AtomicReference<>();
		AtomicReference<Boolean> subtitleFoundRef = new AtomicReference<>(false);
		AtomicReference<Boolean> rootStyleFoundRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			titleRef.set(stage.getTitle());
			showingRef.set(stage.isShowing());
			var root = stage.getScene().getRoot();
			rootStyleFoundRef.set(root.getStyleClass().contains("auth-root"));
			for (Node node : root.lookupAll(".label")) {
				if (node instanceof Label label && "Accedi o crea un nuovo account".equals(label.getText())) {
					subtitleFoundRef.set(true);
					break;
				}
			}
		});

		assertEquals("Thearchis®", titleRef.get());
		assertTrue(showingRef.get());
		assertTrue(rootStyleFoundRef.get());
		assertTrue(subtitleFoundRef.get());
		assertNotNull(view.getLoginButton());
		assertNotNull(view.getRegisterButton());
	}

	@Test
	@DisplayName("Login: non invia richiesta con credenziali vuote")
	void testLoginButtonWithEmptyCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> view.getLoginButton().fire());
		flushFxThread();

		verify(client, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("Registrazione: non invia richiesta con credenziali vuote")
	void testRegisterButtonWithEmptyCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> view.getRegisterButton().fire());
		flushFxThread();

		verify(client, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("Login: invia richiesta con credenziali valide")
	void testLoginButtonWithValidCredentialsCallsClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = findNicknameField();
			PasswordField pass = findPasswordField();
			nick.setText("player1");
			pass.setText("secret123");
			view.getLoginButton().fire();
		});
		flushFxThread();

		assertEquals("player1", view.getNickname());
		assertEquals("secret123", view.getPassword());
		verify(client, times(1)).sendLoginRequest("player1", "secret123");
	}

	@Test
	@DisplayName("Registrazione: invia richiesta con credenziali valide")
	void testRegisterButtonWithValidCredentialsCallsClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = findNicknameField();
			PasswordField pass = findPasswordField();
			nick.setText("player2");
			pass.setText("pass456");
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, times(1)).sendRegisterRequest("player2", "pass456");
	}

	@Test
	@DisplayName("Login: non invia richiesta con credenziali di soli spazi")
	void testLoginButtonWithBlankCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			findNicknameField().setText("   ");
			findPasswordField().setText("   ");
			view.getLoginButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("Registrazione: non invia richiesta con credenziali di soli spazi")
	void testRegisterButtonWithBlankCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			findNicknameField().setText("   ");
			findPasswordField().setText("   ");
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("PasswordField: invia richiesta di login alla pressione di Invio")
	void testPasswordFieldEnterTriggersLogin() throws Exception {
		runOnFxThread(() -> {
			findNicknameField().setText("player1");
			PasswordField pass = findPasswordField();
			pass.setText("secret123");
			pass.fireEvent(new ActionEvent());
		});
		flushFxThread();

		verify(client, times(1)).sendLoginRequest("player1", "secret123");
	}

	@Test
	@DisplayName("start: mantiene lo stage visibile e non ridimensionabile al riavvio")
	void testRestartKeepsStageShowingAndResizableFalse() throws Exception {
		AtomicReference<Boolean> showingRef = new AtomicReference<>();
		AtomicReference<Boolean> resizableRef = new AtomicReference<>();

		runOnFxThread(() -> {
			view.start();
			showingRef.set(stage.isShowing());
			resizableRef.set(stage.isResizable());
		});
		flushFxThread();

		assertTrue(showingRef.get());
		assertEquals(Boolean.FALSE, resizableRef.get());
		assertNotNull(view.getLoginButton());
		assertNotNull(view.getRegisterButton());
	}

	@Test
	@DisplayName("Login: non invia richiesta con solo nickname")
	void testLoginButtonWithOnlyNicknameDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			findNicknameField().setText("player1");
			view.getLoginButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("Registrazione: non invia richiesta con sola password")
	void testRegisterButtonWithOnlyPasswordDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			findPasswordField().setText("pass456");
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("Listener posizione: ripristinano le coordinate bloccate")
	void testPositionListenersRestoreLockedCoordinates() throws Exception {
		AtomicReference<Double> expectedXRef = new AtomicReference<>();
		AtomicReference<Double> expectedYRef = new AtomicReference<>();
		AtomicReference<Double> actualXRef = new AtomicReference<>();
		AtomicReference<Double> actualYRef = new AtomicReference<>();

		runOnFxThread(() -> {
			expectedXRef.set(stage.getX());
			expectedYRef.set(stage.getY());
			stage.setX(expectedXRef.get() + 120.0);
			stage.setY(expectedYRef.get() + 80.0);
		});
		flushFxThread();

		runOnFxThread(() -> {
			actualXRef.set(stage.getX());
			actualYRef.set(stage.getY());
		});

		assertEquals(expectedXRef.get(), actualXRef.get());
		assertEquals(expectedYRef.get(), actualYRef.get());
	}

	@Test
	@DisplayName("Pulsanti autenticazione: verificano default e classi CSS")
	void testLoginButtonDefaultAndStyleClasses() throws Exception {
		AtomicReference<Boolean> defaultBtnRef = new AtomicReference<>(false);
		AtomicReference<Boolean> primaryStyleRef = new AtomicReference<>(false);
		AtomicReference<Boolean> secondaryStyleRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			defaultBtnRef.set(view.getLoginButton().isDefaultButton());
			primaryStyleRef.set(view.getLoginButton().getStyleClass().contains("btn-primary"));
			secondaryStyleRef.set(view.getRegisterButton().getStyleClass().contains("btn-secondary"));
		});

		assertTrue(defaultBtnRef.get());
		assertTrue(primaryStyleRef.get());
		assertTrue(secondaryStyleRef.get());
	}

	private TextField findNicknameField() {
		for (Node node : view.getLoginButton().getScene().getRoot().lookupAll(".auth-field")) {
			if (node instanceof TextField textField && !(node instanceof PasswordField)) {
				return textField;
			}
		}
		throw new AssertionError("Nickname TextField not found");
	}

	private PasswordField findPasswordField() {
		for (Node node : view.getLoginButton().getScene().getRoot().lookupAll(".auth-field")) {
			if (node instanceof PasswordField passwordField) {
				return passwordField;
			}
		}
		throw new AssertionError("PasswordField not found");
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