package thearchis.client.gui.helpers;

import java.net.URL;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.Creature;
import thearchis.common.game.hero.HeroName;

public class CardViewHelper {

	public StackPane createVisibleCardComponent(Card card, double cardWidth, double cardHeight) {
		StackPane cardStack = new StackPane();
		cardStack.setAlignment(Pos.CENTER);

		Image artImage = loadCardImage(resolveCardImagePath(card));
		double resolvedWidth = cardWidth;
		double resolvedHeight = cardHeight;

		cardStack.setPrefSize(resolvedWidth, resolvedHeight);
		cardStack.setMinSize(resolvedWidth, resolvedHeight);
		cardStack.setMaxSize(resolvedWidth, resolvedHeight);

		double targetRatio = 135.0 / 190.0;
		double innerWidth = resolvedWidth;
		double innerHeight = resolvedHeight;
		if (resolvedWidth / resolvedHeight > targetRatio) {
			innerWidth = resolvedHeight * targetRatio;
		} else {
			innerHeight = resolvedWidth / targetRatio;
		}

		StackPane innerCard = new StackPane();
		innerCard.setAlignment(Pos.TOP_LEFT);
		innerCard.setPrefSize(innerWidth, innerHeight);
		innerCard.setMinSize(innerWidth, innerHeight);
		innerCard.setMaxSize(innerWidth, innerHeight);

		ImageView artBackgroundView = new ImageView();
		if (artImage != null) {
			artBackgroundView.setImage(artImage);
		}
		artBackgroundView.setFitWidth(innerWidth);
		artBackgroundView.setFitHeight(innerHeight);
		artBackgroundView.setPreserveRatio(false);
		artBackgroundView.setSmooth(true);

		String templatePath = resolveCardTemplatePath(card);
		ImageView frameOverlayView = createCardImageView(templatePath, innerWidth, false);
		frameOverlayView.setFitHeight(innerHeight);
		frameOverlayView.setPreserveRatio(false);

		VBox cardContainer = new VBox(innerHeight * 0.012);
		cardContainer.setPrefSize(innerWidth, innerHeight);
		cardContainer.setMinSize(innerWidth, innerHeight);
		cardContainer.setMaxSize(innerWidth, innerHeight);
		cardContainer
				.setPadding(new Insets(innerHeight * 0.04, innerWidth * 0.07, innerHeight * 0.03, innerWidth * 0.07));
		cardContainer.getStyleClass().add("card-container");

		double manaFontSize = Math.max(11.0, innerWidth * 0.095);
		double baseNameFontSize = Math.max(8.5, innerWidth * 0.06);
		double descFontSize = Math.max(8.5, innerWidth * 0.06);
		double statFontSize = Math.max(10.0, innerWidth * 0.088);
		double subtypeFontSize = Math.max(8.0, innerWidth * 0.056);

		HBox topBar = new HBox();
		topBar.setAlignment(Pos.CENTER);

		Label manaLabel = new Label(String.valueOf(card.getManaCost()));
		manaLabel.setMinWidth(innerWidth * 0.14);
		manaLabel.setPrefWidth(innerWidth * 0.14);
		manaLabel.setAlignment(Pos.CENTER);
		manaLabel.setTranslateX(-innerWidth * 0.023);
		manaLabel.setTranslateY(-innerHeight * 0.010);
		manaLabel.setStyle("-fx-font-size: " + manaFontSize + "px;");
		manaLabel.getStyleClass().add("card-mana");

		Region topSpacer = new Region();
		HBox.setHgrow(topSpacer, Priority.ALWAYS);

		double gemRadius = Math.max(4.0, innerWidth * 0.054);
		Circle rarityGem = new Circle(gemRadius);
		rarityGem.setTranslateX(innerWidth * 0.006);
		rarityGem.setTranslateY(-innerHeight * 0.006);
		rarityGem.setStyle("-fx-fill: " + resolveRarityColor(card.getRarity()) + ";");
		rarityGem.getStyleClass().add("card-rarity-gem");

		topBar.getChildren().addAll(manaLabel, topSpacer, rarityGem);

		Region artSpacer = new Region();
		artSpacer.setPrefHeight(innerHeight * 0.275);
		artSpacer.setMinHeight(innerHeight * 0.25);
		artSpacer.setMaxHeight(innerHeight * 0.285);

		double contentWidth = innerWidth * 0.86;
		double nameMaxHeight = innerHeight * 0.105;
		double fittedNameFontSize = computeFittedNameFontSize(card.getName(), baseNameFontSize, contentWidth,
				nameMaxHeight);

		Label nameLabel = new Label(card.getName());
		nameLabel.setMinWidth(contentWidth);
		nameLabel.setPrefWidth(contentWidth);
		nameLabel.setMaxWidth(contentWidth);
		nameLabel.setMinHeight(Region.USE_PREF_SIZE);
		nameLabel.setPrefHeight(nameMaxHeight);
		nameLabel.setMaxHeight(Region.USE_PREF_SIZE);
		nameLabel.setAlignment(Pos.CENTER);
		nameLabel.setWrapText(true);
		nameLabel.setStyle("-fx-font-size: " + fittedNameFontSize + "px;");
		nameLabel.setTranslateY(innerHeight * 0.015);
		nameLabel.getStyleClass().add("card-name");
		if (card.getName() != null && !card.getName().isBlank()) {
			nameLabel.setTooltip(new Tooltip(card.getName()));
		}

		Label descriptionLabel = new Label(card.getDescription());
		descriptionLabel.setMaxWidth(contentWidth);
		descriptionLabel.setPrefHeight(innerHeight * 0.175);
		descriptionLabel.setAlignment(Pos.TOP_CENTER);
		descriptionLabel.setWrapText(true);
		descriptionLabel.setStyle("-fx-font-size: " + descFontSize + "px;");
		descriptionLabel.getStyleClass().add("card-description");

		VBox lowerHalf = new VBox(innerHeight * 0.015, descriptionLabel);
		lowerHalf.setAlignment(Pos.TOP_CENTER);

		Region bottomSpacer = new Region();
		VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

		cardContainer.getChildren().addAll(topBar, artSpacer, nameLabel, lowerHalf, bottomSpacer);

		if (card instanceof Creature creature) {
			HBox creatureStatsBar = new HBox();
			creatureStatsBar.setAlignment(Pos.CENTER);

			Label atkLabel = new Label(String.valueOf(creature.getAtk()));
			atkLabel.setMinWidth(innerWidth * 0.15);
			atkLabel.setPrefWidth(innerWidth * 0.15);
			atkLabel.setAlignment(Pos.CENTER);
			atkLabel.setTranslateX(-innerWidth * 0.021);
			atkLabel.setTranslateY(innerHeight * 0.003);
			atkLabel.setStyle("-fx-font-size: " + statFontSize + "px;");
			atkLabel.getStyleClass().add("card-attack");

			Region leftSpacer = new Region();
			HBox.setHgrow(leftSpacer, Priority.ALWAYS);

			String translatedSubtype = resolveSubtypeLabel(String.valueOf(creature.getSubtype()));
			Label subtypeLabel = new Label(translatedSubtype);
			subtypeLabel.setAlignment(Pos.CENTER);
			subtypeLabel.setStyle("-fx-font-size: " + subtypeFontSize + "px;");
			subtypeLabel.getStyleClass().add("card-subtype");
			VBox.setMargin(subtypeLabel, new Insets(innerHeight * 0.012, 0, 0, 0));

			Region rightSpacer = new Region();
			HBox.setHgrow(rightSpacer, Priority.ALWAYS);

			Label defLabel = new Label(String.valueOf(creature.getDef()));
			defLabel.setMinWidth(innerWidth * 0.15);
			defLabel.setPrefWidth(innerWidth * 0.15);
			defLabel.setAlignment(Pos.CENTER);
			defLabel.setTranslateX(innerWidth * 0.021);
			defLabel.setTranslateY(innerHeight * 0.003);
			defLabel.setStyle("-fx-font-size: " + statFontSize + "px;");
			defLabel.getStyleClass().add("card-defense");

			creatureStatsBar.getChildren().addAll(atkLabel, leftSpacer, subtypeLabel, rightSpacer, defLabel);
			cardContainer.getChildren().add(creatureStatsBar);
		}

		innerCard.getChildren().addAll(artBackgroundView, frameOverlayView, cardContainer);
		cardStack.getChildren().add(innerCard);
		return cardStack;
	}

	private double computeFittedNameFontSize(String text, double baseFontSize, double maxWidth, double maxHeight) {
		if (text == null || text.isBlank() || maxWidth <= 0 || maxHeight <= 0) {
			return baseFontSize;
		}
		double fontSize = baseFontSize;
		double minFontSize = 7.0;
		Text probe = new Text(text);
		probe.setWrappingWidth(maxWidth);

		while (fontSize > minFontSize) {
			probe.setFont(Font.font(Font.getDefault().getFamily(), FontWeight.BOLD, fontSize));
			if (probe.getLayoutBounds().getHeight() <= maxHeight) {
				break;
			}
			fontSize -= 0.5;
		}
		return Math.max(minFontSize, fontSize);
	}

	private String resolveCardTemplatePath(Card card) {
		String resolvedPath = null;
		if (card != null && card.getType() != null) {
			String typePart = card.getType().name().trim().toUpperCase();
			HeroName hero = card.getHero() != null ? card.getHero() : HeroName.NONE;
			String heroPart = hero.name().trim().toUpperCase();
			resolvedPath = "/images/cards/templates/" + heroPart + "_" + typePart + ".png";
		}
		return resolvedPath;
	}

	private String resolveSubtypeLabel(String rawSubtype) {
		String resolved = rawSubtype;
		if (rawSubtype != null) {
			String normalized = rawSubtype.trim().toUpperCase();
			if ("NONE".equals(normalized)) {
				resolved = "";
			} else if ("BEAST".equals(normalized)) {
				resolved = "Bestia";
			} else if ("GOD".equals(normalized)) {
				resolved = "Divino";
			} else if ("DEMON".equals(normalized)) {
				resolved = "Demone";
			} else if ("HUMAN".equals(normalized)) {
				resolved = "Umano";
			}
		}
		return resolved;
	}

	private String resolveCardImagePath(Card card) {
		String resolvedPath = null;
		String[] extensions = { ".jpg", ".jpeg", ".png" };
		if (card != null) {
			boolean found = false;
			for (CardSet set : CardSet.values()) {
				for (String ext : extensions) {
					String candidatePath = "/images/cards/" + set.name() + "/" + card.getId() + ext;
					if (CardViewHelper.class.getResource(candidatePath) != null) {
						resolvedPath = candidatePath;
						found = true;
						break;
					}
				}
				if (found) {
					break;
				}
			}
		}
		return resolvedPath;
	}

	private String resolveRarityColor(CardRarity rarity) {
		String color = "#e5e7eb";
		if (rarity == CardRarity.RARE) {
			color = "#3b82f6";
		} else if (rarity == CardRarity.EPIC) {
			color = "#a855f7";
		} else if (rarity == CardRarity.LEGENDARY) {
			color = "#f97316";
		}
		return color;
	}

	public Image loadCardImage(String imagePath) {
		Image cardImage = null;
		if (imagePath != null && !imagePath.isBlank()) {
			URL url = getClass().getResource(imagePath);
			if (url != null) {
				cardImage = new Image(url.toExternalForm());
			}
		}
		return cardImage;
	}

	public ImageView createCardImageView(String imagePath, double fitWidth, boolean preserveRatio) {
		ImageView imageView = new ImageView();
		imageView.setFitWidth(fitWidth);
		imageView.setPreserveRatio(preserveRatio);
		imageView.setSmooth(true);
		Image image = loadCardImage(imagePath);
		if (image != null) {
			imageView.setImage(image);
		}
		return imageView;
	}

}