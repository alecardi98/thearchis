package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;

@ExtendWith(MockitoExtension.class)
class MainMenuViewTest {

	@Mock
	private Client client;

	private Stage stage;
	private MainMenuView view;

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
		AtomicReference<MainMenuView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage s = new Stage();
			ViewStageHelper helper = new ViewStageHelper(s);
			MainMenuView v = new MainMenuView(client, helper);
			v.start();
			stageRef.set(s);
			viewRef.set(v);
		});

		stage = stageRef.get();
		view = viewRef.get();
		assertNotNull(stage, "Stage should not be null after setUp");
		assertNotNull(view, "MainMenuView should not be null after setUp");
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
	void testStartInitializesStageAndButtons() throws Exception {
		AtomicReference<String> titleRef = new AtomicReference<>();
		AtomicReference<Boolean> showingRef = new AtomicReference<>();
		AtomicReference<Button> findMatchBtnRef = new AtomicReference<>();
		AtomicReference<Button> collectionBtnRef = new AtomicReference<>();
		AtomicReference<Button> decksBtnRef = new AtomicReference<>();
		AtomicReference<Button> shopBtnRef = new AtomicReference<>();
		AtomicReference<Button> logoutBtnRef = new AtomicReference<>();

		runOnFxThread(() -> {
			titleRef.set(stage.getTitle());
			showingRef.set(stage.isShowing());
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn) {
					if ("Cerca Partita".equals(btn.getText())) {
						findMatchBtnRef.set(btn);
					} else if ("Collezione".equals(btn.getText())) {
						collectionBtnRef.set(btn);
					} else if ("Mazzi".equals(btn.getText())) {
						decksBtnRef.set(btn);
					} else if ("Shop".equals(btn.getText())) {
						shopBtnRef.set(btn);
					} else if ("Logout".equals(btn.getText())) {
						logoutBtnRef.set(btn);
					}
				}
			}
		});

		assertEquals("Thearchis®", titleRef.get());
		assertTrue(showingRef.get());
		assertNotNull(findMatchBtnRef.get());
		assertNotNull(collectionBtnRef.get());
		assertNotNull(decksBtnRef.get());
		assertNotNull(shopBtnRef.get());
		assertNotNull(logoutBtnRef.get());
	}

	@Test
	void testCollectionButtonSendsRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Collezione".equals(btn.getText())) {
					btn.fire();
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendCollectionRequest();
	}

	@Test
	void testLogoutButtonSendsBackNavigationRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Logout".equals(btn.getText())) {
					btn.fire();
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendBackNavigationRequest();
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
	void testStartConfiguresSubtitleAndRootBackground() throws Exception {
		AtomicReference<Boolean> subtitleFoundRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasRootStyleClassRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasBackgroundRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			hasRootStyleClassRef.set(root.getStyleClass().contains("auth-root"));
			if (root instanceof javafx.scene.layout.Region region) {
				hasBackgroundRef.set(region.getBackground() != null);
			}
			for (Node node : root.lookupAll(".label")) {
				if (node instanceof Label label && "Menu Principale".equals(label.getText())) {
					subtitleFoundRef.set(true);
					break;
				}
			}
		});

		assertTrue(hasRootStyleClassRef.get());
		assertTrue(hasBackgroundRef.get());
		assertTrue(subtitleFoundRef.get());
	}

	@Test
	void testMenuButtonsStyleClassesAndDimensions() throws Exception {
		AtomicReference<Boolean> primaryFoundRef = new AtomicReference<>(false);
		AtomicReference<Boolean> secondaryCountValidRef = new AtomicReference<>(false);
		AtomicReference<Boolean> positiveDimensionsRef = new AtomicReference<>(true);

		runOnFxThread(() -> {
			int secondaryCount = 0;
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn) {
					String text = btn.getText();
					if ("Cerca Partita".equals(text) || "Collezione".equals(text) || "Mazzi".equals(text)
							|| "Shop".equals(text)) {
						if (btn.getPrefWidth() <= 0 || btn.getPrefHeight() <= 0) {
							positiveDimensionsRef.set(false);
						}
						if ("Cerca Partita".equals(text) && btn.getStyleClass().contains("btn-primary")) {
							primaryFoundRef.set(true);
						}
						if (("Collezione".equals(text) || "Mazzi".equals(text) || "Shop".equals(text))
								&& btn.getStyleClass().contains("btn-secondary")) {
							secondaryCount++;
						}
					}
				}
			}
			secondaryCountValidRef.set(secondaryCount == 3);
		});

		assertTrue(primaryFoundRef.get());
		assertTrue(secondaryCountValidRef.get());
		assertTrue(positiveDimensionsRef.get());
	}

	@Test
	void testLogoutButtonStyleClass() throws Exception {
		AtomicReference<Boolean> dangerStyleFoundRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Logout".equals(btn.getText())) {
					dangerStyleFoundRef.set(btn.getStyleClass().contains("btn-danger"));
					break;
				}
			}
		});

		assertTrue(dangerStyleFoundRef.get());
	}

	@Test
	void testPositionListenersRestoreCoordinatesAfterRestart() throws Exception {
		AtomicReference<Double> expectedXRef = new AtomicReference<>();
		AtomicReference<Double> expectedYRef = new AtomicReference<>();
		AtomicReference<Double> actualXRef = new AtomicReference<>();
		AtomicReference<Double> actualYRef = new AtomicReference<>();

		runOnFxThread(() -> {
			view.start();
		});
		flushFxThread();

		runOnFxThread(() -> {
			expectedXRef.set(stage.getX());
			expectedYRef.set(stage.getY());
			stage.setX(expectedXRef.get() + 150.0);
			stage.setY(expectedYRef.get() + 90.0);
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
	void testLogoutContainerAlignedCenterRight() throws Exception {
		AtomicReference<Boolean> alignedRightRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Logout".equals(btn.getText())) {
					if (btn.getParent() instanceof javafx.scene.layout.HBox bottomBox) {
						alignedRightRef.set(javafx.geometry.Pos.CENTER_RIGHT.equals(bottomBox.getAlignment()));
					}
					break;
				}
			}
		});

		assertTrue(alignedRightRef.get());
	}

	@Test
	void testStartDoesNotAlterExistingStageStyle() throws Exception {
		AtomicReference<Stage> undecoratedStageRef = new AtomicReference<>();
		AtomicReference<javafx.stage.StageStyle> styleBeforeRef = new AtomicReference<>();
		AtomicReference<javafx.stage.StageStyle> styleAfterRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage undecorated = new Stage(javafx.stage.StageStyle.UNDECORATED);
			styleBeforeRef.set(undecorated.getStyle());
			ViewStageHelper helper = new ViewStageHelper(undecorated);
			MainMenuView menu = new MainMenuView(client, helper);
			menu.start();
			styleAfterRef.set(undecorated.getStyle());
			undecoratedStageRef.set(undecorated);
		});
		flushFxThread();

		assertNotNull(undecoratedStageRef.get());
		assertEquals(styleBeforeRef.get(), styleAfterRef.get());
	}

	@Test
	void testUnwiredMenuButtonsDoNotThrowOrCallClient() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn) {
					String text = btn.getText();
					if ("Cerca Partita".equals(text) || "Mazzi".equals(text)) {
						btn.fire();
					}
				}
			}
		});
		flushFxThread();

		verifyNoInteractions(client);
	}

	@Test
	void testShopButtonSendsShopRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Shop".equals(btn.getText())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendShopRequest();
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