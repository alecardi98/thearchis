package thearchis.client.gui;

import thearchis.common.message.response.OperationResult;

public interface ClientObserver {

	void onServerResponse(OperationResult<?> result);

}