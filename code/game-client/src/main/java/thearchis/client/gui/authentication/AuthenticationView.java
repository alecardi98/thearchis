package thearchis.client.gui.authentication;

import java.net.URL;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import thearchis.client.gui.ClientObserver;
import thearchis.client.handler.Client;
import thearchis.common.message.response.OperationResult;

public class AuthenticationView implements ClientObserver {

	private static final String CSS_PATH = "/css/authentication.css";
	private static final String LOGO_PATH = "/images/logo.png";

	private final Client client;

	private Stage stage;
	private TextField nicknameField;
	private PasswordField passwordField;
	private Button loginButton;
	private Button registerButton;
	private double fixedX;
	private double fixedY;

	public AuthenticationView(Client client) {
		this.client = client;
	}

	public void start(Stage primaryStage) {
		stage = primaryStage;
		client.addObserver(this);

		stage.initStyle(StageStyle.UTILITY);
		stage.setTitle("Thearchis®");
		stage.setResizable(false);

		Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
		double width = Math.max(420.0, screenBounds.getWidth() / 3.2);
		double height = Math.max(320.0, screenBounds.getHeight() / 2.8);

		VBox headerBox = new VBox(6);
		headerBox.setAlignment(Pos.CENTER);
		URL logoUrl = getClass().getResource(LOGO_PATH);
		if (logoUrl != null) {
			ImageView logoView = new ImageView(new Image(logoUrl.toExternalForm()));
			logoView.setFitWidth(220);
			logoView.setPreserveRatio(true);
			logoView.setSmooth(true);
			logoView.getStyleClass().add("auth-logo");
			headerBox.getChildren().add(logoView);
		} else {
			Label titleLabel = new Label("THEARCHIS®");
			titleLabel.getStyleClass().add("auth-title");
			headerBox.getChildren().add(titleLabel);
		}

		Label subtitleLabel = new Label("Accedi o crea un nuovo account");
		subtitleLabel.getStyleClass().add("auth-subtitle");
		headerBox.getChildren().add(subtitleLabel);

		nicknameField = new TextField();
		nicknameField.setPromptText("Nickname");
		nicknameField.setMaxWidth(260);
		nicknameField.setPrefHeight(38);
		nicknameField.getStyleClass().add("auth-field");

		passwordField = new PasswordField();
		passwordField.setPromptText("Password");
		passwordField.setMaxWidth(260);
		passwordField.setPrefHeight(38);
		passwordField.getStyleClass().add("auth-field");
		passwordField.setOnAction(event -> loginButton.fire());

		loginButton = new Button("Login");
		loginButton.setPrefWidth(120);
		loginButton.setDefaultButton(true);
		loginButton.getStyleClass().add("btn-primary");

		registerButton = new Button("Registrati");
		registerButton.setPrefWidth(120);
		registerButton.getStyleClass().add("btn-secondary");

		loginButton.setOnAction(event -> {
			String nickname = nicknameField.getText();
			String password = passwordField.getText();
			if (nickname == null || nickname.isBlank() || password == null || password.isBlank()) {
				showErrorDialog("Inserisci nickname e password.");
				return;
			}
			client.sendLoginRequest(nickname, password);
		});

		registerButton.setOnAction(event -> {
			String nickname = nicknameField.getText();
			String password = passwordField.getText();
			if (nickname == null || nickname.isBlank() || password == null || password.isBlank()) {
				showErrorDialog("Inserisci nickname e password.");
				return;
			}
			client.sendRegisterRequest(nickname, password);
		});

		HBox buttonsBox = new HBox(20, loginButton, registerButton);
		buttonsBox.setAlignment(Pos.CENTER);
		VBox.setMargin(buttonsBox, new Insets(8, 0, 0, 0));

		VBox centerBox = new VBox(14, nicknameField, passwordField, buttonsBox);
		centerBox.setAlignment(Pos.CENTER);

		BorderPane root = new BorderPane();
		root.getStyleClass().add("auth-root");
		root.setPadding(new Insets(28));
		root.setTop(headerBox);
		BorderPane.setAlignment(headerBox, Pos.CENTER);
		root.setCenter(centerBox);

		Scene scene = new Scene(root, width, height);
		URL cssUrl = getClass().getResource(CSS_PATH);
		if (cssUrl != null) {
			scene.getStylesheets().add(cssUrl.toExternalForm());
		}
		stage.setScene(scene);

		fixedX = screenBounds.getMinX() + (screenBounds.getWidth() - width) / 2.0;
		fixedY = screenBounds.getMinY() + (screenBounds.getHeight() - height) / 2.0;
		stage.setX(fixedX);
		stage.setY(fixedY);

		stage.xProperty().addListener((obs, oldVal, newVal) -> {
			if (newVal.doubleValue() != fixedX) {
				stage.setX(fixedX);
			}
		});

		stage.yProperty().addListener((obs, oldVal, newVal) -> {
			if (newVal.doubleValue() != fixedY) {
				stage.setY(fixedY);
			}
		});

		stage.setOnCloseRequest(event -> {
			client.removeObserver(this);
			client.serverDisconnection();
			Platform.exit();
		});

		stage.show();
	}

	public void showErrorDialog(String message) {
		Platform.runLater(() -> {
			ButtonType okButton = new ButtonType("Ok");
			Alert alert = new Alert(AlertType.ERROR, message, okButton);
			alert.setTitle("Errore");
			alert.setHeaderText(null);
			alert.initOwner(stage);
			alert.showAndWait();
		});
	}

	public void showSuccessDialog(String message) {
		Platform.runLater(() -> {
			ButtonType okButton = new ButtonType("Ok");
			Alert alert = new Alert(AlertType.INFORMATION, message, okButton);
			alert.setTitle("Successo");
			alert.setHeaderText(null);
			alert.initOwner(stage);
			alert.showAndWait();
		});
	}

	@Override
	public void onServerResponse(OperationResult<?> result) {
		switch (result.getStatus()) {
		case REGISTER_OK -> showSuccessDialog("Account creato con successo.");
		case NICKNAME_ALREADY_EXISTS -> showErrorDialog("Nickname già esistente.");
		case LOGIN_OK -> {
			client.removeObserver(this);
			showSuccessDialog("Login effettuato con successo.");
		}
		case INVALID_CREDENTIALS -> showErrorDialog("Credenziali non valide.");
		case ALREADY_LOGGED_IN -> showErrorDialog("Utente già loggato.");
		case BAD_REQUEST -> showErrorDialog("Richiesta non valida.");
		case DB_ERROR -> showErrorDialog("Errore del server.");
		default -> {
		}
		}
	}

	/*
	 * Getter & Setter
	 */
	public String getNickname() {
		return nicknameField.getText();
	}

	public String getPassword() {
		return passwordField.getText();
	}

	public Button getLoginButton() {
		return loginButton;
	}

	public Button getRegisterButton() {
		return registerButton;
	}

	public Stage getStage() {
		return stage;
	}

}