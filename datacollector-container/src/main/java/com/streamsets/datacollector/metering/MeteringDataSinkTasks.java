package com.streamsets.datacollector.metering;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.taser.TaserRequest;
import com.streamsets.datacollector.taser.TaserResponse;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.RestClient;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.Collection;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class MeteringDataSinkTasks {
   protected static final ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.get();
   private static final String METERING_EVENTS_FILE = "meteringEvents.json";
   private static final String METERING_EVENTS_ENDPOINT = "/metering/rest/v4/events";
   public static final String CSP_DEPLOYMENT_ID = "dpm.remote.csp.deployment.id";
   public static final String CSP_ENVIRONMENT_ID = "dpm.remote.csp.environment.id";
   public static final String PROVISIONING_AGENT_DEPLOYMENT_ID = "dpm.remote.deployment.id";
   @VisibleForTesting
   static final String METERING_REPORT_INTERVAL_SECONDS = "usage.reporting.metering.interval.seconds";
   @VisibleForTesting
   static final int METERING_REPORT_INTERVAL_SECONDS_DEFAULT = 300;
   private final RuntimeInfo runtimeInfo;
   private final Configuration config;
   private final String environmentId;
   private final String deploymentId;
   private final String dpmBaseUrl;
   private volatile long reportIntervalSeconds;
   private static final Logger LOG = LoggerFactory.getLogger(AbstractTask.class);

   public MeteringDataSinkTasks(Configuration configuration, RuntimeInfo runtimeInfo) {
      this.runtimeInfo = runtimeInfo;
      this.config = configuration;
      this.dpmBaseUrl = configuration.get("dpm.base.url", "");
      String environmentId = configuration.get("dpm.remote.csp.environment.id", "N/A");
      String deploymentId = configuration.get("dpm.remote.csp.deployment.id", null);
      if (deploymentId == null) {
         environmentId = "provisioningAgent3";
         deploymentId = configuration.get("dpm.remote.deployment.id", "N/A");
      }

      this.environmentId = environmentId;
      this.deploymentId = deploymentId;
      this.reportIntervalSeconds = (long)Math.max(300, this.config.get("usage.reporting.metering.interval.seconds", 300));
   }

   public long getReportIntervalSeconds() {
      return this.reportIntervalSeconds;
   }

   public Runnable getCleaner() {
      return () -> {
         File eventsFile = new File(this.runtimeInfo.getDataDir(), "meteringEvents.json");
         DataStore ds = new DataStore(eventsFile);

         try {
            ds.delete();
         } catch (IOException var4) {
            throw new MeteringException(var4);
         }
      };
   }

   public Consumer<List<MeteringData>> getReader() {
      return (meteringDataList) -> {
         File eventsFile = new File(this.runtimeInfo.getDataDir(), "meteringEvents.json");
         if (eventsFile.exists()) {
            DataStore ds = new DataStore(eventsFile);

            try {
               InputStream is = ds.getInputStream();

               try {
                  ObjectMapper mapper = ObjectMapperFactory.get();
                  meteringDataList.addAll(mapper.readValue(is, new TypeReference<Collection<MeteringData>>() {
                  }));
               } catch (Throwable var8) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var7) {
                        var8.addSuppressed(var7);
                     }
                  }

                  throw var8;
               }

               if (is != null) {
                  is.close();
               }
            } catch (IOException var9) {
               LOG.warn("IO Exception encountered due to {}", var9.getMessage(), var9);
            }
         }

      };
   }

   public Consumer<List<MeteringData>> getReporter() {
      return (meteringDataList) -> {
         meteringDataList.removeIf((i) -> {
            try {
               RestClient client = RestClient.builder(this.dpmBaseUrl).path("/metering/rest/v4/events").appAuthToken(this.runtimeInfo.getAppAuthToken()).componentId(this.runtimeInfo.getId()).build();
               RestClient.Response response = client.post((new TaserRequest()).setData(i.setDeploymentId(this.deploymentId).setEnvironmentId(this.environmentId)));
               if (response.getStatus() >= 500) {
                  LOG.warn("Error submitting metering data for {}, received response code {}", i, response.getStatus());
                  return false;
               }

               if (response.getStatus() >= 400) {
                  LOG.warn("Error submitting metering data for {}, received response code {}", i, response.getStatus());
               } else if (response.successful()) {
                  TaserResponse responseData = response.getData(new TypeReference<TaserResponse>() {
                  });
                  this.reportIntervalSeconds = Math.max(TimeUnit.MINUTES.toSeconds(1L), ((RMeteringDataG)responseData.getData()).getReportInterval());
               }
            } catch (IllegalStateException | IOException var5) {
               LOG.warn("Error submitting metering data for {}", i, var5);
            }

            return true;
         });
      };
   }

   public Consumer<List<MeteringData>> getWriter() {
      return (meteringDataList) -> {
         File eventsFile = new File(this.runtimeInfo.getDataDir(), "meteringEvents.json");
         if (!meteringDataList.isEmpty()) {
            DataStore ds = new DataStore(eventsFile);

            try {
               OutputStream os = ds.getOutputStream();

               try {
                  ObjectMapperFactory.get().writeValue(os, meteringDataList);
                  ds.commit(os);
               } catch (Throwable var13) {
                  if (os != null) {
                     try {
                        os.close();
                     } catch (Throwable var12) {
                        var13.addSuppressed(var12);
                     }
                  }

                  throw var13;
               }

               if (os != null) {
                  os.close();
               }
            } catch (IOException var14) {
               throw new MeteringException(var14);
            } finally {
               ds.release();
            }
         }

      };
   }
}
