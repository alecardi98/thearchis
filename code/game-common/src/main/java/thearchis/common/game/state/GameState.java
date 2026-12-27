package thearchis.common.game.state;

import java.io.Serializable;

import thearchis.common.game.state.user.Collection;
import thearchis.common.game.state.user.DeckList;
import thearchis.common.game.state.user.User;

public class GameState implements Serializable {

	private static final long serialVersionUID = 1L;

	private User user;
	private ClientState state;

	public GameState() {
		this.state = ClientState.NOT_AUTHENTICATED;
		this.user = defaultUser();
	}

	private User defaultUser() {
		return new User("defaultUser", 0, new Collection(0), new DeckList(), 0, 0);
	}

	/*
	 * Getter & Setter
	 */
	public User getUser() {
		return user;
	}

	public void setUser(User user) {
		if (user == null) {
			throw new IllegalArgumentException("setUser : Non può settare user null.");
		}
		this.user = user;
	}

	public ClientState getState() {
		return state;
	}

	public void setState(ClientState state) {
		if (state == null) {
			throw new IllegalArgumentException("setClientState : Non può settare clientState null.");
		}
		this.state = state;
	}

}
