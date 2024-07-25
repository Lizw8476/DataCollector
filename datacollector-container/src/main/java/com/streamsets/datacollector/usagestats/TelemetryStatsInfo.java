package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.core.type.TypeReference;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Preconditions;
import com.google.common.collect.ImmutableMap;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metering.DataSink;
import com.streamsets.datacollector.metering.TelemetryDataSinkTasks;
import com.streamsets.datacollector.metering.TelemetryException;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.lib.security.http.RestClient;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.List;
import java.util.Map;
import org.apache.commons.io.IOUtils;

public class TelemetryStatsInfo extends AbstractStatsInfo {
   public String GET_URL_ENDPOINT = "usage.reporting.getTelemetryUrlEndpoint";
   public String GET_URL_ENDPOINT_DEFAULT = "https://telemetry.streamsets.com/getTelemetryUrl";
   public String REPORTING_FOR_SNAPSHOT_BUILDS = "usage.reporting.getTelemetryUrlEndpoint.collectSnapshotBuilds";
   public String USE_TEST_BUCKET = "usage.reporting.getTelemetryUrlEndpoint.useTestBucket";
   public boolean USE_TEST_BUCKET_DEFAULT = false;
   @VisibleForTesting
   static final String GET_TELEMETRY_URL_ARG_CLIENT_ID = "client_id";
   @VisibleForTesting
   static final String GET_TELEMETRY_URL_ARG_EXTENSION = "extension";
   @VisibleForTesting
   static final String GET_TELEMETRY_URL_ARG_EXTENSION_JSON = "json";
   @VisibleForTesting
   static final String GET_TELEMETRY_URL_ARG_TEST_BUCKET = "test_bucket";
   @VisibleForTesting
   static final String TELEMETRY_URL_KEY = "url";
   @VisibleForTesting
   static final String TELEMETRY_REPORT_INTERVAL_SECONDS = "usage.reporting.period.seconds";
   @VisibleForTesting
   static final int TELEMETRY_REPORT_INTERVAL_SECONDS_DEFAULT = 86400;
   private final long reportIntervalSeconds;
   private DataSink collectedStats = DataSink.getSimpleSink(StatsBean.class);
   private TelemetryDataSinkTasks telemetryDataSinkTasks;
   private TelemetryStatsBeanSnapshot telemetryStatsBeanSnapshot = new TelemetryStatsBeanSnapshot();
   private StatsBean firstNotReported;

   public TelemetryStatsInfo(RuntimeInfo runtimeInfo, Configuration config) {
      this.telemetryDataSinkTasks = new TelemetryDataSinkTasks(runtimeInfo, config);
      this.reportIntervalSeconds = config == null ? 86400L : (long)Math.min(86400, config.get("usage.reporting.period.seconds", 86400));
   }

   @VisibleForTesting
   public DataSink getCollectedStats() {
      return this.collectedStats;
   }

   @VisibleForTesting
   TelemetryDataSinkTasks getTelemetryDataSinkTasks() {
      return this.telemetryDataSinkTasks;
   }

   @VisibleForTesting
   void setTelemetryDataSinkTasks(TelemetryDataSinkTasks telemetryDataSinkTasks) {
      this.telemetryDataSinkTasks = telemetryDataSinkTasks;
   }

   public AbstractStatsBeanSnapshot getStatsBeanSnapshot() {
      return this.telemetryStatsBeanSnapshot;
   }

   public void setStatsBeanSnapshot(AbstractStatsBeanSnapshot statsBeanSnapshot) {
      this.telemetryStatsBeanSnapshot = (TelemetryStatsBeanSnapshot)statsBeanSnapshot;
   }

   public void collectSnapshot() {
      this.doWithLock(() -> {
         StatsBean snapshot = this.getStatsBeanSnapshot().getSnapshot();
         this.collectedStats.add(snapshot);
         if (this.firstNotReported == null) {
            this.firstNotReported = snapshot;
         }

         this.getStatsBeanSnapshot().clearSnapshot();
      }, true);
   }

   protected StatsBean getFirstNotReported() {
      return this.firstNotReported;
   }

   protected boolean reportStats(String rawStats) {
      String sdcId;
      String rawStatsToUpload;
      try {
         Object deserializedStats = this.OBJECT_MAPPER.readValue(rawStats, Object.class);
         List rawEntries;
         if (deserializedStats instanceof List) {
            rawEntries = (List)deserializedStats;
            rawStatsToUpload = rawStats;
         } else {
            Map rawStatsInfo = (Map)deserializedStats;
            if (!rawStatsInfo.containsKey("collectedStats")) {
               if (!rawStatsInfo.containsKey("stats")) {
                  throw new IllegalArgumentException("No stats provided. Make sure Usage Statistics is enabled, and the argument is an API stats object, StatsInfo (stats.json), or a JSON array of StateBeans.");
               }

               rawStatsInfo = (Map)rawStatsInfo.get("stats");
            }

            Preconditions.checkArgument(rawStatsInfo.containsKey("collectedStats"), "Argument must be an API stats object, StatsInfo (stats.json), or a JSON array of StateBeans.");
            rawEntries = (List)rawStatsInfo.get("collectedStats");
            rawStatsToUpload = this.OBJECT_MAPPER.writeValueAsString(rawEntries);
         }

         if (rawEntries.isEmpty()) {
            return true;
         }

         Preconditions.checkArgument(((Map)rawEntries.get(0)).containsKey("sdcId"), "stats must have an sdcId");
         sdcId = (String)((Map)rawEntries.get(0)).get("sdcId");
      } catch (IOException var14) {
         throw new RuntimeException(var14);
      }

      boolean reported = false;
      String getTelemetryUrlEndpoint = this.getConfig().get(this.GET_URL_ENDPOINT, this.GET_URL_ENDPOINT_DEFAULT);
      if (this.isTelemetryEnabled(getTelemetryUrlEndpoint)) {
         try {
            URL getTelemetryUrl = new URL(getTelemetryUrlEndpoint);
            String baseUrl = getTelemetryUrlEndpoint.substring(0, getTelemetryUrlEndpoint.length() - getTelemetryUrl.getPath().length());
            RestClient client = RestClient.builder(baseUrl).json(true).name(sdcId).path(getTelemetryUrl.getPath()).build();
            ImmutableMap.Builder argsMapBuilder = ImmutableMap.builder();
            argsMapBuilder.put("client_id", sdcId);
            argsMapBuilder.put("extension", "json");
            if (this.getConfig().get(this.USE_TEST_BUCKET, this.USE_TEST_BUCKET_DEFAULT)) {
               argsMapBuilder.put("test_bucket", "True");
            }

            RestClient.Response response = this.postToGetTelemetryUrl(client, argsMapBuilder.build());
            if (response.successful()) {
               Map<String, Object> responseData = response.getData(new TypeReference<Map<String, Object>>() {
               });
               String uploadUrlString = (String)responseData.get("url");
               if (null != uploadUrlString) {
                  reported = this.uploadToUrl(rawStatsToUpload, uploadUrlString);
               } else {
                  this.LOG.warn("Unable to get telemetry URL from endpoint {}, url missing from responseData {}", getTelemetryUrlEndpoint, responseData);
               }
            } else {
               this.LOG.warn("Unable to get telemetry URL from endpoint {}, response code: {}", getTelemetryUrlEndpoint, response.getStatus());
            }
         } catch (Exception var13) {
            this.LOG.warn("Usage reporting failed. Error: {}", var13.getMessage(), var13);
         }
      } else {
         this.LOG.debug("Reporting disabled");
         reported = true;
      }

      return reported;
   }

   private boolean isTelemetryEnabled(String getTelemetryUrlEndpoint) {
      if (!getTelemetryUrlEndpoint.startsWith("http")) {
         return false;
      } else {
         return !this.getBuildInfoVersion().endsWith("-SNAPSHOT") || this.getConfig().get(this.REPORTING_FOR_SNAPSHOT_BUILDS, false);
      }
   }

   @VisibleForTesting
   protected RestClient.Response postToGetTelemetryUrl(RestClient client, Object data) throws IOException {
      return client.post(data);
   }

   private boolean uploadToUrl(String rawStats, String uploadUrlString) throws IOException {
      boolean reported = false;
      this.LOG.debug("Uploading raw stats of size {} to url {}", rawStats.length(), uploadUrlString);
      URL uploadUrl = new URL(uploadUrlString);
      HttpURLConnection connection = this.getHttpURLConnection(uploadUrl);
      connection.setDoInput(true);
      connection.setDoOutput(true);
      connection.setRequestMethod("PUT");
      OutputStreamWriter out = new OutputStreamWriter(connection.getOutputStream());
      out.write(rawStats);
      out.close();
      int responseCode = connection.getResponseCode();
      if (responseCode == 200) {
         reported = true;
      } else {
         this.LOG.warn("Failed to upload to url {} with code {} and message: {} and stream: {}", new Object[]{uploadUrlString, responseCode, connection.getResponseMessage(), IOUtils.toString(connection.getInputStream())});
         connection.getInputStream().close();
      }

      return reported;
   }

   @VisibleForTesting
   protected HttpURLConnection getHttpURLConnection(URL uploadUrl) throws IOException {
      return (HttpURLConnection)uploadUrl.openConnection();
   }

   public void readCollectedStats() {
      this.telemetryDataSinkTasks.getReader().accept(this.collectedStats);
   }

   public void saveCollectedStats() {
      this.collectedStats.scan(this.telemetryDataSinkTasks.getWriter());
   }

   @VisibleForTesting
   void purgeCollectedStats(Long currentTimeMillis) {
      this.collectedStats.filter(this.telemetryDataSinkTasks.getPurger(currentTimeMillis));
   }

   public void reportCollectedStats() {
      this.collectedStats.scan(this.telemetryDataSinkTasks.getReporter(this.getRuntimeInfoId(), this.getBuildInfoVersion()));
      this.collectedStats.filter(this.telemetryDataSinkTasks.setAsReported());
      this.purgeCollectedStats(System.currentTimeMillis());
   }

   @VisibleForTesting
   public boolean reportStats() {
      boolean reported = true;

      try {
         this.reportCollectedStats();
      } catch (TelemetryException var3) {
         reported = false;
      }

      return reported;
   }

   public TelemetryStatsBeanSnapshot snapshot() {
      TelemetryStatsInfo[] snapshotHolder = new TelemetryStatsInfo[1];
      this.doWithLock(() -> {
         TelemetryStatsInfo snapshot = new TelemetryStatsInfo(null, null);
         snapshot.setStatsBeanSnapshot(this.getStatsBeanSnapshot());
         snapshotHolder[0] = snapshot;
      }, false);
      return (TelemetryStatsBeanSnapshot)snapshotHolder[0].getStatsBeanSnapshot();
   }

   public void reset() {
      super.reset();
      this.doWithLock(() -> {
         this.collectedStats = DataSink.getSimpleSink(StatsBean.class);
      }, true);
   }

   public void clearFirstNotReported() {
      this.firstNotReported = null;
   }

   public long getReportIntervalSeconds() {
      return this.reportIntervalSeconds;
   }
}
