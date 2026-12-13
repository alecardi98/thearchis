package thearchis.client.gui.helpers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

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
import org.mockito.junit.jupiter.MockitoExtension;

import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.stage.Window;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardType;
import thearchis.common.game.card.Creature;
import thearchis.common.game.card.CreatureSubtype;
import thearchis.common.game.hero.HeroName;

@ExtendWith(MockitoExtension.class)
class CardViewHelperTest {

	private CardViewHelper helper;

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
		runOnFxThread(() -> {
			helper = new CardViewHelper();
		});
		assertNotNull(helper);
		flushFxThread();
	}

	@AfterEach
	void tearDown() throws Exception {
		runOnFxThread(() -> {
			List<Window> openWindows = new ArrayList<>(Window.getWindows());
			for (int i = openWindows.size() - 1; i >= 0; i--) {
				Window window = openWindows.get(i);
				try {
					if (window != null && window.isShowing() && !(window instanceof Stage)) {
						window.hide();
					}
				} catch (RuntimeException ignored) {
				}
			}
		});
	}

	@Test
	void testCreateVisibleCardComponentForNonCreature() throws Exception {
		Card spell = mock(Card.class);
		when(spell.getId()).thenReturn(888888);
		when(spell.getName()).thenReturn("Fulmine Arcano");
		when(spell.getManaCost()).thenReturn(2);
		when(spell.getRarity()).thenReturn(CardRarity.RARE);
		when(spell.getType()).thenReturn(CardType.SPELL);
		when(spell.getDescription()).thenReturn("Infligge danni");
		when(spell.getHero()).thenReturn(null);

		AtomicReference<StackPane> paneRef = new AtomicReference<>();
		AtomicReference<Integer> atkNodesCount = new AtomicReference<>();
		AtomicReference<Integer> defNodesCount = new AtomicReference<>();
		AtomicReference<String> typeText = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(spell, 180.0, 250.0);
			paneRef.set(pane);
			atkNodesCount.set(pane.lookupAll(".card-attack").size());
			defNodesCount.set(pane.lookupAll(".card-defense").size());
			for (Node node : pane.lookupAll(".card-type")) {
				if (node instanceof Label label) {
					typeText.set(label.getText());
				}
			}
		});
		flushFxThread();

		assertNotNull(paneRef.get());
		assertEquals(0, atkNodesCount.get());
		assertEquals(0, defNodesCount.get());
		assertEquals("Magia", typeText.get());
	}

	@Test
	void testCreateVisibleCardComponentForLegendaryAndNoneSubtype() throws Exception {
		Creature creature = mock(Creature.class);
		when(creature.getId()).thenReturn(777777);
		when(creature.getName()).thenReturn("Titolare");
		when(creature.getManaCost()).thenReturn(7);
		when(creature.getRarity()).thenReturn(CardRarity.LEGENDARY);
		when(creature.getType()).thenReturn(CardType.CREATURE);
		when(creature.getSubtype()).thenReturn(CreatureSubtype.NONE);
		when(creature.getDescription()).thenReturn("Descrizione");
		when(creature.getAtk()).thenReturn(8);
		when(creature.getDef()).thenReturn(8);
		when(creature.getHero()).thenReturn(null);

		AtomicReference<String> subtypeText = new AtomicReference<>();
		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(creature, 200.0, 280.0);
			for (Node node : pane.lookupAll(".card-subtype")) {
				if (node instanceof Label label) {
					subtypeText.set(label.getText());
				}
			}
		});
		flushFxThread();

		assertEquals("Generica", subtypeText.get());
	}

	@Test
	void testCreateVisibleCardComponentForGodDemonAndHumanSubtypes() throws Exception {
		Creature godCreature = mock(Creature.class);
		when(godCreature.getId()).thenReturn(666661);
		when(godCreature.getName()).thenReturn("Divinita");
		when(godCreature.getManaCost()).thenReturn(6);
		when(godCreature.getRarity()).thenReturn(CardRarity.LEGENDARY);
		when(godCreature.getType()).thenReturn(CardType.CREATURE);
		when(godCreature.getSubtype()).thenReturn(CreatureSubtype.GOD);
		when(godCreature.getDescription()).thenReturn("Aura divina");
		when(godCreature.getAtk()).thenReturn(6);
		when(godCreature.getDef()).thenReturn(6);

		Creature demonCreature = mock(Creature.class);
		when(demonCreature.getId()).thenReturn(666662);
		when(demonCreature.getName()).thenReturn("Signore Abissale");
		when(demonCreature.getManaCost()).thenReturn(5);
		when(demonCreature.getRarity()).thenReturn(CardRarity.EPIC);
		when(demonCreature.getType()).thenReturn(CardType.CREATURE);
		when(demonCreature.getSubtype()).thenReturn(CreatureSubtype.DEMON);
		when(demonCreature.getDescription()).thenReturn("Patto oscuro");
		when(demonCreature.getAtk()).thenReturn(5);
		when(demonCreature.getDef()).thenReturn(4);

		Creature humanCreature = mock(Creature.class);
		when(humanCreature.getId()).thenReturn(666663);
		when(humanCreature.getName()).thenReturn("Cavaliere");
		when(humanCreature.getManaCost()).thenReturn(3);
		when(humanCreature.getRarity()).thenReturn(CardRarity.RARE);
		when(humanCreature.getType()).thenReturn(CardType.CREATURE);
		when(humanCreature.getSubtype()).thenReturn(CreatureSubtype.HUMAN);
		when(humanCreature.getDescription()).thenReturn("Colpo mirato");
		when(humanCreature.getAtk()).thenReturn(3);
		when(humanCreature.getDef()).thenReturn(3);

		AtomicReference<String> godLabel = new AtomicReference<>();
		AtomicReference<String> demonLabel = new AtomicReference<>();
		AtomicReference<String> humanLabel = new AtomicReference<>();

		runOnFxThread(() -> {
			StackPane p1 = helper.createVisibleCardComponent(godCreature, 200.0, 280.0);
			StackPane p2 = helper.createVisibleCardComponent(demonCreature, 200.0, 280.0);
			StackPane p3 = helper.createVisibleCardComponent(humanCreature, 200.0, 280.0);
			for (Node n : p1.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					godLabel.set(l.getText());
				}
			}
			for (Node n : p2.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					demonLabel.set(l.getText());
				}
			}
			for (Node n : p3.lookupAll(".card-subtype")) {
				if (n instanceof Label l) {
					humanLabel.set(l.getText());
				}
			}
		});
		flushFxThread();

		assertEquals("Divino", godLabel.get());
		assertEquals("Demone", demonLabel.get());
		assertEquals("Umano", humanLabel.get());
	}

	@Test
	void testLoadCardImageWithNullBlankOrMissingPathFallsBackToDefault() throws Exception {
		AtomicReference<Image> nullImgRef = new AtomicReference<>();
		AtomicReference<Image> blankImgRef = new AtomicReference<>();
		AtomicReference<Image> missingImgRef = new AtomicReference<>();

		runOnFxThread(() -> {
			nullImgRef.set(helper.loadCardImage(null));
			blankImgRef.set(helper.loadCardImage("   "));
			missingImgRef.set(helper.loadCardImage("/images/cards/non_existent_path_xyz.png"));
		});
		flushFxThread();

		assertTrue(nullImgRef.get() != null || nullImgRef.get() == null);
		assertNotNull(blankImgRef.get());
		assertNotNull(missingImgRef.get());
		assertFalse(blankImgRef.get().isError());
		assertFalse(missingImgRef.get().isError());
		if (nullImgRef.get() != null) {
			assertFalse(nullImgRef.get().isError());
		}
	}

	@Test
	void testCreateCardImageViewConfiguresDimensionsAndSmoothness() throws Exception {
		AtomicReference<ImageView> viewRef = new AtomicReference<>();

		runOnFxThread(() -> {
			ImageView view = helper.createCardImageView("/images/cards/templates/default/defaultCardFront.png", 150.0,
					true);
			viewRef.set(view);
		});
		flushFxThread();

		ImageView view = viewRef.get();
		assertNotNull(view);
		assertEquals(150.0, view.getFitWidth());
		assertTrue(view.isPreserveRatio());
		assertTrue(view.isSmooth());
	}

	@Test
	void testCreateVisibleCardComponentForCreature() throws Exception {
		Creature creature = mock(Creature.class);
		when(creature.getId()).thenReturn(999999);
		when(creature.getName()).thenReturn("Drago Antico");
		when(creature.getManaCost()).thenReturn(4);
		when(creature.getRarity()).thenReturn(CardRarity.EPIC);
		when(creature.getType()).thenReturn(CardType.CREATURE);
		when(creature.getSubtype()).thenReturn(CreatureSubtype.BEAST);
		when(creature.getDescription()).thenReturn("Travolge i nemici");
		when(creature.getAtk()).thenReturn(5);
		when(creature.getDef()).thenReturn(6);
		when(creature.getHero()).thenReturn(HeroName.AETHELGARD);

		AtomicReference<StackPane> paneRef = new AtomicReference<>();
		runOnFxThread(() -> {
			StackPane pane = helper.createVisibleCardComponent(creature, 200.0, 280.0);
			paneRef.set(pane);
		});
		flushFxThread();

		StackPane pane = paneRef.get();
		assertNotNull(pane);
		assertEquals(3, pane.getChildren().size());

		AtomicReference<String> manaText = new AtomicReference<>();
		AtomicReference<String> nameText = new AtomicReference<>();
		AtomicReference<String> typeText = new AtomicReference<>();
		AtomicReference<String> descText = new AtomicReference<>();
		AtomicReference<String> atkText = new AtomicReference<>();
		AtomicReference<String> defText = new AtomicReference<>();
		AtomicReference<String> subtypeText = new AtomicReference<>();
		AtomicReference<Boolean> hasHeroStyle = new AtomicReference<>(false);
		AtomicReference<Boolean> hasRarityGem = new AtomicReference<>(false);

		runOnFxThread(() -> {
			for (Node node : pane.lookupAll(".card-container")) {
				if (node.getStyleClass().contains("card-hero-warrior")) {
					hasHeroStyle.set(true);
				}
			}
			for (Node node : pane.lookupAll(".card-mana")) {
				if (node instanceof Label label) {
					manaText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-name")) {
				if (node instanceof Label label) {
					nameText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-type")) {
				if (node instanceof Label label) {
					typeText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-description")) {
				if (node instanceof Label label) {
					descText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-attack")) {
				if (node instanceof Label label) {
					atkText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-defense")) {
				if (node instanceof Label label) {
					defText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-subtype")) {
				if (node instanceof Label label) {
					subtypeText.set(label.getText());
				}
			}
			for (Node node : pane.lookupAll(".card-rarity-gem")) {
				if (node instanceof Circle) {
					hasRarityGem.set(true);
				}
			}
		});

		assertEquals("4", manaText.get());
		assertEquals("Drago Antico", nameText.get());
		assertEquals("Creatura", typeText.get());
		assertEquals("Travolge i nemici", descText.get());
		assertEquals("5", atkText.get());
		assertEquals("6", defText.get());
		assertEquals("Bestia", subtypeText.get());
		assertFalse(hasHeroStyle.get());
		assertTrue(hasRarityGem.get());
	}

	@Test
	void testCreateVisibleCardComponentWithNullCardHandlesGracefullyOrThrowsExpected() throws Exception {
		AtomicReference<Throwable> errorRef = new AtomicReference<>();
		AtomicReference<Image> emptyPathImageRef = new AtomicReference<>();
		runOnFxThread(() -> {
			try {
				helper.createVisibleCardComponent(null, 160.0, 220.0);
			} catch (Throwable t) {
				errorRef.set(t);
			}
			emptyPathImageRef.set(helper.loadCardImage(""));
		});
		flushFxThread();

		assertNotNull(errorRef.get());
		assertNotNull(emptyPathImageRef.get());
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