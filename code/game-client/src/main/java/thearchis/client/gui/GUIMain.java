package thearchis.client.gui;

import javafx.application.Application;
import thearchis.common.game.card.MasterSet;
import thearchis.common.game.shop.ShopCatalog;

public class GUIMain {

	public static void main(String[] args) {
		MasterSet.getInstance();
		ShopCatalog.getInstance();
		Application.launch(ThearchisApp.class, args);
	}

}