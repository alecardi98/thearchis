package thearchis.client.gui.authentication;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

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
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import thearchis.client.handler.Client;
import thearchis.common.message.response.OperationResult;
import thearchis.common.message.response.OperationStatus;

@ExtendWith(MockitoExtension.class)
class AuthenticationViewTest {

	@Mock
	private Client mockClient;

	private AuthenticationView view;
	private Stage stage;

	@BeforeAll
	static void initJavaFx() throws InterruptedException {
		CountDownLatch latch = new CountDownLatch(1);
		try {
			Platform.startup(latch::countDown);
		} catch (IllegalStateException e) {
			latch.countDown();
		}
		latch.await(5, TimeUnit.SECONDS);
		Platform.setImplicitExit(false);
	}

	@BeforeEach
	void setUp() throws Exception {
		view = spy(new AuthenticationView(mockClient));
		lenient().doNothing().when(view).showErrorDialog(anyString());
		lenient().doNothing().when(view).showSuccessDialog(anyString());

		runOnFxThreadAndWait(() -> {
			stage = new Stage();
			view.start(stage);
		});
	}

	@AfterEach
	void tearDown() throws Exception {
		if (stage != null) {
			runOnFxThreadAndWait(() -> stage.close());
		}
	}

	private void runOnFxThreadAndWait(Runnable action) throws Exception {
		CountDownLatch latch = new CountDownLatch(1);
		AtomicReference<Throwable> exception = new AtomicReference<>();
		Platform.runLater(() -> {
			try {
				action.run();
			} catch (Throwable t) {
				exception.set(t);
			} finally {
				latch.countDown();
			}
		});
		latch.await(5, TimeUnit.SECONDS);
		if (exception.get() != null) {
			throw new RuntimeException(exception.get());
		}
	}

	private TextField getNicknameField() {
		BorderPane root = (BorderPane) stage.getScene().getRoot();
		VBox centerBox = (VBox) root.getCenter();
		return (TextField) centerBox.getChildren().get(0);
	}

	private PasswordField getPasswordField() {
		BorderPane root = (BorderPane) stage.getScene().getRoot();
		VBox centerBox = (VBox) root.getCenter();
		return (PasswordField) centerBox.getChildren().get(1);
	}

	@Test
	@DisplayName("start: configura correttamente lo stage e registra la view come observer del client")
	void testStartInitializesStageAndObserver() {
		assertNotNull(view.getStage());
		assertEquals("Thearchis®", view.getStage().getTitle());
		assertFalse(view.getStage().isResizable());
		assertNotNull(view.getLoginButton());
		assertNotNull(view.getRegisterButton());
		verify(mockClient, times(1)).addObserver(view);
	}

	@Test
	@DisplayName("loginButton: mostra errore e non invia richiesta se nickname o password sono vuoti o blank")
	void testLoginButtonWithBlankCredentials() throws Exception {
		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("   ");
			getPasswordField().setText("secret");
			view.getLoginButton().fire();
		});

		verify(view, times(1)).showErrorDialog("Inserisci nickname e password.");
		verify(mockClient, never()).sendLoginRequest(anyString(), anyString());

		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("player1");
			getPasswordField().setText("");
			view.getLoginButton().fire();
		});

		verify(view, times(2)).showErrorDialog("Inserisci nickname e password.");
		verify(mockClient, never()).sendLoginRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("loginButton: invia sendLoginRequest al client quando le credenziali sono valide")
	void testLoginButtonWithValidCredentials() throws Exception {
		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("player1");
			getPasswordField().setText("password123");
			view.getLoginButton().fire();
		});

		assertEquals("player1", view.getNickname());
		assertEquals("password123", view.getPassword());
		verify(mockClient, times(1)).sendLoginRequest("player1", "password123");
		verify(view, never()).showErrorDialog(anyString());
	}

	@Test
	@DisplayName("registerButton: mostra errore e non invia richiesta se nickname o password sono vuoti o blank")
	void testRegisterButtonWithBlankCredentials() throws Exception {
		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("");
			getPasswordField().setText("secret");
			view.getRegisterButton().fire();
		});

		verify(view, times(1)).showErrorDialog("Inserisci nickname e password.");
		verify(mockClient, never()).sendRegisterRequest(anyString(), anyString());

		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("player1");
			getPasswordField().setText("   ");
			view.getRegisterButton().fire();
		});

		verify(view, times(2)).showErrorDialog("Inserisci nickname e password.");
		verify(mockClient, never()).sendRegisterRequest(anyString(), anyString());
	}

	@Test
	@DisplayName("registerButton: invia sendRegisterRequest al client quando le credenziali sono valide")
	void testRegisterButtonWithValidCredentials() throws Exception {
		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("newPlayer");
			getPasswordField().setText("newPass123");
			view.getRegisterButton().fire();
		});

		verify(mockClient, times(1)).sendRegisterRequest("newPlayer", "newPass123");
		verify(view, never()).showErrorDialog(anyString());
	}

	@Test
	@DisplayName("onServerResponse: gestisce REGISTER_OK e NICKNAME_ALREADY_EXISTS")
	void testOnServerResponseRegisterOutcomes() {
		view.onServerResponse(new OperationResult<>(OperationStatus.REGISTER_OK, null));
		verify(view, times(1)).showSuccessDialog("Account creato con successo.");

		view.onServerResponse(new OperationResult<>(OperationStatus.NICKNAME_ALREADY_EXISTS, null));
		verify(view, times(1)).showErrorDialog("Nickname già esistente.");
	}

	@Test
	@DisplayName("onServerResponse: rimuove observer e mostra successo su LOGIN_OK")
	void testOnServerResponseLoginOk() {
		view.onServerResponse(new OperationResult<>(OperationStatus.LOGIN_OK, null));

		verify(mockClient, times(1)).removeObserver(view);
		verify(view, times(1)).showSuccessDialog("Login effettuato con successo.");
	}

	@Test
	@DisplayName("onServerResponse: mostra i messaggi di errore appropriati per gli esiti negativi del login")
	void testOnServerResponseLoginErrors() {
		view.onServerResponse(new OperationResult<>(OperationStatus.INVALID_CREDENTIALS, null));
		verify(view, times(1)).showErrorDialog("Credenziali non valide.");

		view.onServerResponse(new OperationResult<>(OperationStatus.ALREADY_LOGGED_IN, null));
		verify(view, times(1)).showErrorDialog("Utente già loggato.");

		view.onServerResponse(new OperationResult<>(OperationStatus.BAD_REQUEST, null));
		verify(view, times(1)).showErrorDialog("Richiesta non valida.");

		view.onServerResponse(new OperationResult<>(OperationStatus.DB_ERROR, null));
		verify(view, times(1)).showErrorDialog("Errore del server.");
	}

	@Test
	@DisplayName("onServerResponse: ignora silenziosamente stati non gestiti dalla view")
	void testOnServerResponseUnhandledStatus() {
		view.onServerResponse(new OperationResult<>(OperationStatus.SHOP_OK, null));

		verify(view, never()).showSuccessDialog(anyString());
		verify(view, never()).showErrorDialog(anyString());
		verify(mockClient, never()).removeObserver(view);
	}
	
	@Test
	@DisplayName("passwordField: premere Invio attiva il loginButton")
	void testPasswordFieldEnterTriggersLogin() throws Exception {
		runOnFxThreadAndWait(() -> {
			getNicknameField().setText("player1");
			getPasswordField().setText("password123");
			getPasswordField().fireEvent(new javafx.event.ActionEvent());
		});

		verify(mockClient, times(1)).sendLoginRequest("player1", "password123");
	}

}