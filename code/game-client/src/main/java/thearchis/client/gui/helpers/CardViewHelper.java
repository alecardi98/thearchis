package thearchis.client.gui.helpers;

import java.net.URL;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.Creature;

public class CardViewHelper {

	private static final String DEFAULT_CARD_IMAGE_PATH = "/images/cards/templates/default/defaultCardFront.png";

	public StackPane createVisibleCardComponent(Card card, double cardWidth, double cardHeight) {
		StackPane cardStack = new StackPane();
		cardStack.setAlignment(Pos.TOP_LEFT);

		Image artImage = loadCardImage(resolveCardImagePath(card));
		double resolvedWidth = cardWidth;
		double resolvedHeight = cardHeight;
		if (artImage != null && artImage.getWidth() > 0 && artImage.getHeight() > 0) {
			double ratio = artImage.getHeight() / artImage.getWidth();
			resolvedHeight = resolvedWidth * ratio;
		}

		cardStack.setPrefSize(resolvedWidth, resolvedHeight);
		cardStack.setMinSize(resolvedWidth, resolvedHeight);
		cardStack.setMaxSize(resolvedWidth, resolvedHeight);

		ImageView artBackgroundView = new ImageView();
		if (artImage != null) {
			artBackgroundView.setImage(artImage);
		}
		artBackgroundView.setFitWidth(resolvedWidth);
		artBackgroundView.setFitHeight(resolvedHeight);
		artBackgroundView.setPreserveRatio(false);
		artBackgroundView.setSmooth(true);

		String templatePath = resolveCardTemplatePath(card);
		ImageView frameOverlayView = createCardImageView(templatePath, resolvedWidth, false);
		frameOverlayView.setFitHeight(resolvedHeight);
		frameOverlayView.setPreserveRatio(false);

		VBox cardContainer = new VBox(resolvedHeight * 0.015);
		cardContainer.setPrefSize(resolvedWidth, resolvedHeight);
		cardContainer.setMinSize(resolvedWidth, resolvedHeight);
		cardContainer.setMaxSize(resolvedWidth, resolvedHeight);
		cardContainer.setPadding(
				new Insets(resolvedHeight * 0.04, resolvedWidth * 0.07, resolvedHeight * 0.03, resolvedWidth * 0.07));
		cardContainer.getStyleClass().add("card-container");

		double manaFontSize = Math.max(11.0, resolvedWidth * 0.095);
		double nameFontSize = Math.max(9.0, resolvedWidth * 0.06);
		double typeFontSize = Math.max(9.0, resolvedWidth * 0.064);
		double descFontSize = Math.max(8.5, resolvedWidth * 0.06);
		double statFontSize = Math.max(10.0, resolvedWidth * 0.088);
		double subtypeFontSize = Math.max(8.0, resolvedWidth * 0.056);

		String darkInkStyle = "-fx-text-fill: #111827; -fx-font-weight: bold;";
		String lightInkStyle = "-fx-text-fill: #f9fafb; -fx-font-weight: bold; -fx-effect: dropshadow(gaussian, rgba(0, 0, 0, 0.85), 3, 0.6, 0, 1);";

		HBox topBar = new HBox();
		topBar.setAlignment(Pos.CENTER);

		Label manaLabel = new Label(String.valueOf(card.getManaCost()));
		manaLabel.setMinWidth(resolvedWidth * 0.16);
		manaLabel.setAlignment(Pos.CENTER_LEFT);
		manaLabel.setStyle(darkInkStyle + " -fx-font-size: " + manaFontSize + "px;");
		manaLabel.getStyleClass().add("card-mana");

		Region topSpacer = new Region();
		HBox.setHgrow(topSpacer, Priority.ALWAYS);

		double gemRadius = Math.max(4.0, resolvedWidth * 0.045);
		Circle rarityGem = new Circle(gemRadius);
		rarityGem.setStyle("-fx-fill: " + resolveRarityColor(card.getRarity()) + ";");
		rarityGem.getStyleClass().add("card-rarity-gem");

		topBar.getChildren().addAll(manaLabel, topSpacer, rarityGem);

		Region artSpacer = new Region();
		artSpacer.setPrefHeight(resolvedHeight * 0.29);
		artSpacer.setMinHeight(resolvedHeight * 0.29);
		artSpacer.setMaxHeight(resolvedHeight * 0.29);

		double contentWidth = resolvedWidth * 0.86;

		Label nameLabel = new Label(card.getName());
		nameLabel.setMinWidth(contentWidth);
		nameLabel.setPrefWidth(contentWidth);
		nameLabel.setMaxWidth(contentWidth);
		nameLabel.setPrefHeight(resolvedHeight * 0.085);
		nameLabel.setAlignment(Pos.CENTER);
		nameLabel.setWrapText(true);
		nameLabel.setStyle(lightInkStyle + " -fx-font-size: " + nameFontSize + "px;");
		nameLabel.getStyleClass().add("card-name");

		String translatedType = resolveTypeLabel(String.valueOf(card.getType()));
		Label typeLabel = new Label(translatedType);
		typeLabel.setMaxWidth(contentWidth);
		typeLabel.setAlignment(Pos.CENTER);
		typeLabel.setStyle(darkInkStyle + " -fx-font-size: " + typeFontSize + "px;");
		typeLabel.getStyleClass().add("card-type");

		Label descriptionLabel = new Label(card.getDescription());
		descriptionLabel.setMaxWidth(contentWidth);
		descriptionLabel.setPrefHeight(resolvedHeight * 0.18);
		descriptionLabel.setAlignment(Pos.TOP_CENTER);
		descriptionLabel.setWrapText(true);
		descriptionLabel.setStyle(darkInkStyle + " -fx-font-size: " + descFontSize + "px;");
		descriptionLabel.getStyleClass().add("card-description");

		VBox lowerHalf = new VBox(resolvedHeight * 0.015, typeLabel, descriptionLabel);
		lowerHalf.setAlignment(Pos.TOP_CENTER);

		Region bottomSpacer = new Region();
		VBox.setVgrow(bottomSpacer, Priority.ALWAYS);

		cardContainer.getChildren().addAll(topBar, artSpacer, nameLabel, lowerHalf, bottomSpacer);

		if (card instanceof Creature creature) {
			HBox creatureStatsBar = new HBox();
			creatureStatsBar.setAlignment(Pos.CENTER);

			Label atkLabel = new Label(String.valueOf(creature.getAtk()));
			atkLabel.setMinWidth(resolvedWidth * 0.18);
			atkLabel.setAlignment(Pos.CENTER_LEFT);
			atkLabel.setStyle(darkInkStyle + " -fx-font-size: " + statFontSize + "px;");
			atkLabel.getStyleClass().add("card-attack");

			Region leftSpacer = new Region();
			HBox.setHgrow(leftSpacer, Priority.ALWAYS);

			String translatedSubtype = resolveSubtypeLabel(String.valueOf(creature.getSubtype()));
			Label subtypeLabel = new Label(translatedSubtype);
			subtypeLabel.setAlignment(Pos.CENTER);
			subtypeLabel.setStyle(lightInkStyle + " -fx-font-size: " + subtypeFontSize + "px;");
			subtypeLabel.getStyleClass().add("card-subtype");
			VBox.setMargin(subtypeLabel, new Insets(resolvedHeight * 0.012, 0, 0, 0));

			Region rightSpacer = new Region();
			HBox.setHgrow(rightSpacer, Priority.ALWAYS);

			Label defLabel = new Label(String.valueOf(creature.getDef()));
			defLabel.setMinWidth(resolvedWidth * 0.18);
			defLabel.setAlignment(Pos.CENTER_RIGHT);
			defLabel.setStyle(darkInkStyle + " -fx-font-size: " + statFontSize + "px;");
			defLabel.getStyleClass().add("card-defense");

			creatureStatsBar.getChildren().addAll(atkLabel, leftSpacer, subtypeLabel, rightSpacer, defLabel);
			cardContainer.getChildren().add(creatureStatsBar);
		}

		applyClassStyle(cardContainer, card);
		cardStack.getChildren().addAll(artBackgroundView, frameOverlayView, cardContainer);
		return cardStack;
	}

	private String resolveCardTemplatePath(Card card) {
		String resolvedPath = DEFAULT_CARD_IMAGE_PATH;
		if (card != null && card.getType() != null) {
			String typePart = card.getType().name().trim().toUpperCase();
			String subtypePart = "NONE";
			if (card instanceof Creature creature && creature.getSubtype() != null) {
				subtypePart = creature.getSubtype().name().trim().toUpperCase();
			}
			String candidatePath = "/images/cards/templates/" + subtypePart + "_" + typePart + ".png";
			URL candidateUrl = CardViewHelper.class.getResource(candidatePath);
			if (candidateUrl != null) {
				resolvedPath = candidatePath;
			}
		}
		return resolvedPath;
	}

	private String resolveTypeLabel(String rawType) {
		String resolved = rawType;
		if (rawType != null) {
			String normalized = rawType.trim().toUpperCase();
			if ("CREATURE".equals(normalized)) {
				resolved = "Creatura";
			} else if ("SPELL".equals(normalized)) {
				resolved = "Magia";
			}
		}
		return resolved;
	}

	private String resolveSubtypeLabel(String rawSubtype) {
		String resolved = rawSubtype;
		if (rawSubtype != null) {
			String normalized = rawSubtype.trim().toUpperCase();
			if ("NONE".equals(normalized)) {
				resolved = "Generica";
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
		String resolvedPath = DEFAULT_CARD_IMAGE_PATH;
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

	private void applyClassStyle(VBox cardContainer, Card card) {
		if (card != null && card.getHero() != null) {
			String classStyle = "card-hero-" + card.getHero().name().toLowerCase();
			cardContainer.getStyleClass().add(classStyle);
		}
	}

	public Image loadCardImage(String imagePath) {
		Image cardImage = null;
		String resolvedPath = DEFAULT_CARD_IMAGE_PATH;
		if (imagePath != null && !imagePath.isBlank()) {
			URL customUrl = getClass().getResource(imagePath);
			if (customUrl != null) {
				resolvedPath = imagePath;
			}
		}
		URL url = getClass().getResource(resolvedPath);
		if (url != null) {
			cardImage = new Image(url.toExternalForm());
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