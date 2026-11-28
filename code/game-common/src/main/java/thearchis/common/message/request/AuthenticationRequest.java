package thearchis.common.message.request;

import java.io.Serializable;

public class AuthenticationRequest implements Serializable {

	private static final long serialVersionUID = 1L;

	private String nickname;
	private String password;

	public AuthenticationRequest(String nickname, String password) {
		if (nickname == null || nickname.isBlank()) {
			throw new IllegalArgumentException(
					this.getClass().getPackageName() + " : nickname non può essere null o vuoto.");
		}
		if (password == null || password.isBlank()) {
			throw new IllegalArgumentException(
					this.getClass().getPackageName() + " : password non può essere null o vuota.");
		}

		this.nickname = nickname;
		this.password = password;
	}

	/*
	 * Getter & Setter
	 */
	public String getNickname() {
		return nickname;
	}

	public String getPassword() {
		return password;
	}
}
