package thearchis.client.gui.views;

import java.util.function.BiConsumer;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.VBox;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;

public class AuthenticationView {

	private static final String BACKGROUND_PATH = "/images/game/backgrounds/authenticationBackground";

	private final Client client;
	private final ViewStageHelper stageHelper;

	private TextField nicknameField;
	private PasswordField passwordField;
	private Button loginButton;
	private Button registerButton;

	public AuthenticationView(Client client, ViewStageHelper stageHelper) {
		this.client = client;
		this.stageHelper = stageHelper;
	}

	public void start() {
		Rectangle2D screenBounds = stageHelper.prepareStage(true);
		double width = screenBounds.getWidth();
		double height = screenBounds.getHeight();
		double minDim = Math.min(width, height);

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

		VBox headerBox = stageHelper.buildHeaderBox(width, height);

		Label subtitleLabel = stageHelper.createSubtitleLabel("Accedi o crea un nuovo account", subtitleFontSize);

		nicknameField = stageHelper.createTextField("Nickname", "auth-field", fieldWidth, fieldHeight, fieldFontSize);

		passwordField = stageHelper.createPasswordField("Password", "auth-field", fieldWidth, fieldHeight,
				fieldFontSize);
		passwordField.setOnAction(event -> loginButton.fire());

		loginButton = stageHelper.createButton("Login", "btn-primary", buttonWidth, buttonHeight, buttonFontSize);
		loginButton.setDefaultButton(true);

		registerButton = stageHelper.createButton("Registrati", "btn-secondary", buttonWidth, buttonHeight,
				buttonFontSize);

		loginButton.setOnAction(event -> handleAuthSubmit(client::sendLoginRequest));
		registerButton.setOnAction(event -> handleAuthSubmit(client::sendRegisterRequest));

		HBox buttonsBox = new HBox(buttonSpacing, loginButton, registerButton);
		buttonsBox.setAlignment(Pos.CENTER);
		VBox.setMargin(buttonsBox, new Insets(buttonTopMargin, 0, 0, 0));

		VBox centerBox = new VBox(centerSpacing, subtitleLabel, nicknameField, passwordField, buttonsBox);
		centerBox.setAlignment(Pos.TOP_CENTER);
		BorderPane.setMargin(centerBox, new Insets(-(height * 0.04), 0, 0, 0));

		BorderPane root = stageHelper.createRootPane(BACKGROUND_PATH, width, height);
		root.setTop(headerBox);
		BorderPane.setAlignment(headerBox, Pos.CENTER);
		root.setCenter(centerBox);

		stageHelper.showSceneAndLockPosition(root, screenBounds, width, height);
	}

	private void handleAuthSubmit(BiConsumer<String, String> authAction) {
		String nickname = nicknameField.getText();
		String password = passwordField.getText();
		if (nickname == null || nickname.isBlank() || password == null || password.isBlank()) {
			stageHelper.showErrorDialog("Inserisci nickname e password.");
			return;
		}
		authAction.accept(nickname, password);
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