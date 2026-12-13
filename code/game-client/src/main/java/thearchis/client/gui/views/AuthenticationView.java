package thearchis.client.gui.views;

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;

public class AuthenticationView {

	private static final String BACKGROUND_PATH = "/images/authenticationBackground.jpg";

	private final Client client;
	private final Stage stage;
	private final ViewStageHelper stageHelper;

	private TextField nicknameField;
	private PasswordField passwordField;
	private Button loginButton;
	private Button registerButton;

	public AuthenticationView(Stage stage, Client client, ViewStageHelper stageHelper) {
		this.stage = stage;
		this.client = client;
		this.stageHelper = stageHelper;
	}

	public void start() {
		Rectangle2D screenBounds = stageHelper.prepareStage(true);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

		double headerSpacing = Math.max(2.0, height * 0.004);
		double logoWidth = width * 0.5;
		double titleFontSize = Math.max(24.0, minDim * 0.048);
		double subtitleFontSize = Math.max(13.0, minDim * 0.02);
		double fieldWidth = Math.min(width * 0.26, 420.0);
		double fieldHeight = Math.max(34.0, height * 0.045);
		double fieldFontSize = Math.max(12.0, minDim * 0.017);
		double buttonWidth = Math.min(width * 0.12, 200.0);
		double buttonHeight = Math.max(36.0, height * 0.048);
		double buttonFontSize = Math.max(12.0, minDim * 0.018);
		double buttonSpacing = Math.max(12.0, width * 0.015);
		double buttonTopMargin = Math.max(4.0, height * 0.008);
		double centerSpacing = Math.max(8.0, height * 0.014);
		double rootPaddingV = Math.max(10.0, height * 0.015);
		double rootPaddingH = Math.max(20.0, width * 0.035);
		String fontStyle = "-fx-font-size: " + fieldFontSize + "px;";
		String buttonFontStyle = "-fx-font-size: " + buttonFontSize + "px;";

		VBox headerBox = stageHelper.buildHeaderBox(headerSpacing, logoWidth, titleFontSize);

		Label subtitleLabel = new Label("Accedi o crea un nuovo account");
		subtitleLabel.setStyle("-fx-font-size: " + subtitleFontSize + "px;");
		subtitleLabel.getStyleClass().add("auth-subtitle");

		nicknameField = new TextField();
		nicknameField.setPromptText("Nickname");
		nicknameField.setPrefWidth(fieldWidth);
		nicknameField.setMaxWidth(fieldWidth);
		nicknameField.setPrefHeight(fieldHeight);
		nicknameField.setStyle(fontStyle);
		nicknameField.getStyleClass().add("auth-field");

		passwordField = new PasswordField();
		passwordField.setPromptText("Password");
		passwordField.setPrefWidth(fieldWidth);
		passwordField.setMaxWidth(fieldWidth);
		passwordField.setPrefHeight(fieldHeight);
		passwordField.setStyle(fontStyle);
		passwordField.getStyleClass().add("auth-field");
		passwordField.setOnAction(event -> loginButton.fire());

		loginButton = new Button("Login");
		loginButton.setPrefWidth(buttonWidth);
		loginButton.setPrefHeight(buttonHeight);
		loginButton.setStyle(buttonFontStyle);
		loginButton.setDefaultButton(true);
		loginButton.getStyleClass().add("btn-primary");

		registerButton = new Button("Registrati");
		registerButton.setPrefWidth(buttonWidth);
		registerButton.setPrefHeight(buttonHeight);
		registerButton.setStyle(buttonFontStyle);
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

		HBox buttonsBox = new HBox(buttonSpacing, loginButton, registerButton);
		buttonsBox.setAlignment(Pos.CENTER);
		VBox.setMargin(buttonsBox, new Insets(buttonTopMargin, 0, 0, 0));

		VBox centerBox = new VBox(centerSpacing, subtitleLabel, nicknameField, passwordField, buttonsBox);
		centerBox.setAlignment(Pos.TOP_CENTER);
		BorderPane.setMargin(centerBox, new Insets(-(height * 0.04), 0, 0, 0));

		BorderPane root = new BorderPane();
		root.getStyleClass().add("auth-root");
		root.setPadding(new Insets(rootPaddingV, rootPaddingH, rootPaddingV, rootPaddingH));
		stageHelper.applyBackground(root, BACKGROUND_PATH);
		root.setTop(headerBox);
		BorderPane.setAlignment(headerBox, Pos.CENTER);
		root.setCenter(centerBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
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

}