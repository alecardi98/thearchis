package thearchis.common.game.state.user;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import thearchis.common.game.deck.Deck;
import thearchis.common.game.hero.HeroName;

public class DeckList implements Serializable {

	private static final long serialVersionUID = 1L;

	private final List<Deck> decks;

	public DeckList(List<Deck> deckList) {
		if (deckList == null) {
			throw new IllegalArgumentException(DeckList.class.getSimpleName() + " : deckList non può essere null.");
		}

		Map<HeroName, Deck> decksByHero = new EnumMap<>(HeroName.class);
		for (Deck deck : deckList) {
			if (deck == null) {
				throw new IllegalArgumentException(
						DeckList.class.getSimpleName() + " : deckList non può contenere elementi null.");
			}
			HeroName hero = deck.getHero();
			if (hero == null || hero == HeroName.NONE) {
				throw new IllegalArgumentException(
						DeckList.class.getSimpleName() + " : eroe non valido (" + hero + ").");
			}
			if (decksByHero.containsKey(hero)) {
				throw new IllegalArgumentException(
						DeckList.class.getSimpleName() + " : duplicato per l'eroe " + hero + ".");
			}
			decksByHero.put(hero, deck);
		}

		List<Deck> normalized = new ArrayList<>();
		for (HeroName hero : HeroName.values()) {
			if (hero == HeroName.NONE) {
				continue;
			}
			Deck existing = decksByHero.get(hero);
			normalized.add(existing != null ? existing : new Deck(hero, new HashMap<>()));
		}

		this.decks = List.copyOf(normalized);
	}

	public void useAsBattleDeck(HeroName hero) {
		if (hero != null && hero != HeroName.NONE) {
			for (Deck deck : decks) {
				if (hero == deck.getHero()) {
					deck.setBattleDeck(true);
				} else {
					deck.setBattleDeck(false);
				}
			}
		}
	}

	/*
	 * Getter & Setter
	 */
	public List<Deck> getDecks() {
		return decks;
	}

}