package com.streamsets.pipeline.lib.salesforce.connection.mutualauth;

import com.sforce.ws.ConnectorConfig;
import java.io.IOException;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;

public class MutualAuthConnectorConfig extends ConnectorConfig {
   private final SSLContext sc;

   public MutualAuthConnectorConfig(SSLContext sc) {
      this.sc = sc;
   }

   public HttpURLConnection createConnection(URL url, HashMap httpHeaders, boolean enableCompression) throws IOException {
      HttpURLConnection connection = super.createConnection(url, httpHeaders, enableCompression);
      if (connection instanceof HttpsURLConnection) {
         ((HttpsURLConnection)connection).setSSLSocketFactory(this.sc.getSocketFactory());
      }

      return connection;
   }
}
