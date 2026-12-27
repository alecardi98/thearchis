package thearchis.client.gui.views;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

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
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.stage.Window;
import javafx.stage.WindowEvent;
import thearchis.client.gui.helpers.ViewStageHelper;
import thearchis.client.handler.Client;

@ExtendWith(MockitoExtension.class)
class MainMenuViewTest {

	@Mock
	private Client client;

	private Stage stage;
	private ViewStageHelper stageHelper;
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
		AtomicReference<ViewStageHelper> helperRef = new AtomicReference<>();
		AtomicReference<MainMenuView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage s = new Stage();
			ViewStageHelper h = new ViewStageHelper(s);
			MainMenuView v = new MainMenuView(client, h);
			v.start();
			stageRef.set(s);
			helperRef.set(h);
			viewRef.set(v);
		});

		stage = stageRef.get();
		stageHelper = helperRef.get();
		view = viewRef.get();
		assertNotNull(stage);
		assertNotNull(stageHelper);
		assertNotNull(view);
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
	@DisplayName("start: inizializza stage e pulsanti del menu principale")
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
					switch (btn.getText()) {
					case "Cerca Partita" -> findMatchBtnRef.set(btn);
					case "Collezione" -> collectionBtnRef.set(btn);
					case "Mazzi" -> decksBtnRef.set(btn);
					case "Shop" -> shopBtnRef.set(btn);
					case "Logout" -> logoutBtnRef.set(btn);
					default -> {
					}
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
	@DisplayName("Collezione: invia richiesta collezione al client")
	void testCollectionButtonSendsCollectionRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Collezione".equals(btn.getText())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendCollectionRequest();
	}

	@Test
	@DisplayName("Mazzi: invia richiesta deck builder al client")
	void testDecksButtonSendsDeckBuilderRequest() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Mazzi".equals(btn.getText())) {
					btn.fire();
					break;
				}
			}
		});
		flushFxThread();

		verify(client, times(1)).sendDeckBuilderRequest();
	}

	@Test
	@DisplayName("Shop: invia richiesta shop al client")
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

	@Test
	@DisplayName("Logout: invia richiesta di navigazione indietro al client")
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
	@DisplayName("Pulsanti non collegati: non sollevano errori né chiamano il client")
	void testUnwiredMenuButtonsDoNotThrowOrCallClient() throws Exception {
		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Cerca Partita".equals(btn.getText())) {
					btn.fire();
				}
			}
		});
		flushFxThread();

		verifyNoInteractions(client);
	}

	@Test
	@DisplayName("start: mantiene lo stage visibile e non ridimensionabile al riavvio")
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
	@DisplayName("Listener posizione: ripristinano le coordinate bloccate")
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
	@DisplayName("start: configura stile e sfondo del pannello radice")
	void testStartConfiguresRootStyle() throws Exception {
		URL resolvedBg = stageHelper.resolveImageResource("/images/game/backgrounds/mainMenuBackground");
		AtomicReference<Boolean> hasRootStyleClassRef = new AtomicReference<>(false);
		AtomicReference<Boolean> hasRootBgClassRef = new AtomicReference<>(false);
		AtomicReference<String> rootStyleRef = new AtomicReference<>();

		runOnFxThread(() -> {
			var root = stage.getScene().getRoot();
			hasRootStyleClassRef.set(root.getStyleClass().contains("auth-root"));
			hasRootBgClassRef.set(root.getStyleClass().contains("root-background"));
			if (root instanceof BorderPane pane) {
				rootStyleRef.set(pane.getStyle());
			}
		});

		assertTrue(hasRootStyleClassRef.get());
		if (resolvedBg != null && rootStyleRef.get() != null) {
			assertTrue(hasRootBgClassRef.get());
			assertTrue(rootStyleRef.get().contains("-fx-background-image:"));
		}
	}

	@Test
	@DisplayName("Pulsanti menu: applicano classi CSS e dimensioni attese")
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
	@DisplayName("Logout: applica classe btn-danger e allineamento a destra")
	void testLogoutButtonStyleClassAndContainerAlignment() throws Exception {
		AtomicReference<Boolean> dangerStyleFoundRef = new AtomicReference<>(false);
		AtomicReference<Boolean> alignedRightRef = new AtomicReference<>(false);

		runOnFxThread(() -> {
			for (Node node : stage.getScene().getRoot().lookupAll(".button")) {
				if (node instanceof Button btn && "Logout".equals(btn.getText())) {
					dangerStyleFoundRef.set(btn.getStyleClass().contains("btn-danger"));
					if (btn.getParent() instanceof HBox bottomBox) {
						alignedRightRef.set(Pos.CENTER_RIGHT.equals(bottomBox.getAlignment()));
					}
					break;
				}
			}
		});

		assertTrue(dangerStyleFoundRef.get());
		assertTrue(alignedRightRef.get());
	}

	@Test
	@DisplayName("start: non altera lo stile preesistente dello stage")
	void testStartDoesNotAlterExistingStageStyle() throws Exception {
		AtomicReference<StageStyle> styleBeforeRef = new AtomicReference<>();
		AtomicReference<StageStyle> styleAfterRef = new AtomicReference<>();

		runOnFxThread(() -> {
			Stage undecorated = new Stage(StageStyle.UNDECORATED);
			styleBeforeRef.set(undecorated.getStyle());
			ViewStageHelper helper = new ViewStageHelper(undecorated);
			MainMenuView menu = new MainMenuView(client, helper);
			menu.start();
			styleAfterRef.set(undecorated.getStyle());
			undecorated.fireEvent(new WindowEvent(undecorated, WindowEvent.WINDOW_CLOSE_REQUEST));
		});
		flushFxThread();

		assertEquals(styleBeforeRef.get(), styleAfterRef.get());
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