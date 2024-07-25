package com.streamsets.pipeline.lib.salesforce.connection.mutualauth;

import com.sforce.ws.ConnectorConfig;
import com.sforce.ws.MessageHandler;
import com.sforce.ws.MessageHandlerWithHeaders;
import com.sforce.ws.transport.JdkHttpTransport;
import com.sforce.ws.transport.LimitingInputStream;
import com.sforce.ws.transport.LimitingOutputStream;
import com.sforce.ws.transport.MessageHandlerOutputStream;
import com.sforce.ws.transport.Transport;
import com.sforce.ws.util.FileUtil;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;

public class ClientSSLTransport implements Transport {
   private HttpURLConnection connection;
   private boolean successful;
   private ConnectorConfig config;
   private URL url;
   private SSLContext sc;

   public ClientSSLTransport(SSLContext sc, ConnectorConfig config) {
      this.sc = sc;
      this.config = config;
   }

   public void setConfig(ConnectorConfig config) {
      this.config = config;
   }

   public OutputStream connect(String uri, HashMap httpHeaders) throws IOException {
      return this.connectLocal(uri, httpHeaders, true);
   }

   public OutputStream connect(String uri, HashMap httpHeaders, boolean enableCompression) throws IOException {
      return this.connectLocal(uri, httpHeaders, enableCompression);
   }

   public OutputStream connect(String uri, String soapAction) throws IOException {
      if (soapAction == null) {
         soapAction = "";
      }

      HashMap header = new HashMap();
      header.put("SOAPAction", "\"" + soapAction + "\"");
      header.put("Content-Type", "text/xml; charset=UTF-8");
      header.put("Accept", "text/xml");
      return this.connectLocal(uri, header);
   }

   private OutputStream connectLocal(String uri, HashMap httpHeaders) throws IOException {
      return this.connectLocal(uri, httpHeaders, true);
   }

   private OutputStream connectLocal(String uri, HashMap httpHeaders, boolean enableCompression) throws IOException {
      return this.wrapOutput(this.connectRaw(uri, httpHeaders, enableCompression), enableCompression);
   }

   private OutputStream wrapOutput(OutputStream output, boolean enableCompression) throws IOException {
      if (this.config.getMaxRequestSize() > 0) {
         output = new LimitingOutputStream(this.config.getMaxRequestSize(), (OutputStream)output);
      }

      if (enableCompression && this.config.isCompression()) {
         output = new GZIPOutputStream((OutputStream)output);
      }

      if (this.config.isTraceMessage()) {
         output = this.config.teeOutputStream((OutputStream)output);
      }

      if (this.config.hasMessageHandlers()) {
         output = new MessageHandlerOutputStream(this.config, this.url, (OutputStream)output);
      }

      return (OutputStream)output;
   }

   private OutputStream connectRaw(String uri, HashMap httpHeaders, boolean enableCompression) throws IOException {
      this.url = new URL(uri);
      this.connection = JdkHttpTransport.createConnection(this.config, this.url, httpHeaders, enableCompression);
      if (this.connection instanceof HttpsURLConnection) {
         ((HttpsURLConnection)this.connection).setSSLSocketFactory(this.sc.getSocketFactory());
      }

      this.connection.setRequestMethod("POST");
      this.connection.setDoInput(true);
      this.connection.setDoOutput(true);
      if (this.config.useChunkedPost()) {
         this.connection.setChunkedStreamingMode(4096);
      }

      return this.connection.getOutputStream();
   }

   public InputStream getContent() throws IOException {
      Object in;
      try {
         in = this.connection.getInputStream();
      } catch (IOException var7) {
         in = this.connection.getErrorStream();
         if (in == null) {
            throw var7;
         }
      }

      this.successful = this.connection.getResponseCode() < 400;
      String encoding = this.connection.getHeaderField("Content-Encoding");
      if (this.config.getMaxResponseSize() > 0) {
         in = new LimitingInputStream(this.config.getMaxResponseSize(), (InputStream)in);
      }

      if ("gzip".equals(encoding)) {
         in = new GZIPInputStream((InputStream)in);
      }

      if (this.config.hasMessageHandlers() || this.config.isTraceMessage()) {
         byte[] bytes = FileUtil.toBytes((InputStream)in);
         in = new ByteArrayInputStream(bytes);
         if (this.config.hasMessageHandlers()) {
            Iterator it = this.config.getMessagerHandlers();

            while(it.hasNext()) {
               MessageHandler handler = (MessageHandler)it.next();
               if (handler instanceof MessageHandlerWithHeaders) {
                  ((MessageHandlerWithHeaders)handler).handleResponse(this.url, bytes, this.connection.getHeaderFields());
               } else {
                  handler.handleResponse(this.url, bytes);
               }
            }
         }

         if (this.config.isTraceMessage()) {
            Map headers = this.connection.getHeaderFields();
            Iterator var9 = headers.entrySet().iterator();

            while(var9.hasNext()) {
               Map.Entry header = (Map.Entry)var9.next();
               this.config.getTraceStream().print(header.getKey());
               this.config.getTraceStream().print("=");
               this.config.getTraceStream().println(header.getValue());
            }

            this.config.teeInputStream(bytes);
         }
      }

      return (InputStream)in;
   }

   public boolean isSuccessful() {
      return this.successful;
   }
}
