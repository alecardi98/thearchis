package thearchis.common.game.state;

import java.io.Serializable;

import thearchis.common.game.state.user.User;

public class GameState implements Serializable {

	private static final long serialVersionUID = 1L;

	private User user;
	private ClientState state;

	public GameState(ClientState state) {
		if (state == null) {
			throw new IllegalArgumentException(this.getClass().getSimpleName() + " : state non può essere null.");
		}
		this.state = state;
	}

	/*
	 * Getter & Setter
	 */
	public void setUser(User user) {
		this.user = user;
	}

	public User getUser() {
		return user;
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
