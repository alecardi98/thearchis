package thearchis.common.message.request;

import java.io.Serializable;

import thearchis.common.game.state.ClientState;

public class BackNavigationRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private ClientState destination;

	public BackNavigationRequest(ClientState destination) {
		if (destination == null) {
			throw new IllegalArgumentException("BackNavigationRequest : destination non può essere null.");
		}
		this.destination = destination;
	}

	public ClientState getDestination() {
		return destination;
	}

}
