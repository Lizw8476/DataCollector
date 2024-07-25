package com.streamsets.pipeline.lib.websocket;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.lib.generator.DataGenerator;
import com.streamsets.pipeline.lib.generator.DataGeneratorException;
import com.streamsets.pipeline.lib.generator.DataGeneratorFactory;
import com.streamsets.pipeline.lib.microservice.ResponseConfigBean;
import com.streamsets.pipeline.lib.parser.DataParserFactory;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import com.streamsets.pipeline.stage.origin.websocket.ProxyConfig;
import com.streamsets.pipeline.stage.util.http.HttpStageUtil;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.HttpProxy;
import org.eclipse.jetty.util.ssl.SslContextFactory;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.client.WebSocketClient;

public class WebSocketCommon {
   public static WebSocketClient createWebSocketClient(String resourceUrl, TlsConfigBean tlsConf, ProxyConfig proxyConf) {
      try {
         resourceUrl = resourceUrl.toLowerCase();
         WebSocketClient webSocketClient;
         if (resourceUrl.startsWith("wss")) {
            SslContextFactory sslContextFactory = new SslContextFactory.Server();
            if (tlsConf != null && tlsConf.isEnabled() && tlsConf.isInitialized()) {
               if (tlsConf.getKeyStore() != null) {
                  sslContextFactory.setKeyStore(tlsConf.getKeyStore());
               } else {
                  if (tlsConf.keyStoreFilePath != null) {
                     sslContextFactory.setKeyStorePath(tlsConf.keyStoreFilePath);
                  }

                  if (tlsConf.keyStoreType != null) {
                     sslContextFactory.setKeyStoreType(tlsConf.keyStoreType.getJavaValue());
                  }
               }

               if (tlsConf.keyStorePassword != null) {
                  sslContextFactory.setKeyStorePassword(tlsConf.keyStorePassword.get());
               }

               if (tlsConf.getTrustStore() != null) {
                  sslContextFactory.setTrustStore(tlsConf.getTrustStore());
               } else {
                  if (tlsConf.trustStoreFilePath != null) {
                     sslContextFactory.setTrustStorePath(tlsConf.trustStoreFilePath);
                  }

                  if (tlsConf.trustStoreType != null) {
                     sslContextFactory.setTrustStoreType(tlsConf.trustStoreType.getJavaValue());
                  }
               }

               if (tlsConf.trustStorePassword != null) {
                  sslContextFactory.setTrustStorePassword(tlsConf.trustStorePassword.get());
               }

               sslContextFactory.setSslContext(tlsConf.getSslContext());
               sslContextFactory.setIncludeCipherSuites(tlsConf.getFinalCipherSuites());
               sslContextFactory.setIncludeProtocols(tlsConf.getFinalProtocols());
            }

            webSocketClient = new WebSocketClient(sslContextFactory);
         } else {
            webSocketClient = new WebSocketClient();
         }

         if (proxyConf != null && proxyConf.useProxy) {
            HttpClient httpClient = webSocketClient.getHttpClient();
            httpClient.getProxyConfiguration().getProxies().add(new HttpProxy(proxyConf.proxyHostname, proxyConf.proxyPort));
         }

         return webSocketClient;
      } catch (Exception var5) {
         throw new IllegalArgumentException(resourceUrl, var5);
      }
   }

   public static String generateBasicAuthHeader(String username, String password) {
      if (username == null) {
         username = "";
      }

      if (password == null) {
         password = "";
      }

      byte[] prefix = (username + ":").getBytes();
      byte[] passwordByte = password.getBytes();
      byte[] usernamePassword = new byte[prefix.length + passwordByte.length];
      System.arraycopy(prefix, 0, usernamePassword, 0, prefix.length);
      System.arraycopy(passwordByte, 0, usernamePassword, prefix.length, passwordByte.length);
      return "Basic " + Base64.getEncoder().encodeToString(usernamePassword);
   }

   public static void sendOriginResponseToWebSocketClient(Session wsSession, PushSource.Context context, DataParserFactory dataParserFactory, DataGeneratorFactory dataGeneratorFactory, List sourceResponseRecords, ResponseConfigBean responseConfig) throws IOException {
      int responseStatusCode = 200;
      Set statusCodesFromResponse = new HashSet();
      String errorMessage = null;
      List successRecords = new ArrayList();
      List errorRecords = new ArrayList();
      Iterator var11 = sourceResponseRecords.iterator();

      Record responseEnvelopeRecord;
      while(var11.hasNext()) {
         responseEnvelopeRecord = (Record)var11.next();
         String statusCode = responseEnvelopeRecord.getHeader().getAttribute("responseStatusCode");
         if (statusCode != null) {
            statusCodesFromResponse.add(Integer.valueOf(statusCode));
         }

         if (responseEnvelopeRecord.getHeader().getErrorMessage() == null) {
            successRecords.add(responseEnvelopeRecord);
         } else {
            errorMessage = responseEnvelopeRecord.getHeader().getErrorMessage();
            errorRecords.add(responseEnvelopeRecord);
         }
      }

      if (statusCodesFromResponse.size() == 1) {
         responseStatusCode = (Integer)statusCodesFromResponse.iterator().next();
      } else if (statusCodesFromResponse.size() > 1) {
         responseStatusCode = 207;
      }

      List responseRecords = new ArrayList();
      if (responseConfig.sendRawResponse) {
         responseRecords.addAll(successRecords);
         responseRecords.addAll(errorRecords);
      } else {
         responseEnvelopeRecord = HttpStageUtil.createEnvelopeRecord(context, dataParserFactory, successRecords, errorRecords, responseStatusCode, errorMessage, responseConfig.dataFormat);
         responseRecords.add(responseEnvelopeRecord);
      }

      ByteArrayOutputStream byteBufferOutputStream = new ByteArrayOutputStream();

      try {
         DataGenerator dataGenerator = dataGeneratorFactory.getGenerator(byteBufferOutputStream);

         try {
            Iterator var14 = responseRecords.iterator();

            while(true) {
               if (!var14.hasNext()) {
                  wsSession.getRemote().sendString(byteBufferOutputStream.toString());
                  break;
               }

               Record record = (Record)var14.next();
               dataGenerator.write(record);
               dataGenerator.flush();
            }
         } catch (Throwable var17) {
            if (dataGenerator != null) {
               try {
                  dataGenerator.close();
               } catch (Throwable var16) {
                  var17.addSuppressed(var16);
               }
            }

            throw var17;
         }

         if (dataGenerator != null) {
            dataGenerator.close();
         }

      } catch (DataGeneratorException var18) {
         throw new IOException(var18);
      }
   }
}
