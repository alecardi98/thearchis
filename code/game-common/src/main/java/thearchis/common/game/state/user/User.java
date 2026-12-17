package thearchis.common.game.state.user;

import java.io.Serializable;

public class User implements Serializable {

	private static final long serialVersionUID = 1L;

	private String nickname;
	private int coins;
	private Collection collection;
	private DeckList deckList;
	private int wins;
	private int losses;

	public User(String nickname, int coins, Collection collection, DeckList deckList, int wins, int losses) {
		if (nickname == null || nickname.isBlank()
				) {
			throw new IllegalArgumentException(
					this.getClass().getSimpleName() + " : nickname non può essere null o vuoto.");
		}
		this.nickname = nickname;

		if (coins < 0) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : coins non può essere < 0.");
		}
		this.coins = coins;

		if (collection == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : collection non può essere null.");
		}
		this.collection = collection;

		if (deckList == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : deckList non può essere null.");
		}
		this.deckList = deckList;

		if (wins < 0) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : wins non può essere < 0.");
		}
		this.wins = wins;

		if (losses < 0) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : losses non può essere < 0.");
		}
		this.losses = losses;
	}

	/*
	 * Getter & Setter
	 */

	public String getNickname() {
		return nickname;
	}

	public void setNickname(String nickname) {
		if (nickname == null || nickname.isBlank()) {
			throw new IllegalArgumentException("setNickname : non può settare nickname null o vuoto.");
		}
		this.nickname = nickname;
	}

	public void setCollection(Collection collection) {
		if (collection == null) {
			throw new IllegalArgumentException("setCollection : non può settare collection null.");
		}
		this.collection = collection;
	}

	public void setCoins(int coins) {
		if (coins < 0) {
			throw new IllegalArgumentException("setCoins : non può settare coins < 0.");
		}
		this.coins = coins;
	}

	public void setDeckList(DeckList deckList) {
		if (deckList == null) {
			throw new IllegalArgumentException("setDeckList : non può settare deckList null.");
		}
		this.deckList = deckList;
	}

	public int getCoins() {
		return coins;
	}

	public Collection getCollection() {
		return collection;
	}

	public DeckList getDeckList() {
		return deckList;
	}

	public int getWins() {
		return wins;
	}

	public int getLosses() {
		return losses;
	}
}
