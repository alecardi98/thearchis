package thearchis.client.gui.helpers;

import java.net.URL;

import javafx.application.Platform;
import javafx.beans.value.ChangeListener;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

public class ViewStageHelper {

	private static final String CSS_PATH = "/css/theme.css";
	private static final String LOGO_PATH = "/images/logo.png";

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
		ensureListenersRegistered();
		if (initDecoratedStyle && !stage.isShowing()) {
			stage.initStyle(StageStyle.DECORATED);
		}
		stage.setTitle("Thearchis®");
		stage.setResizable(false);
		Rectangle2D screenBounds = Screen.getPrimary().getVisualBounds();
		return screenBounds;
	}

	public VBox buildHeaderBox(double headerSpacing, double logoWidth, double titleFontSize) {
		VBox headerBox = new VBox(headerSpacing);
		headerBox.setAlignment(Pos.CENTER);
		URL logoUrl = getClass().getResource(LOGO_PATH);
		if (logoUrl != null) {
			ImageView logoView = new ImageView(new Image(logoUrl.toExternalForm()));
			logoView.setFitWidth(logoWidth);
			logoView.setPreserveRatio(true);
			logoView.setSmooth(true);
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

	public void applyBackground(BorderPane root, String backgroundPath) {
		URL bgUrl = getClass().getResource(backgroundPath);
		if (bgUrl != null) {
			Image bgImage = new Image(bgUrl.toExternalForm());
			BackgroundSize bgSize = new BackgroundSize(100, 100, true, true, false, true);
			BackgroundImage backgroundImage = new BackgroundImage(bgImage, BackgroundRepeat.NO_REPEAT,
					BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER, bgSize);
			Background background = new Background(backgroundImage);
			root.setBackground(background);
		}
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

}