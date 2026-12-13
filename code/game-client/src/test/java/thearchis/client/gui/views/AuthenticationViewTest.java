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
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.event.ActionEvent;
import javafx.scene.Node;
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
			AuthenticationView v = new AuthenticationView(s, client, helper);
			v.start();
			stageRef.set(s);
			viewRef.set(v);
		});

		stage = stageRef.get();
		view = viewRef.get();
		assertNotNull(stage, "Stage should not be null after setUp");
		assertNotNull(view, "AuthenticationView should not be null after setUp");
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
	void testStartInitializesStageAndControls() throws Exception {
		AtomicReference<String> titleRef = new AtomicReference<>();
		AtomicReference<Boolean> showingRef = new AtomicReference<>();

		runOnFxThread(() -> {
			titleRef.set(stage.getTitle());
			showingRef.set(stage.isShowing());
		});

		assertEquals("Thearchis®", titleRef.get());
		assertTrue(showingRef.get());
		assertNotNull(view.getLoginButton());
		assertNotNull(view.getRegisterButton());
	}

	@Test
	void testLoginButtonWithEmptyCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			view.getLoginButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	void testRegisterButtonWithEmptyCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
	void testLoginButtonWithValidCredentialsCallsClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = null;
			PasswordField pass = null;
			for (Node node : view.getLoginButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof PasswordField passwordField) {
					pass = passwordField;
				} else if (node instanceof TextField textField) {
					nick = textField;
				}
			}
			assertNotNull(nick);
			assertNotNull(pass);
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
	void testRegisterButtonWithValidCredentialsCallsClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = null;
			PasswordField pass = null;
			for (Node node : view.getRegisterButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof PasswordField passwordField) {
					pass = passwordField;
				} else if (node instanceof TextField textField) {
					nick = textField;
				}
			}
			assertNotNull(nick);
			assertNotNull(pass);
			nick.setText("player2");
			pass.setText("pass456");
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, times(1)).sendRegisterRequest("player2", "pass456");
	}

	@Test
	void testLoginButtonWithBlankCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = null;
			PasswordField pass = null;
			for (Node node : view.getLoginButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof PasswordField passwordField) {
					pass = passwordField;
				} else if (node instanceof TextField textField) {
					nick = textField;
				}
			}
			assertNotNull(nick);
			assertNotNull(pass);
			nick.setText("   ");
			pass.setText("   ");
			view.getLoginButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	void testRegisterButtonWithBlankCredentialsDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = null;
			PasswordField pass = null;
			for (Node node : view.getRegisterButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof PasswordField passwordField) {
					pass = passwordField;
				} else if (node instanceof TextField textField) {
					nick = textField;
				}
			}
			assertNotNull(nick);
			assertNotNull(pass);
			nick.setText("   ");
			pass.setText("   ");
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
	void testPasswordFieldEnterTriggersLogin() throws Exception {
		runOnFxThread(() -> {
			TextField nick = null;
			PasswordField pass = null;
			for (Node node : view.getLoginButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof PasswordField passwordField) {
					pass = passwordField;
				} else if (node instanceof TextField textField) {
					nick = textField;
				}
			}
			assertNotNull(nick);
			assertNotNull(pass);
			nick.setText("player1");
			pass.setText("secret123");
			pass.fireEvent(new ActionEvent());
		});
		flushFxThread();

		verify(client, times(1)).sendLoginRequest("player1", "secret123");
	}

	@Test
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
	void testLoginButtonWithOnlyNicknameDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			TextField nick = null;
			for (Node node : view.getLoginButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof TextField textField && !(node instanceof PasswordField)) {
					nick = textField;
				}
			}
			assertNotNull(nick);
			nick.setText("player1");
			view.getLoginButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	void testRegisterButtonWithOnlyPasswordDoesNotCallClient() throws Exception {
		runOnFxThread(() -> {
			PasswordField pass = null;
			for (Node node : view.getRegisterButton().getScene().getRoot().lookupAll(".auth-field")) {
				if (node instanceof PasswordField passwordField) {
					pass = passwordField;
				}
			}
			assertNotNull(pass);
			pass.setText("pass456");
			view.getRegisterButton().fire();
		});
		flushFxThread();

		verify(client, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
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