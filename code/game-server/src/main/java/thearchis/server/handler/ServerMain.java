package thearchis.server.handler;

import thearchis.common.game.card.MasterSet;
import thearchis.common.game.shop.ShopCatalog;

public class ServerMain {

	public static void main(String[] args) {
		MasterSet.getInstance();
		ShopCatalog.getInstance();

		Server.getInstance().run();
	}

}