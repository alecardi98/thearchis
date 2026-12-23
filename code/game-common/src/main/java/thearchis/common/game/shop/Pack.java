package thearchis.common.game.shop;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ThreadLocalRandom;
import java.util.stream.Collectors;

import thearchis.common.game.card.Card;
import thearchis.common.game.card.CardRarity;
import thearchis.common.game.card.CardSet;
import thearchis.common.game.card.MasterSet;

public class Pack implements Serializable {

	private static final long serialVersionUID = 1L;

	private static final int CARDS_PER_PACK = 5;

	private final CardSet set;
	private final String name;
	private final String description;
	private final List<Integer> cards;
	private final int cost;

	public Pack(CardSet set, String name, String description, int cost) {
		if (set == null || !set.isSetBuyable()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : set non può essere null o non acquistabile.");
		}
		this.set = set;

		if (name == null || name.isBlank()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : name non può essere null o vuoto.");
		}
		this.name = name;

		if (description == null || description.isBlank()) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : description non può essere null o vuota.");
		}
		this.description = description;

		if (cost < 0) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : cost non può essere < 0.");
		}
		this.cost = cost;

		cards = new ArrayList<>(CARDS_PER_PACK);
	}

	public void generatePack() {
		Map<CardRarity, List<Card>> pool = MasterSet.getInstance().getCardsBySet(set).stream()
				.filter(card -> !card.isConstrained()).collect(Collectors.groupingBy(Card::getRarity));

		Random random = ThreadLocalRandom.current();
		boolean hasRareOrHigher = false;

		for (int i = 0; i < CARDS_PER_PACK; i++) {
			CardRarity rarity = rollRarity(random, false);
			if (rarity != CardRarity.COMMON) {
				hasRareOrHigher = true;
			}
			Card drawn = pickCardFromPool(pool, rarity, set, random);
			cards.add(drawn.getId());
		}

		if (!hasRareOrHigher) {
			CardRarity guaranteedRarity = rollRarity(random, true);
			Card guaranteedCard = pickCardFromPool(pool, guaranteedRarity, set, random);
			cards.set(CARDS_PER_PACK - 1, guaranteedCard.getId());
		}
	}

	private CardRarity rollRarity(Random random, boolean guaranteedRareOrHigher) {
		double totalWeight = 0.0;
		for (CardRarity rarity : CardRarity.values()) {
			if (guaranteedRareOrHigher && rarity == CardRarity.COMMON) {
				continue;
			}
			totalWeight += rarity.getDropChance();
		}

		double roll = random.nextDouble() * totalWeight;
		double cumulative = 0.0;

		for (CardRarity rarity : CardRarity.values()) {
			if (guaranteedRareOrHigher && rarity == CardRarity.COMMON) {
				continue;
			}
			cumulative += rarity.getDropChance();
			if (roll < cumulative) {
				return rarity;
			}
		}

		return guaranteedRareOrHigher ? CardRarity.RARE : CardRarity.COMMON;
	}

	private Card pickCardFromPool(Map<CardRarity, List<Card>> pool, CardRarity targetRarity, CardSet set,
			Random random) {
		List<Card> candidates = pool.get(targetRarity);

		if (candidates == null || candidates.isEmpty()) {
			candidates = pool.get(CardRarity.RARE);
		}
		if (candidates == null || candidates.isEmpty()) {
			candidates = pool.get(CardRarity.COMMON);
		}
		if (candidates == null || candidates.isEmpty()) {
			throw new IllegalStateException("Nessuna carta sbustabile disponibile per il set " + set);
		}

		Card selected = candidates.get(random.nextInt(candidates.size()));
		return selected;
	}

	/*
	 * Getter & Setter
	 */
	public int getCardsPerPack() {
		return CARDS_PER_PACK;
	}

	public CardSet getSet() {
		return set;
	}

	public String getName() {
		return name;
	}

	public String getDescription() {
		return description;
	}

	public List<Integer> getCards() {
		return Collections.unmodifiableList(cards);
	}

	public int getCost() {
		return cost;
	}

}