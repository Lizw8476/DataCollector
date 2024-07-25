package com.streamsets.pipeline.stage.origin.websocketserver;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.io.IOException;
import java.util.List;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeRequest;
import org.eclipse.jetty.websocket.servlet.ServletUpgradeResponse;

public interface WebSocketReceiver {
   List init(Stage.Context var1);

   void destroy();

   CredentialValue getAppId();

   boolean isAppIdViaQueryParamAllowed();

   String getUriPath();

   int getIdleTimeout();

   boolean validate(ServletUpgradeRequest var1, ServletUpgradeResponse var2) throws IOException;

   boolean process(Session var1, byte[] var2, int var3, int var4) throws IOException;

   boolean process(Session var1, String var2) throws IOException;
}
