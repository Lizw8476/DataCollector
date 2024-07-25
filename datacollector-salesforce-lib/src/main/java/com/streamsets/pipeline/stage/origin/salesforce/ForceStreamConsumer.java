package com.streamsets.pipeline.stage.origin.salesforce;

import com.sforce.soap.partner.PartnerConnection;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.lib.salesforce.Errors;
import com.streamsets.pipeline.lib.salesforce.ForceSourceConfigBean;
import com.streamsets.pipeline.lib.salesforce.ForceUtils;
import java.net.MalformedURLException;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.apache.commons.lang3.StringUtils;
import org.cometd.bayeux.Message;
import org.cometd.bayeux.client.ClientSession;
import org.cometd.bayeux.client.ClientSessionChannel;
import org.cometd.client.BayeuxClient;
import org.cometd.client.BayeuxClient.State;
import org.cometd.client.transport.ClientTransport;
import org.cometd.client.transport.LongPollingTransport;
import org.eclipse.jetty.client.HttpClient;
import org.eclipse.jetty.client.api.Request;
import org.eclipse.jetty.http.HttpHeader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class ForceStreamConsumer {
   private static final Logger LOG = LoggerFactory.getLogger(ForceStreamConsumer.class);
   private static final String REPLAY_ID_EXPIRED = "400::The replayId \\{\\d+} you provided was invalid.  Please provide a valid ID, -2 to replay all events, or -1 to replay only new events.";
   private static final String TOPIC_PATH = "/topic/";
   private static final String EVENT_PATH = "/event/";
   private static final String CDC_PATH = "/data/";
   public static final String CHANGE_EVENTS = "ChangeEvents";
   public static final String CHANGE_EVENT = "ChangeEvent";
   private final BlockingQueue messageQueue;
   private static final int CONNECTION_TIMEOUT = 20000;
   private static final int READ_TIMEOUT = 120000;
   private final PartnerConnection connection;
   private final String bayeuxChannel;
   private final String streamingEndpointPath;
   private final ForceSourceConfigBean conf;
   private final int subscribeTimeout;
   private final int handshakeTimeout;
   private HttpClient httpClient;
   private BayeuxClient client;
   private Pattern replayIdExpiredPattern = Pattern.compile("400::The replayId \\{\\d+} you provided was invalid.  Please provide a valid ID, -2 to replay all events, or -1 to replay only new events.");
   private AtomicBoolean subscribed = new AtomicBoolean(false);
   private ClientSession.Extension forceReplayExtension;

   public ForceStreamConsumer(BlockingQueue messageQueue, PartnerConnection connection, ForceSourceConfigBean conf) {
      this.conf = conf;
      this.messageQueue = messageQueue;
      this.connection = connection;
      switch (conf.subscriptionType) {
         case PUSH_TOPIC:
            this.bayeuxChannel = "/topic/" + conf.pushTopic;
            break;
         case PLATFORM_EVENT:
            this.bayeuxChannel = "/event/" + conf.platformEvent;
            break;
         case CDC:
            if (StringUtils.isEmpty(conf.cdcObject)) {
               this.bayeuxChannel = "/data/ChangeEvents";
            } else if (conf.cdcObject.endsWith("__c")) {
               this.bayeuxChannel = "/data/" + conf.cdcObject.substring(0, conf.cdcObject.length() - 3) + "__" + "ChangeEvent";
            } else {
               this.bayeuxChannel = "/data/" + conf.cdcObject + "ChangeEvent";
            }
            break;
         default:
            this.bayeuxChannel = null;
      }

      String streamingEndpointPrefix = conf.connection.apiVersion.equals("36.0") ? "/cometd/replay/" : "/cometd/";
      this.streamingEndpointPath = streamingEndpointPrefix + conf.connection.apiVersion;
      this.subscribeTimeout = conf.connection.subscribeTimeout * 1000;
      this.handshakeTimeout = conf.connection.handshakeTimeout * 1000;
   }

   private boolean isReplayIdExpired(String message) {
      Matcher matcher = this.replayIdExpiredPattern.matcher(message);
      return matcher.find();
   }

   private ClientSession.Extension getForceReplayExtension(long replayId) {
      Map replayMap = new HashMap();
      replayMap.put(this.bayeuxChannel, replayId);
      return new ForceReplayExtension(replayMap, this.messageQueue);
   }

   public void subscribeForNotifications(String offset) throws InterruptedException {
      LOG.info("Subscribing for channel: " + this.bayeuxChannel);
      if (this.forceReplayExtension != null) {
         this.client.removeExtension(this.forceReplayExtension);
      }

      long replayId = Long.valueOf(offset.substring(offset.indexOf(58) + 1));
      this.forceReplayExtension = this.getForceReplayExtension(replayId);
      this.client.addExtension(this.forceReplayExtension);
      this.client.getChannel(this.bayeuxChannel).subscribe(new ClientSessionChannel.MessageListener() {
         public void onMessage(ClientSessionChannel channel, Message message) {
            ForceStreamConsumer.LOG.info("Placing message on queue: {}", message);

            try {
               ForceStreamConsumer.this.messageQueue.put(message);
            } catch (InterruptedException var4) {
               ForceStreamConsumer.LOG.error(Errors.FORCE_10.getMessage(), var4);
               Thread.currentThread().interrupt();
            }

         }
      });
      long start = System.currentTimeMillis();

      while(!this.subscribed.get() && System.currentTimeMillis() - start < (long)this.subscribeTimeout) {
         Thread.sleep(1000L);
      }

   }

   public void start() throws StageException {
      LOG.info("Running streaming client");

      try {
         this.client = this.makeClient();
         this.connect();
      } catch (Exception var2) {
         LOG.error("Exception making client", var2.toString(), var2);
         throw new StageException(Errors.FORCE_09, new Object[]{var2});
      }
   }

   private void connect() throws StageException {
      this.client.getChannel("/meta/handshake").addListener(new ClientSessionChannel.MessageListener() {
         public void onMessage(ClientSessionChannel channel, Message message) {
            ForceStreamConsumer.LOG.info("[CHANNEL:META_HANDSHAKE]: " + message);

            try {
               ForceStreamConsumer.this.messageQueue.put(message);
            } catch (InterruptedException var4) {
               ForceStreamConsumer.LOG.error(Errors.FORCE_10.getMessage(), var4);
               Thread.currentThread().interrupt();
            }

         }
      });
      this.client.getChannel("/meta/connect").addListener(new ClientSessionChannel.MessageListener() {
         public void onMessage(ClientSessionChannel channel, Message message) {
            ForceStreamConsumer.LOG.info("[CHANNEL:META_CONNECT]: " + message);

            try {
               ForceStreamConsumer.this.messageQueue.put(message);
            } catch (InterruptedException var4) {
               ForceStreamConsumer.LOG.error(Errors.FORCE_10.getMessage(), var4);
               Thread.currentThread().interrupt();
            }

         }
      });
      this.client.getChannel("/meta/subscribe").addListener(new ClientSessionChannel.MessageListener() {
         public void onMessage(ClientSessionChannel channel, Message message) {
            ForceStreamConsumer.LOG.info("[CHANNEL:META_SUBSCRIBE]: " + message);
            if (!message.isSuccessful()) {
               String error = (String)message.get("error");
               if (error != null) {
                  try {
                     if (ForceStreamConsumer.this.isReplayIdExpired(error)) {
                        ForceStreamConsumer.LOG.info("Event ID was not available. Subscribing for available events.");
                        ForceStreamConsumer.this.subscribeForNotifications("eventId:-2");
                        return;
                     }

                     ForceStreamConsumer.this.messageQueue.put(message);
                  } catch (InterruptedException var5) {
                     ForceStreamConsumer.LOG.error(Errors.FORCE_10.getMessage(), var5);
                     Thread.currentThread().interrupt();
                  }
               }
            }

            ForceStreamConsumer.this.subscribed.set(true);
         }
      });
      this.client.handshake();
      LOG.info("Waiting for handshake");
      boolean handshaken = this.client.waitFor((long)this.handshakeTimeout, State.CONNECTED, new BayeuxClient.State[0]);
      if (!handshaken) {
         LOG.error("Failed to handshake: " + this.client);
         throw new StageException(Errors.FORCE_09, new Object[]{"Timed out waiting for handshake"});
      }
   }

   private BayeuxClient makeClient() throws Exception {
      this.httpClient = new HttpClient(ForceUtils.makeSslContextFactory(this.conf));
      this.httpClient.setConnectTimeout(20000L);
      this.httpClient.setIdleTimeout(120000L);
      if (this.conf.connection.useProxy) {
         ForceUtils.setProxy(this.httpClient, this.conf);
      }

      this.httpClient.start();
      final String sessionid = this.connection.getConfig().getSessionId();
      String soapEndpoint = this.connection.getConfig().getServiceEndpoint();
      String endpoint = soapEndpoint.substring(0, soapEndpoint.indexOf("/services/Soap/"));
      LOG.info("Server URL: {} ", endpoint);
      LOG.info("Session ID: {}", sessionid);
      Map options = new HashMap();
      options.put("maxNetworkDelay", 120000);
      options.put("maxBufferSize", this.conf.streamingBufferSize);
      LongPollingTransport transport = new LongPollingTransport(options, this.httpClient) {
         protected void customize(Request request) {
            super.customize(request);
            request.header(HttpHeader.AUTHORIZATION, "OAuth " + sessionid);
         }
      };
      String streamingEndpoint = this.salesforceStreamingEndpoint(endpoint);
      LOG.info("Streaming Endpoint: {}", streamingEndpoint);
      return new BayeuxClient(streamingEndpoint, transport, new ClientTransport[0]);
   }

   public void stop() throws Exception {
      this.disconnect();
      this.httpClient.stop();
   }

   private void disconnect() {
      this.client.getChannel(this.bayeuxChannel).unsubscribe();
      this.client.disconnect();
      boolean disconnected = this.client.waitFor(10000L, State.DISCONNECTED, new BayeuxClient.State[0]);
      LOG.info("Bayeux client disconnected: {}", disconnected);
   }

   public void restart() throws StageException {
      this.disconnect();
      this.connect();
   }

   private String salesforceStreamingEndpoint(String endpoint) throws MalformedURLException {
      return (new URL(endpoint + this.streamingEndpointPath)).toExternalForm();
   }
}
