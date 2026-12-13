package thearchis.client.gui.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.geometry.Rectangle2D;
import javafx.scene.Node;
import javafx.scene.control.Label;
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
		assertNotNull(stage, "Stage should not be null after setUp");
		assertNotNull(helper, "ViewStageHelper should not be null after setUp");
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
	void testBuildHeaderBoxCreatesCenteredHeaderWithLogoOrFallbackTitle() throws Exception {
		AtomicReference<Pos> alignmentRef = new AtomicReference<>();
		AtomicReference<Boolean> hasContentRef = new AtomicReference<>(false);
		AtomicReference<Boolean> validNodeTypeRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			VBox header = helper.buildHeaderBox(8.0, 300.0, 32.0);
			alignmentRef.set(header.getAlignment());
			hasContentRef.set(!header.getChildren().isEmpty());
			if (!header.getChildren().isEmpty()) {
				Node child = header.getChildren().get(0);
				if (child instanceof ImageView imgView) {
					validNodeTypeRef.set(imgView.getStyleClass().contains("auth-logo"));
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
	void testApplyBackgroundWithExistingResourceSetsBackground() throws Exception {
		AtomicReference<BorderPane> rootRef = new AtomicReference<>();
		boolean resourcePresent = ViewStageHelper.class.getResource("/images/mainMenuBackground.jpg") != null;

		runOnFxThread(() -> {
			BorderPane root = new BorderPane();
			helper.applyBackground(root, "/images/mainMenuBackground.jpg");
			rootRef.set(root);
		});

		if (resourcePresent) {
			assertNotNull(rootRef.get().getBackground());
		} else {
			assertNull(rootRef.get().getBackground());
		}
	}

	@Test
	void testApplyBackgroundWithMissingResourceLeavesBackgroundNull() throws Exception {
		AtomicReference<BorderPane> rootRef = new AtomicReference<>();

		runOnFxThread(() -> {
			BorderPane root = new BorderPane();
			helper.applyBackground(root, "/images/non_existent_background_xyz.jpg");
			rootRef.set(root);
		});

		assertNull(rootRef.get().getBackground());
	}

	@Test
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