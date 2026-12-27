package thearchis.client.gui.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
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

import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Alert;
import javafx.scene.control.Alert.AlertType;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.image.ImageView;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;

class ViewStageHelperTest {

	private Stage stage;
	private ViewStageHelper helper;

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
		AtomicReference<ViewStageHelper> helperRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage s = new Stage();
			ViewStageHelper h = new ViewStageHelper(s);
			stageRef.set(s);
			helperRef.set(h);
		});

		stage = stageRef.get();
		helper = helperRef.get();
		assertNotNull(stage);
		assertNotNull(helper);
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
	@DisplayName("prepareStage: imposta titolo, non ridimensionabilità e restituisce i limiti schermo")
	void testPrepareStageSetsTitleResizableAndReturnsBounds() throws Exception {
		AtomicReference<Rectangle2D> boundsRef = new AtomicReference<>();
		AtomicReference<String> titleRef = new AtomicReference<>();
		AtomicReference<Boolean> resizableRef = new AtomicReference<>();

		runOnFxThread(() -> {
			boundsRef.set(helper.prepareStage(false));
			titleRef.set(stage.getTitle());
			resizableRef.set(stage.isResizable());
		});

		assertNotNull(boundsRef.get());
		assertTrue(boundsRef.get().getWidth() > 0);
		assertTrue(boundsRef.get().getHeight() > 0);
		assertEquals("Thearchis®", titleRef.get());
		assertFalse(resizableRef.get());
	}

	@Test
	@DisplayName("prepareStage: applica lo stile DECORATED prima della visualizzazione")
	void testPrepareStageWithDecoratedStyleBeforeShowing() throws Exception {
		AtomicReference<StageStyle> styleRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage freshStage = new Stage();
			ViewStageHelper freshHelper = new ViewStageHelper(freshStage);
			freshHelper.prepareStage(true);
			styleRef.set(freshStage.getStyle());
		});

		assertEquals(StageStyle.DECORATED, styleRef.get());
	}

	@Test
	@DisplayName("prepareStage: non solleva errori con stile DECORATED su stage già visibile")
	void testPrepareStageWithDecoratedStyleWhenAlreadyShowingDoesNotThrow() throws Exception {
		AtomicReference<Boolean> showingRef = new AtomicReference<>();

		runOnFxThread(() -> {
			stage.show();
			helper.prepareStage(true);
			showingRef.set(stage.isShowing());
		});

		assertTrue(showingRef.get());
	}

	@Test
	@DisplayName("createRootPane: imposta classe CSS, padding e sfondo risolto")
	void testCreateRootPaneSetsStyleClassPaddingAndBackground() throws Exception {
		AtomicReference<BorderPane> rootRef = new AtomicReference<>();
		String bgPath = "/images/game/backgrounds/mainMenuBackground";
		URL resolved = helper.resolveImageResource(bgPath);

		runOnFxThread(() -> {
			BorderPane root = helper.createRootPane(bgPath, 1000.0, 800.0);
			rootRef.set(root);
		});

		BorderPane root = rootRef.get();
		assertNotNull(root);
		assertTrue(root.getStyleClass().contains("auth-root"));
		assertEquals(new Insets(12.0, 35.0, 12.0, 35.0), root.getPadding());
		if (resolved != null) {
			assertTrue(root.getStyleClass().contains("root-background"));
			assertTrue(root.getStyle().contains("-fx-background-image: url('" + resolved.toExternalForm() + "');"));
		}
	}

	@Test
	@DisplayName("createSubtitleLabel: configura testo, dimensione font e classe CSS")
	void testCreateSubtitleLabelConfiguresTextFontSizeAndStyleClass() throws Exception {
		AtomicReference<Label> labelRef = new AtomicReference<>();

		runOnFxThread(() -> labelRef.set(helper.createSubtitleLabel("Menu Principale", 13)));

		Label label = labelRef.get();
		assertEquals("Menu Principale", label.getText());
		assertEquals("-fx-font-size: 13.0px;", label.getStyle());
		assertTrue(label.getStyleClass().contains("auth-subtitle"));
	}

	@Test
	@DisplayName("createTextField e createPasswordField: configurano dimensioni, prompt e stili")
	void testCreateTextFieldAndPasswordFieldConfigureDimensionsAndStyle() throws Exception {
		AtomicReference<TextField> textFieldRef = new AtomicReference<>();
		AtomicReference<PasswordField> passFieldRef = new AtomicReference<>();

		runOnFxThread(() -> {
			textFieldRef.set(helper.createTextField("Nickname", null, 250.0, 40.0, 14.0));
			passFieldRef.set(helper.createPasswordField("Password", "custom-pass", 260.0, 42.0, 15.0));
		});

		TextField tf = textFieldRef.get();
		assertEquals("Nickname", tf.getPromptText());
		assertEquals(250.0, tf.getPrefWidth());
		assertEquals(250.0, tf.getMaxWidth());
		assertEquals(40.0, tf.getPrefHeight());
		assertTrue(tf.getStyleClass().contains("auth-field"));
		assertTrue(tf.getStyle().startsWith("-fx-font-size: 14.0px;"));

		PasswordField pf = passFieldRef.get();
		assertEquals("Password", pf.getPromptText());
		assertEquals(260.0, pf.getPrefWidth());
		assertEquals(260.0, pf.getMaxWidth());
		assertEquals(42.0, pf.getPrefHeight());
		assertTrue(pf.getStyleClass().contains("custom-pass"));
		assertTrue(pf.getStyle().startsWith("-fx-font-size: 15.0px;"));
	}

	@Test
	@DisplayName("buildHeaderBox: crea intestazione centrata con logo o titolo di fallback")
	void testBuildHeaderBoxCreatesCenteredHeaderWithLogoOrFallbackTitle() throws Exception {
		AtomicReference<Pos> alignmentRef = new AtomicReference<>();
		AtomicReference<Boolean> hasContentRef = new AtomicReference<>(false);
		AtomicReference<Boolean> validNodeTypeRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			VBox header = helper.buildHeaderBox(1280.0, 720.0);
			alignmentRef.set(header.getAlignment());
			hasContentRef.set(!header.getChildren().isEmpty());
			if (!header.getChildren().isEmpty()) {
				Node child = header.getChildren().get(0);
				if (child instanceof ImageView imgView) {
					validNodeTypeRef
							.set(imgView.getStyleClass().contains("auth-logo") && imgView.getFitWidth() == 640.0);
				} else if (child instanceof Label label) {
					validNodeTypeRef
							.set("THEARCHIS®".equals(label.getText()) && label.getStyleClass().contains("auth-title"));
				}
			}
		});

		assertEquals(Pos.CENTER, alignmentRef.get());
		assertTrue(hasContentRef.get());
		assertTrue(validNodeTypeRef.get());
	}

	@Test
	@DisplayName("getStageDimensions: rispetta la priorità fallback, Scene e Stage")
	void testGetStageDimensionsReturnsFallbackThenSceneThenStageDimensions() throws Exception {
		AtomicReference<double[]> unshownDims = new AtomicReference<>();
		AtomicReference<double[]> sceneDims = new AtomicReference<>();
		AtomicReference<double[]> shownDims = new AtomicReference<>();

		runOnFxThread(() -> {
			unshownDims.set(helper.getStageDimensions());

			stage.setScene(new Scene(new BorderPane(), 1024.0, 600.0));
			sceneDims.set(helper.getStageDimensions());

			stage.setWidth(1100.0);
			stage.setHeight(650.0);
			shownDims.set(helper.getStageDimensions());
		});

		assertEquals(1280.0, unshownDims.get()[0]);
		assertEquals(720.0, unshownDims.get()[1]);

		assertEquals(1024.0, sceneDims.get()[0]);
		assertEquals(600.0, sceneDims.get()[1]);

		assertEquals(1100.0, shownDims.get()[0]);
		assertEquals(650.0, shownDims.get()[1]);
	}

	@Test
	@DisplayName("createButton: applica gli stili richiesti e il fallback predefinito")
	void testCreateButtonHandlesStylesAndDefaultFallback() throws Exception {
		AtomicReference<Button> primaryRef = new AtomicReference<>();
		AtomicReference<Button> dangerRef = new AtomicReference<>();
		AtomicReference<Button> fallbackRef = new AtomicReference<>();

		runOnFxThread(() -> {
			primaryRef.set(helper.createButton("Login", "btn-primary", 150.0, 40.0, 14.0));
			dangerRef.set(helper.createButton("Logout", "btn-danger", 140.0, 38.0, 13.0));
			fallbackRef.set(helper.createButton("Altro", "   ", 130.0, 36.0, 12.0));
		});

		Button primary = primaryRef.get();
		assertEquals("Login", primary.getText());
		assertEquals(150.0, primary.getPrefWidth());
		assertEquals(40.0, primary.getPrefHeight());
		assertTrue(primary.getStyleClass().contains("btn-primary"));
		assertTrue(primary.getStyle().startsWith("-fx-font-size: 14.0px;"));

		Button danger = dangerRef.get();
		assertTrue(danger.getStyleClass().contains("btn-danger"));

		Button fallback = fallbackRef.get();
		assertTrue(fallback.getStyleClass().contains("btn-secondary"));
	}

	@Test
	@DisplayName("createBackNavigationButton: applica i limiti dimensionali responsivi")
	void testCreateBackNavigationButtonAppliesResponsiveCaps() throws Exception {
		AtomicReference<Button> largeBtnRef = new AtomicReference<>();
		AtomicReference<Button> smallBtnRef = new AtomicReference<>();

		runOnFxThread(() -> {
			largeBtnRef.set(helper.createBackNavigationButton("Indietro", "btn-secondary", 2000.0, 1000.0));
			smallBtnRef.set(helper.createBackNavigationButton("Logout", "btn-danger", 800.0, 600.0));
		});

		Button largeBtn = largeBtnRef.get();
		assertEquals("Indietro", largeBtn.getText());
		assertEquals(200.0, largeBtn.getPrefWidth());
		assertEquals(45.0, largeBtn.getPrefHeight());
		assertTrue(largeBtn.getStyleClass().contains("btn-secondary"));

		Button smallBtn = smallBtnRef.get();
		assertEquals("Logout", smallBtn.getText());
		assertEquals(96.0, smallBtn.getPrefWidth());
		assertEquals(34.0, smallBtn.getPrefHeight());
		assertTrue(smallBtn.getStyleClass().contains("btn-danger"));
	}

	@Test
	@DisplayName("createImageView: configura proprietà e gestisce risorse assenti")
	void testCreateImageViewSetsPropertiesAndHandlesMissingImage() throws Exception {
		AtomicReference<ImageView> missingRef = new AtomicReference<>();

		runOnFxThread(() -> missingRef.set(helper.createImageView("/images/does_not_exist_xyz", 120.0, true)));

		ImageView iv = missingRef.get();
		assertEquals(120.0, iv.getFitWidth());
		assertTrue(iv.isPreserveRatio());
		assertTrue(iv.isSmooth());
		assertNull(iv.getImage());
	}

	@Test
	@DisplayName("applyBackground: applica lo sfondo preservando gli stili esistenti")
	void testApplyBackgroundWithExistingResourcePreservesExistingStyle() throws Exception {
		AtomicReference<BorderPane> rootRef = new AtomicReference<>();
		String bgPath = "/images/game/backgrounds/mainMenuBackground";
		URL resolved = helper.resolveImageResource(bgPath);

		runOnFxThread(() -> {
			BorderPane root = new BorderPane();
			root.setStyle("-fx-border-color: black;");
			helper.applyBackground(root, bgPath);
			rootRef.set(root);
		});

		if (resolved != null) {
			assertTrue(rootRef.get().getStyleClass().contains("root-background"));
			assertTrue(rootRef.get().getStyle().contains("-fx-border-color: black;"));
			assertTrue(rootRef.get().getStyle()
					.contains("-fx-background-image: url('" + resolved.toExternalForm() + "');"));
		} else {
			assertEquals("-fx-border-color: black;", rootRef.get().getStyle());
		}
	}

	@Test
	@DisplayName("applyBackground: lascia invariato lo stile se la risorsa manca")
	void testApplyBackgroundWithMissingResourceLeavesStyleUnchanged() throws Exception {
		AtomicReference<BorderPane> rootRef = new AtomicReference<>();

		runOnFxThread(() -> {
			BorderPane root = new BorderPane();
			helper.applyBackground(root, "/images/non_existent_background_xyz");
			rootRef.set(root);
		});

		assertEquals("", rootRef.get().getStyle());
	}

	@Test
	@DisplayName("resolveImageResource: gestisce percorsi nulli, vuoti, senza slash o inesistenti")
	void testResolveImageResourceHandlesNullBlankWithoutLeadingSlashAndMissingPaths() {
		assertNull(helper.resolveImageResource(null));
		assertNull(helper.resolveImageResource("   "));
		assertNull(helper.resolveImageResource("/images/non_existent_resource_xyz"));
		assertNull(helper.resolveImageResource("images/non_existent_resource_xyz"));
	}

	@Test
	@DisplayName("showSceneAndLockPosition: mostra lo stage e ripristina le coordinate")
	void testShowSceneAndLockPositionShowsStageAndRestoresCoordinates() throws Exception {
		AtomicReference<Double> lockedXRef = new AtomicReference<>();
		AtomicReference<Double> lockedYRef = new AtomicReference<>();
		AtomicReference<Double> afterMoveXRef = new AtomicReference<>();
		AtomicReference<Double> afterMoveYRef = new AtomicReference<>();

		runOnFxThread(() -> {
			BorderPane root = new BorderPane();
			Rectangle2D bounds = helper.prepareStage(true);
			helper.showSceneAndLockPosition(root, bounds, bounds.getWidth(), bounds.getHeight());
		});
		flushFxThread();

		runOnFxThread(() -> {
			lockedXRef.set(stage.getX());
			lockedYRef.set(stage.getY());
			stage.setX(lockedXRef.get() + 200.0);
			stage.setY(lockedYRef.get() + 140.0);
		});
		flushFxThread();

		runOnFxThread(() -> {
			afterMoveXRef.set(stage.getX());
			afterMoveYRef.set(stage.getY());
		});

		assertTrue(stage.isShowing());
		assertNotNull(stage.getScene());
		assertEquals(lockedXRef.get(), afterMoveXRef.get());
		assertEquals(lockedYRef.get(), afterMoveYRef.get());
	}

	@Test
	@DisplayName("ensureListenersRegistered: è idempotente su chiamate ripetute")
	void testEnsureListenersRegisteredIsIdempotentAcrossRepeatedCalls() throws Exception {
		AtomicReference<Double> lockedXRef = new AtomicReference<>();
		AtomicReference<Double> lockedYRef = new AtomicReference<>();
		AtomicReference<Double> afterMoveXRef = new AtomicReference<>();
		AtomicReference<Double> afterMoveYRef = new AtomicReference<>();

		runOnFxThread(() -> {
			BorderPane root = new BorderPane();
			Rectangle2D bounds = helper.prepareStage(true);
			helper.ensureListenersRegistered();
			helper.showSceneAndLockPosition(root, bounds, bounds.getWidth(), bounds.getHeight());
		});
		flushFxThread();

		runOnFxThread(() -> {
			helper.ensureListenersRegistered();
			lockedXRef.set(stage.getX());
			lockedYRef.set(stage.getY());
			stage.setX(lockedXRef.get() + 75.0);
			stage.setY(lockedYRef.get() + 50.0);
		});
		flushFxThread();

		runOnFxThread(() -> {
			afterMoveXRef.set(stage.getX());
			afterMoveYRef.set(stage.getY());
		});

		assertEquals(lockedXRef.get(), afterMoveXRef.get());
		assertEquals(lockedYRef.get(), afterMoveYRef.get());
	}

	@Test
	@DisplayName("configureAlert: imposta owner, fogli di stile, classe CSS e callback onShown")
	void testConfigureAlertSetsOwnerStylesheetsAndStyleClass() throws Exception {
		AtomicReference<Alert> alertRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Scene scene = new Scene(new BorderPane(), 800, 600);
			stage.setScene(scene);
			Alert alert = new Alert(AlertType.INFORMATION);
			helper.configureAlert(alert);
			alertRef.set(alert);
		});

		Alert alert = alertRef.get();
		assertSame(stage, alert.getOwner());
		assertTrue(alert.getDialogPane().getStyleClass().contains("auth-root"));
		assertNotNull(alert.getOnShown());
	}

	@Test
	@DisplayName("showErrorDialog e showSuccessDialog: visualizzano e chiudono i dialoghi")
	void testShowErrorAndSuccessDialogsDisplayAndCanBeClosed() throws Exception {
		assertTrue(triggerAndCloseDialog("Errore", () -> helper.showErrorDialog("Messaggio di errore test")));
		assertTrue(triggerAndCloseDialog("Successo", () -> helper.showSuccessDialog("Messaggio di successo test")));
	}

	private boolean triggerAndCloseDialog(String expectedTitle, Runnable triggerAction) throws Exception {
		AtomicReference<Boolean> dialogFound = new AtomicReference<>(false);
		CountDownLatch closedLatch = new CountDownLatch(1);
		java.util.concurrent.ScheduledExecutorService scheduler = java.util.concurrent.Executors
				.newSingleThreadScheduledExecutor(r -> {
					Thread t = new Thread(r, "dialog-closer");
					t.setDaemon(true);
					return t;
				});

		runOnFxThread(() -> {
			if (stage.getScene() == null) {
				stage.setScene(new Scene(new BorderPane(), 800.0, 600.0));
			}
			if (!stage.isShowing()) {
				stage.show();
			}
		});

		triggerAction.run();

		java.util.concurrent.ScheduledFuture<?> task = scheduler.scheduleAtFixedRate(() -> {
			if (dialogFound.get()) {
				return;
			}
			Platform.runLater(() -> {
				for (Window w : new ArrayList<>(Window.getWindows())) {
					if (w != null && w != stage) {
						if (w instanceof Stage dialogStage && dialogStage.getTitle() != null
								&& !dialogStage.getTitle().isBlank() && !expectedTitle.equals(dialogStage.getTitle())) {
							continue;
						}
						dialogFound.set(true);
						if (w.isShowing()) {
							w.hide();
						}
						closedLatch.countDown();
						return;
					}
				}
			});
		}, 15, 15, TimeUnit.MILLISECONDS);

		try {
			closedLatch.await(3, TimeUnit.SECONDS);
		} finally {
			task.cancel(false);
			scheduler.shutdownNow();
		}

		flushFxThread();
		return dialogFound.get();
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