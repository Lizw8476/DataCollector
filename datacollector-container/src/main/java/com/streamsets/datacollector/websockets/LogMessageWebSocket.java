package com.streamsets.datacollector.websockets;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.log.LogUtils;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.pipeline.lib.parser.shaded.org.aicer.grok.util.Grok;
import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.io.input.Tailer;
import org.apache.commons.io.input.TailerListener;
import org.apache.commons.io.input.TailerListenerAdapter;
import org.eclipse.jetty.websocket.api.Session;
import org.eclipse.jetty.websocket.api.WebSocketAdapter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class LogMessageWebSocket extends WebSocketAdapter {
   public static final String TYPE = "log";
   private static final Logger LOG = LoggerFactory.getLogger(LogMessageWebSocket.class);
   public static final String MAX_LOGTAIL_CONCURRENT_REQUESTS_KEY = "max.logtail.concurrent.requests";
   public static final int MAX_LOGTAIL_CONCURRENT_REQUESTS_DEFAULT = 5;
   private static volatile int logTailClients;
   private final Configuration config;
   private String logFile;
   private Tailer tailer = null;
   private final Grok logFileGrok;

   public LogMessageWebSocket(Configuration config, RuntimeInfo runtimeInfo) {
      this.config = config;

      try {
         this.logFile = LogUtils.getLogFile(runtimeInfo);
         this.logFileGrok = LogUtils.getLogGrok(runtimeInfo, false);
      } catch (Exception var4) {
         throw new RuntimeException(var4);
      }
   }

   public void onWebSocketConnect(final Session session) {
      super.onWebSocketConnect(session);
      Class var2 = LogMessageWebSocket.class;
      synchronized(LogMessageWebSocket.class) {
         int maxClients = this.config.get("max.logtail.concurrent.requests", 5);
         if (logTailClients >= maxClients) {
            session.close(1000, "Maximum concurrent connections reached");
            return;
         }

         ++logTailClients;
      }

      TailerListener listener = new TailerListenerAdapter() {
         public void handle(String line) {
            try {
               Map namedGroupToValuesMap = LogMessageWebSocket.this.logFileGrok.extractNamedGroups(line);
               if (namedGroupToValuesMap == null) {
                  namedGroupToValuesMap = new HashMap();
                  ((Map)namedGroupToValuesMap).put("exceptionMessagePart", line);
               }

               ObjectMapper objectMapper = ObjectMapperFactory.get();
               String logDataJson = objectMapper.writer().writeValueAsString(namedGroupToValuesMap);
               session.getRemote().sendString(logDataJson);
            } catch (IOException var5) {
               LogMessageWebSocket.LOG.warn("Error while sending log line through WebSocket message, {}", var5.toString(), var5);
            }

         }

         public void fileNotFound() {
            LogMessageWebSocket.LOG.warn("Log file '{}' does not exist", LogMessageWebSocket.this.logFile);
         }

         public void handle(Exception ex) {
            LogMessageWebSocket.LOG.warn("Error while trying to read log file '{}': {}", new Object[]{LogMessageWebSocket.this.logFile, ex.toString(), ex});
         }
      };
      this.tailer = new Tailer(new File(this.logFile), listener, 100L, true, true);
      Thread thread = new Thread(this.tailer, "LogMessageWebSocket-tailLog");
      thread.setDaemon(true);
      thread.start();
   }

   public void onWebSocketClose(int statusCode, String reason) {
      super.onWebSocketClose(statusCode, reason);
      if (this.tailer != null) {
         this.tailer.stop();
      }

      --logTailClients;
      --SDCWebSocketServlet.webSocketClients;
   }

   public void onWebSocketError(Throwable cause) {
      super.onWebSocketError(cause);
      LOG.warn("LogMessageWebSocket error: {}", cause.toString(), cause);
      if (this.tailer != null) {
         this.tailer.stop();
      }

      --SDCWebSocketServlet.webSocketClients;
   }
}
