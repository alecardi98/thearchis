package thearchis.client.gui.helpers;

import java.net.URL;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.control.TextInputControl;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class ViewStageHelper {

	private static final String CSS_PATH = "/css/theme.css";
	private static final String LOGO_PATH = "/images/game/logo";
	private static final String PRIMARY_BUTTON_BG_PATH = "/images/game/buttons/btn-primary";
	private static final String SECONDARY_BUTTON_BG_PATH = "/images/game/buttons/btn-secondary";
	private static final String DANGER_BUTTON_BG_PATH = "/images/game/buttons/btn-danger";
	private static final String TEXT_FIELD_BG_PATH = "/images/game/fields/text-field";
	private static final String[] IMAGE_EXTENSIONS = { ".png", ".jpg", ".jpeg", ".PNG", ".JPG", ".JPEG" };

	private final Stage stage;

	private final ChangeListener<Number> xListener;
	private final ChangeListener<Number> yListener;
	private double fixedX;
	private double fixedY;
	private boolean positionLocked;
	private boolean listenersRegistered;

	public ViewStageHelper(Stage stage) {
		this.stage = stage;
		this.xListener = (obs, oldVal, newVal) -> {
			if (positionLocked && newVal.doubleValue() != fixedX) {
				stage.setX(fixedX);
			}
		};
		this.yListener = (obs, oldVal, newVal) -> {
			if (positionLocked && newVal.doubleValue() != fixedY) {
				stage.setY(fixedY);
			}
		};
		ensureListenersRegistered();
	}

	public void ensureListenersRegistered() {
		if (!listenersRegistered) {
			stage.xProperty().addListener(xListener);
			stage.yProperty().addListener(yListener);
			listenersRegistered = true;
		}
	}

	public Rectangle2D prepareStage(boolean initDecoratedStyle) {
		positionLocked = false;
		if (initDecoratedStyle && !stage.isShowing()) {
			stage.initStyle(StageStyle.DECORATED);
		}
		stage.setTitle("Thearchis®");
		stage.setResizable(false);
		Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
		return screenBounds;
	}

	public BorderPane createRootPane(String backgroundPath, double width, double height) {
		double rootPaddingV = Math.max(10.0, height * 0.015);
		double rootPaddingH = Math.max(20.0, width * 0.035);
		BorderPane root = new BorderPane();
		root.getStyleClass().add("auth-root");
		root.setPadding(new Insets(rootPaddingV, rootPaddingH, rootPaddingV, rootPaddingH));
		applyBackground(root, backgroundPath);
		return root;
	}

	public Label createSubtitleLabel(String text, double minDim) {
		Label subtitleLabel = new Label(text);
		double subtitleFontSize = Math.max(13.0, minDim * 0.02);
		subtitleLabel.setStyle("-fx-font-size: " + subtitleFontSize + "px;");
		subtitleLabel.getStyleClass().add("auth-subtitle");
		return subtitleLabel;
	}

	public TextField createTextField(String promptText, String styleClass, double width, double height,
			double fontSize) {
		TextField field = new TextField();
		configureTextInput(field, promptText, styleClass, width, height, fontSize);
		return field;
	}

	public PasswordField createPasswordField(String promptText, String styleClass, double width, double height,
			double fontSize) {
		PasswordField field = new PasswordField();
		configureTextInput(field, promptText, styleClass, width, height, fontSize);
		return field;
	}

	public void showSceneAndLockPosition(BorderPane root, Rectangle2D screenBounds, double width, double height) {
		Scene scene = new Scene(root, width, height);
		URL cssUrl = getClass().getResource(CSS_PATH);
		if (cssUrl != null) {
			scene.getStylesheets().add(cssUrl.toExternalForm());
		}
		stage.setScene(scene);
		stage.show();

		Platform.runLater(() -> {
			double leftBorder = scene.getX();

			stage.setWidth(width + leftBorder * 2.0);
			stage.setHeight(height + leftBorder);

			fixedX = screenBounds.getMinX() - leftBorder;
			fixedY = screenBounds.getMinY();
			stage.setX(fixedX);
			stage.setY(fixedY);
			positionLocked = true;
		});
	}

	public VBox buildHeaderBox(double width, double height) {
		double minDim = Math.min(width, height);
		double headerSpacing = Math.max(2.0, height * 0.004);
		double logoWidth = width * 0.5;
		double titleFontSize = Math.max(24.0, minDim * 0.048);

		VBox headerBox = new VBox(headerSpacing);
		headerBox.setAlignment(Pos.CENTER);
		ImageView logoView = createImageView(LOGO_PATH, logoWidth, true);
		if (logoView.getImage() != null) {
			logoView.getStyleClass().add("auth-logo");
			headerBox.getChildren().add(logoView);
		} else {
			Label titleLabel = new Label("THEARCHIS®");
			titleLabel.setStyle("-fx-font-size: " + titleFontSize + "px;");
			titleLabel.getStyleClass().add("auth-title");
			headerBox.getChildren().add(titleLabel);
		}
		return headerBox;
	}

	public double[] getStageDimensions() {
		double refWidth = 1280.0;
		double refHeight = 720.0;
		if (stage != null && stage.getWidth() > 0.0 && stage.getHeight() > 0.0) {
			refWidth = stage.getWidth();
			refHeight = stage.getHeight();
		} else if (stage != null && stage.getScene() != null && stage.getScene().getWidth() > 0.0
				&& stage.getScene().getHeight() > 0.0) {
			refWidth = stage.getScene().getWidth();
			refHeight = stage.getScene().getHeight();
		}
		return new double[] { refWidth, refHeight };
	}

	public Button createButton(String text, String styleClass, double width, double height, double fontSize) {
		Button button = new Button(text);
		button.setPrefWidth(width);
		button.setPrefHeight(height);

		String resolvedClass = (styleClass != null && !styleClass.isBlank()) ? styleClass.trim() : "btn-secondary";
		button.getStyleClass().add(resolvedClass);

		String imagePath = switch (resolvedClass) {
		case "btn-primary" -> PRIMARY_BUTTON_BG_PATH;
		case "btn-danger" -> DANGER_BUTTON_BG_PATH;
		default -> SECONDARY_BUTTON_BG_PATH;
		};

		StringBuilder style = new StringBuilder("-fx-font-size: ").append(fontSize).append("px;");
		appendBackgroundImageStyle(style, imagePath);

		button.setStyle(style.toString());
		return button;
	}

	private void configureTextInput(TextInputControl field, String promptText, String styleClass, double width,
			double height, double fontSize) {
		if (promptText != null) {
			field.setPromptText(promptText);
		}
		field.setPrefWidth(width);
		field.setMaxWidth(width);
		field.setPrefHeight(height);

		String resolvedClass = (styleClass != null && !styleClass.isBlank()) ? styleClass.trim() : "auth-field";
		field.getStyleClass().add(resolvedClass);

		StringBuilder style = new StringBuilder("-fx-font-size: ").append(fontSize).append("px;");
		appendBackgroundImageStyle(style, TEXT_FIELD_BG_PATH);

		field.setStyle(style.toString());
	}

	private void appendBackgroundImageStyle(StringBuilder style, String resourcePath) {
		URL bgUrl = resolveImageResource(resourcePath);
		if (bgUrl != null) {
			style.append(" -fx-background-image: url('").append(bgUrl.toExternalForm()).append("');")
					.append(" -fx-background-size: 100% 100%;").append(" -fx-background-position: center center;")
					.append(" -fx-background-repeat: no-repeat;");
		}
	}

	public Button createBackNavigationButton(String text, String styleClass, double width, double height) {
		double minDim = Math.min(width, height);
		double buttonWidth = Math.min(width * 0.12, 200.0);
		double buttonHeight = Math.max(34.0, height * 0.045);
		double buttonFontSize = Math.max(12.0, minDim * 0.018);
		Button button = createButton(text, styleClass, buttonWidth, buttonHeight, buttonFontSize);
		return button;
	}

	public ImageView createImageView(String resourcePath, double fitWidth, boolean preserveRatio) {
		ImageView imageView = new ImageView();
		imageView.setFitWidth(fitWidth);
		imageView.setPreserveRatio(preserveRatio);
		imageView.setSmooth(true);
		URL url = resolveImageResource(resourcePath);
		if (url != null) {
			Image image = new Image(url.toExternalForm());
			if (!image.isError()) {
				imageView.setImage(image);
			}
		}
		return imageView;
	}

	public void applyBackground(BorderPane root, String backgroundPath) {
		URL bgUrl = resolveImageResource(backgroundPath);
		if (bgUrl != null) {
			String existingStyle = root.getStyle();
			StringBuilder style = new StringBuilder();
			if (existingStyle != null && !existingStyle.isBlank()) {
				style.append(existingStyle).append(" ");
			}
			style.append("-fx-background-image: url('").append(bgUrl.toExternalForm()).append("');")
					.append(" -fx-background-size: cover;").append(" -fx-background-position: center center;")
					.append(" -fx-background-repeat: no-repeat;");
			root.setStyle(style.toString());
		}
	}

	public URL resolveImageResource(String resourcePath) {
		URL resolvedUrl = null;
		if (resourcePath != null && !resourcePath.isBlank()) {
			String normalizedPath = resourcePath.startsWith("/") ? resourcePath : "/" + resourcePath;
			for (String ext : IMAGE_EXTENSIONS) {
				URL candidateUrl = findResourceUrl(normalizedPath + ext);
				if (candidateUrl != null) {
					resolvedUrl = candidateUrl;
					break;
				}
			}
		}
		return resolvedUrl;
	}

	private URL findResourceUrl(String normalizedPath) {
		URL url = ViewStageHelper.class.getResource(normalizedPath);
		if (url == null) {
			ClassLoader contextLoader = Thread.currentThread().getContextClassLoader();
			if (contextLoader != null) {
				url = contextLoader.getResource(normalizedPath.substring(1));
			}
		}
		return url;
	}

	public void configureAlert(Alert alert) {
		if (alert != null) {
			if (stage != null) {
				alert.initOwner(stage);
				if (stage.getScene() != null) {
					alert.getDialogPane().getStylesheets().addAll(stage.getScene().getStylesheets());
				}
			}
			alert.getDialogPane().getStyleClass().add("auth-root");
			alert.setOnShown(event -> {
				if (stage != null && stage.getWidth() > 0.0 && stage.getHeight() > 0.0) {
					double centerX = stage.getX() + (stage.getWidth() - alert.getWidth()) / 2.0;
					double centerY = stage.getY() + (stage.getHeight() - alert.getHeight()) / 2.0;
					alert.setX(centerX);
					alert.setY(centerY);
				}
			});
		}
	}

	public void showErrorDialog(String message) {
		showDialog(AlertType.ERROR, "Errore", message);
	}

	public void showSuccessDialog(String message) {
		showDialog(AlertType.INFORMATION, "Successo", message);
	}

	private void showDialog(AlertType alertType, String title, String message) {
		Platform.runLater(() -> {
			ButtonType okButton = new ButtonType("Ok");
			Alert alert = new Alert(alertType, message, okButton);
			alert.setTitle(title);
			alert.setHeaderText(null);
			configureAlert(alert);
			alert.showAndWait();
		});
	}

}