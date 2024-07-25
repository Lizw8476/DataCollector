package com.streamsets.pipeline.stage.origin.omniture;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.io.IOException;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.ws.rs.client.AsyncInvoker;
import javax.ws.rs.client.Client;
import javax.ws.rs.client.ClientBuilder;
import javax.ws.rs.client.Entity;
import javax.ws.rs.client.WebTarget;
import javax.ws.rs.core.Response;
import org.glassfish.jersey.apache.connector.ApacheConnectorProvider;
import org.glassfish.jersey.client.ClientConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

class OmniturePollingConsumer implements Runnable {
   private static final Logger LOG = LoggerFactory.getLogger(OmniturePollingConsumer.class);
   private static final String WSSE_HEADER = "X-WSSE";
   private WebTarget queueResource;
   private WebTarget getResource;
   private final String reportDescription;
   private final long responseTimeoutMillis;
   private final CredentialValue username;
   private final CredentialValue sharedSecret;
   private final BlockingQueue entityQueue;
   private volatile boolean stop = false;

   public OmniturePollingConsumer(String resourceUrl, String reportDescription, long responseTimeoutMillis, CredentialValue username, CredentialValue sharedSecret, BlockingQueue entityQueue, boolean useProxy, String proxyUri, String proxyUsername, String proxyPassword) {
      this.responseTimeoutMillis = responseTimeoutMillis;
      this.username = username;
      this.sharedSecret = sharedSecret;
      this.reportDescription = reportDescription;
      this.entityQueue = entityQueue;
      ClientConfig config = new ClientConfig();
      if (useProxy) {
         this.configureProxy(config, proxyUri, proxyUsername, proxyPassword);
      }

      Client client = ClientBuilder.newClient(config);
      this.queueResource = client.target(resourceUrl + "?method=Report.Queue");
      this.getResource = client.target(resourceUrl + "?method=Report.Get");
   }

   private void configureProxy(ClientConfig config, String proxyUri, String username, String password) {
      config.property("jersey.config.client.proxy.uri", proxyUri);
      if (username != null && !username.isEmpty()) {
         config.property("jersey.config.client.proxy.username", username);
      }

      if (password != null && !password.isEmpty()) {
         config.property("jersey.config.client.proxy.password", password);
      }

      config.connectorProvider(new ApacheConnectorProvider());
   }

   public void run() {
      try {
         int reportId = this.queueReport();
         this.getReport(reportId);
         LOG.debug("HTTP stream consumer closed.");
      } catch (ExecutionException | InterruptedException var2) {
         LOG.warn(Errors.OMNITURE_01.getMessage(), var2.toString(), var2);
      } catch (TimeoutException var3) {
         LOG.warn("HTTP request future timed out", var3.toString(), var3);
      } catch (IOException var4) {
         LOG.warn("HTTP request failed", var4.toString(), var4);
      } catch (StageException var5) {
         LOG.warn("Error while generating report", var5);
      }

   }

   public int queueReport() throws IOException, InterruptedException, ExecutionException, TimeoutException, StageException {
      AsyncInvoker asyncInvoker = this.queueResource.request().header("X-WSSE", OmnitureAuthUtil.getHeader(this.username.get(), this.sharedSecret.get())).async();
      LOG.debug("Queueing report using URL {} with description {}", this.queueResource.getUri().toURL().toString(), this.reportDescription);
      Future responseFuture = asyncInvoker.post(Entity.json(this.reportDescription));
      Response response = (Response)responseFuture.get(this.responseTimeoutMillis, TimeUnit.MILLISECONDS);
      if (response == null) {
         LOG.error("Failed to get response using URL {}", this.queueResource.getUri().toURL().toString());
         throw new StageException(Errors.OMNITURE_01, new Object[]{"HTTP response was null"});
      } else {
         LOG.debug("Received response: status {}", response.getStatus());
         ObjectMapper mapper = new ObjectMapper();
         String json = (String)response.readEntity(String.class);
         LOG.trace("Response JSON: {}", json);
         JsonNode root = mapper.readTree(json);
         if (root == null) {
            LOG.error("Invalid JSON in response: {}", json);
            throw new StageException(Errors.OMNITURE_01, new Object[]{json});
         } else if (root.has("error")) {
            throw new StageException(Errors.OMNITURE_01, new Object[]{root.get("error_description").asText()});
         } else {
            LOG.info("Omniture report queued");
            return root.get("reportID").asInt();
         }
      }
   }

   public void getReport(int reportId) throws InterruptedException, ExecutionException, TimeoutException, IOException, StageException {
      int waitTime = 1000;
      Response response = null;

      while(!this.stop) {
         AsyncInvoker asyncInvoker = this.getResource.request().header("X-WSSE", OmnitureAuthUtil.getHeader(this.username.get(), this.sharedSecret.get())).async();
         LOG.debug("Getting report using URL {} with report ID {}", this.getResource.getUri().toURL().toString(), reportId);
         Future responseFuture = asyncInvoker.post(Entity.json("{ \"reportID\": " + reportId + " }"));
         response = (Response)responseFuture.get(this.responseTimeoutMillis, TimeUnit.MILLISECONDS);
         String input = (String)response.readEntity(String.class);
         ObjectMapper mapper = new ObjectMapper();
         JsonNode root = mapper.readTree(input);
         if (!root.has("error")) {
            boolean accepted = this.entityQueue.offer(input, this.responseTimeoutMillis, TimeUnit.MILLISECONDS);
            if (!accepted) {
               LOG.warn("Response buffer full, dropped record.");
            }
            break;
         }

         if (!root.get("error").textValue().equals("report_not_ready")) {
            throw new StageException(Errors.OMNITURE_02, new Object[]{root.get("error").get("error_description").asText()});
         }

         waitTime *= 2;
         LOG.info("Report not available. Sleeping for {} seconds", waitTime / 1000);
         Thread.sleep((long)waitTime);
      }

      response.close();
   }

   public void stop() {
      this.stop = true;
   }
}
