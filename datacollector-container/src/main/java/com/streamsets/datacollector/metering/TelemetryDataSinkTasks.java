package com.streamsets.datacollector.metering;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.usagestats.AbstractStatsCollectorTask;
import com.streamsets.datacollector.usagestats.StatsBean;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.RestClient;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.apache.commons.io.IOUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class TelemetryDataSinkTasks {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractStatsCollectorTask.class);
   protected static final ObjectMapper OBJECT_MAPPER = ObjectMapperFactory.get();
   private static final String TELEMETRY_STATS_FILE = "stats.json";
   public String GET_URL_ENDPOINT = "usage.reporting.getTelemetryUrlEndpoint";
   public String GET_URL_ENDPOINT_DEFAULT = "https://telemetry.streamsets.com/getTelemetryUrl";
   public String REPORTING_FOR_SNAPSHOT_BUILDS = "usage.reporting.getTelemetryUrlEndpoint.collectSnapshotBuilds";
   public String USE_TEST_BUCKET = "usage.reporting.getTelemetryUrlEndpoint.useTestBucket";
   public boolean USE_TEST_BUCKET_DEFAULT = false;
   @VisibleForTesting
   public static final String GET_TELEMETRY_URL_ARG_CLIENT_ID = "client_id";
   @VisibleForTesting
   public static final String GET_TELEMETRY_URL_ARG_EXTENSION = "extension";
   @VisibleForTesting
   public static final String GET_TELEMETRY_URL_ARG_EXTENSION_JSON = "json";
   @VisibleForTesting
   public static final String GET_TELEMETRY_URL_ARG_TEST_BUCKET = "test_bucket";
   @VisibleForTesting
   public static final String TELEMETRY_URL_KEY = "url";
   public static final long PERIOD_OF_TIME_TO_KEEP_STATS_IN_MILLIS;
   private final RuntimeInfo runtimeInfo;
   private final Configuration config;

   public TelemetryDataSinkTasks(RuntimeInfo runtimeInfo, Configuration config) {
      this.runtimeInfo = runtimeInfo;
      this.config = config;
   }

   public Consumer<DataSink> getReader() {
      return (dataSink) -> {
         File statsFile = new File(this.runtimeInfo.getDataDir(), "stats.json");
         if (statsFile.exists()) {
            DataStore ds = new DataStore(statsFile);

            try {
               InputStream is = ds.getInputStream();

               try {
                  ObjectMapper mapper = ObjectMapperFactory.get();
                  List telemetryData = (List)mapper.readValue(is, mapper.getTypeFactory().constructParametricType(List.class, new Class[]{StatsBean.class}));
                  dataSink.seed(telemetryData);
               } catch (Throwable var11) {
                  if (is != null) {
                     try {
                        is.close();
                     } catch (Throwable var10) {
                        var11.addSuppressed(var10);
                     }
                  }

                  throw var11;
               }

               if (is != null) {
                  is.close();
               }
            } catch (IOException var14) {
               IOException ex = var14;

               try {
                  InputStream isx = ds.getInputStream();

                  try {
                     ObjectMapper mapperx = ObjectMapperFactory.get();
                     Map telemetryDatax = (Map)mapperx.readValue(isx, Map.class);
                     if (!telemetryDatax.containsKey("collectedStats")) {
                        throw new TelemetryException(ex);
                     }

                     List<StatsBean> collectedStats = mapperx.convertValue(telemetryDatax.get("collectedStats"), new TypeReference<List<StatsBean>>() {
                     });
                     dataSink.seed(collectedStats);
                  } catch (Throwable var12) {
                     if (isx != null) {
                        try {
                           isx.close();
                        } catch (Throwable var9) {
                           var12.addSuppressed(var9);
                        }
                     }

                     throw var12;
                  }

                  if (isx != null) {
                     isx.close();
                  }
               } catch (IOException var13) {
                  throw new TelemetryException(var14);
               }
            }
         }

      };
   }

   public Function<List<StatsBean>, List<StatsBean>> getPurger(long currentTimeMillis) {
      return (statsBeanList) -> {
         return statsBeanList.stream().filter((s) -> {
            return currentTimeMillis - s.getEndTime() <= PERIOD_OF_TIME_TO_KEEP_STATS_IN_MILLIS;
         }).collect(Collectors.toCollection(ArrayList::new));
      };
   }

   public Function<List<StatsBean>, List<StatsBean>> setAsReported() {
      return (statsBeanList) -> {
         statsBeanList.forEach((s) -> {
            s.setReported();
         });
         return statsBeanList;
      };
   }

   public Consumer<List<StatsBean>> getReporter(String sdcId, String buildInfoVersion) {
      return (statsBeanList) -> {
         List statsToReport = (List)statsBeanList.stream().filter((s) -> {
            return !s.isReported();
         }).collect(Collectors.toList());
         this.reportStats(statsToReport, sdcId, buildInfoVersion);
      };
   }

   protected void reportStats(List stats, String sdcId, String buildInfoVersion) {
      boolean reported = false;
      String getTelemetryUrlEndpoint = this.config.get(this.GET_URL_ENDPOINT, this.GET_URL_ENDPOINT_DEFAULT);
      if (this.isTelemetryEnabled(getTelemetryUrlEndpoint, buildInfoVersion)) {
         try {
            URL getTelemetryUrl = new URL(getTelemetryUrlEndpoint);
            String baseUrl = getTelemetryUrlEndpoint.substring(0, getTelemetryUrlEndpoint.length() - getTelemetryUrl.getPath().length());
            RestClient client = RestClient.builder(baseUrl).json(true).name(sdcId).path(getTelemetryUrl.getPath()).build();
            ImmutableMap.Builder argsMapBuilder = ImmutableMap.builder();
            argsMapBuilder.put("client_id", sdcId);
            argsMapBuilder.put("extension", "json");
            if (this.config.get(this.USE_TEST_BUCKET, this.USE_TEST_BUCKET_DEFAULT)) {
               argsMapBuilder.put("test_bucket", "True");
            }

            RestClient.Response response = this.postToGetTelemetryUrl(client, argsMapBuilder.build());
            if (response.successful()) {
               Map<String, Object> responseData = response.getData(new TypeReference<Map<String, Object>>() {
               });
               String uploadUrlString = (String)responseData.get("url");
               if (null != uploadUrlString) {
                  reported = this.uploadToUrl(stats, uploadUrlString);
               } else {
                  LOG.warn("Unable to get telemetry URL from endpoint {}, url missing from responseData {}", getTelemetryUrlEndpoint, responseData);
               }
            } else {
               LOG.warn("Unable to get telemetry URL from endpoint {}, response code: {}", getTelemetryUrlEndpoint, response.getStatus());
            }
         } catch (Exception var13) {
            LOG.warn("Usage reporting failed. Error: {}", var13.getMessage(), var13);
         }
      } else {
         LOG.debug("Reporting disabled");
         reported = true;
      }

      if (!reported) {
         throw new TelemetryException("Data not reported");
      }
   }

   private boolean isTelemetryEnabled(String getTelemetryUrlEndpoint, String buildInfoVersion) {
      if (!getTelemetryUrlEndpoint.startsWith("http")) {
         return false;
      } else {
         return !buildInfoVersion.endsWith("-SNAPSHOT") || this.config.get(this.REPORTING_FOR_SNAPSHOT_BUILDS, false);
      }
   }

   @VisibleForTesting
   public RestClient.Response postToGetTelemetryUrl(RestClient client, Object data) throws IOException {
      return client.post(data);
   }

   @VisibleForTesting
   public HttpURLConnection getHttpURLConnection(URL uploadUrl) throws IOException {
      return (HttpURLConnection)uploadUrl.openConnection();
   }

   private boolean uploadToUrl(List stats, String uploadUrlString) throws IOException {
      boolean reported = false;
      LOG.debug("Uploading {} stats to url {}", stats.size(), uploadUrlString);
      URL uploadUrl = new URL(uploadUrlString);
      HttpURLConnection connection = this.getHttpURLConnection(uploadUrl);
      connection.setDoInput(true);
      connection.setDoOutput(true);
      connection.setRequestMethod("PUT");
      OutputStreamWriter out = new OutputStreamWriter(connection.getOutputStream());
      OBJECT_MAPPER.writeValue(out, stats);
      out.close();
      int responseCode = connection.getResponseCode();
      if (responseCode == 200) {
         reported = true;
      } else {
         LOG.warn("Failed to upload to url {} with code {} and message: {} and stream: {}", new Object[]{uploadUrlString, responseCode, connection.getResponseMessage(), IOUtils.toString(connection.getInputStream())});
         connection.getInputStream().close();
      }

      return reported;
   }

   public Consumer<List<StatsBean>> getWriter() {
      return (statsBeanList) -> {
         File statsFile = new File(this.runtimeInfo.getDataDir(), "stats.json");
         if (!statsBeanList.isEmpty()) {
            DataStore ds = new DataStore(statsFile);

            try {
               OutputStream os = ds.getOutputStream();

               try {
                  ObjectMapperFactory.get().writeValue(os, statsBeanList);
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
               throw new TelemetryException(var14);
            } finally {
               ds.release();
            }
         }

      };
   }

   static {
      PERIOD_OF_TIME_TO_KEEP_STATS_IN_MILLIS = TimeUnit.DAYS.toMillis(90L);
   }
}
