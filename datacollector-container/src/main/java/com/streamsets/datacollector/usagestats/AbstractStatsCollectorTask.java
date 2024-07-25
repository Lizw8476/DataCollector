package com.streamsets.datacollector.usagestats;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.common.annotations.VisibleForTesting;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.activation.Activation;
import com.streamsets.datacollector.config.PipelineConfiguration;
import com.streamsets.datacollector.execution.MeteringParameters;
import com.streamsets.datacollector.execution.PipelineStatus;
import com.streamsets.datacollector.execution.PreviewStatus;
import com.streamsets.datacollector.execution.Previewer;
import com.streamsets.datacollector.execution.metering.MeteringParametersImpl;
import com.streamsets.datacollector.io.DataStore;
import com.streamsets.datacollector.json.ObjectMapperFactory;
import com.streamsets.datacollector.main.BuildInfo;
import com.streamsets.datacollector.main.RuntimeInfo;
import com.streamsets.datacollector.metering.MeteringException;
import com.streamsets.datacollector.runner.Pipeline;
import com.streamsets.datacollector.task.AbstractTask;
import com.streamsets.datacollector.util.Configuration;
import com.streamsets.datacollector.util.PipelineDirectoryUtil;
import com.streamsets.datacollector.util.SysInfo;
import com.streamsets.lib.security.http.RestClient;
import com.streamsets.pipeline.api.ErrorCode;
import com.streamsets.pipeline.lib.executor.SafeScheduledExecutorService;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class AbstractStatsCollectorTask extends AbstractTask implements StatsCollector {
   private static final Logger LOG = LoggerFactory.getLogger(AbstractStatsCollectorTask.class);
   public static final String USAGE_PATH_DEFAULT = "/public-rest/v4/usage/datacollector3";
   static final String TEST_ROLL_PERIOD_CONFIG = "stats.rollFrequency.test.minutes";
   static final String TELEMETRY_ROLL_PERIOD_CONFIG = "stats.rollFrequency.hours";
   static final long TELEMETRY_ROLL_PERIOD_CONFIG_MAX = 1L;
   static final String METERING_ROLL_PERIOD_CONFIG = "metering.rollFrequency.minutes";
   static final long METERING_ROLL_PERIOD_CONFIG_MAX;
   static final long METERING_ROLL_PERIOD_CONFIG_MIN;
   private static final long REPORT_STATS_MAX_BACK_OFF_MINUTES;
   static final String TELEMETRY_SNAPSHOT_FILE = "statsSnapshot.json";
   private static final String TELEMETRY_STATS_FILE = "stats.json";
   static final String METERING_SNAPSHOT_FILE = "meteringSnapshot.json";
   private static final String METERING_STATS_FILE = "meteringEvents.json";
   private static final String METERING_PARAMETERS_FILE = "meteringParameters.json";
   static final String METERING_ACTIVE = "metering.reportingV4.enabled";
   private static final boolean METERING_ACTIVE_DEFAULT = false;
   private final BuildInfo buildInfo;
   private final RuntimeInfo runtimeInfo;
   private final Configuration config;
   private long telemetryRollFrequencyMillis;
   private long meteringRollFrequencyMillis;
   private SafeScheduledExecutorService executorService;
   private TelemetryOptIn telemetryOptIn;
   private File telemetrySnapshotFile;
   private File telemetryStatsFile;
   private File meteringSnapshotFile;
   private File meteringStatsFile;
   private final SysInfo sysInfo;
   private final Activation activation;
   private ScheduledFuture futureCollector;
   private ScheduledFuture futureTelemetryReporter;
   private ScheduledFuture futureMeteringReporter;
   private SystemInfo systemInfo;
   private volatile TelemetryStatsInfo telemetryStatsInfo;
   private volatile MeteringStatsInfo meteringStatsInfo;
   private volatile ActiveStats activeStats;
   private boolean meteringActive;

   /** @deprecated */
   @Deprecated
   public AbstractStatsCollectorTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration config, SafeScheduledExecutorService executorService, SysInfo sysInfo) {
      this(buildInfo, runtimeInfo, config, executorService, sysInfo, null);
   }

   public AbstractStatsCollectorTask(BuildInfo buildInfo, RuntimeInfo runtimeInfo, Configuration config, SafeScheduledExecutorService executorService, SysInfo sysInfo, Activation activation) {
      super("StatsCollector");
      this.buildInfo = buildInfo;
      this.runtimeInfo = runtimeInfo;
      this.config = config;
      long rollTelemetryFrequencyConfigMillis = config.get("stats.rollFrequency.test.minutes", -1) <= 0 ? TimeUnit.HOURS.toMillis(config.get("stats.rollFrequency.hours", 1L)) : TimeUnit.MINUTES.toMillis((long)config.get("stats.rollFrequency.test.minutes", 1));
      this.telemetryRollFrequencyMillis = Math.min(TimeUnit.HOURS.toMillis(1L), rollTelemetryFrequencyConfigMillis);
      this.setMeteringRollFrequencyMillis(TimeUnit.MINUTES.toMillis(config.get("metering.rollFrequency.minutes", METERING_ROLL_PERIOD_CONFIG_MAX)));
      this.executorService = executorService;
      this.telemetryOptIn = new TelemetryOptIn(runtimeInfo);
      this.telemetrySnapshotFile = new File(runtimeInfo.getDataDir(), "statsSnapshot.json");
      this.telemetryStatsFile = new File(runtimeInfo.getDataDir(), "stats.json");
      this.meteringSnapshotFile = new File(runtimeInfo.getDataDir(), "meteringSnapshot.json");
      this.meteringStatsFile = new File(runtimeInfo.getDataDir(), "meteringEvents.json");
      this.sysInfo = sysInfo;
      this.activation = activation;
      this.systemInfo = new SystemInfo(this.getBuildInfo(), this.getRuntimeInfo(), this.getSysInfo(), this.getActivation());
      this.telemetryStatsInfo = new TelemetryStatsInfo(runtimeInfo, config);
      List<AbstractStatsExtension> extensions = this.provideStatsExtensions();
      extensions.stream().forEach((e) -> {
         e.setStatsInfo(this.telemetryStatsInfo);
      });
      this.activeStats = new ActiveStats((List)extensions.stream().map(AbstractStatsExtension::snapshotAndPopulateStatsInfo).collect(Collectors.toList()));
      this.activeStats.copyFrom(this.systemInfo.getSystemStats());
      this.activeStats.setStatsInfo(this.telemetryStatsInfo);
   }

   protected abstract List<AbstractStatsExtension> provideStatsExtensions();

   protected final List<AbstractStatsExtension> getStatsExtensions() {
      return this.getActiveStats().getExtensions();
   }

   public ActiveStats getActiveStats() {
      return this.activeStats;
   }

   public void setActiveStats(ActiveStats activeStats) {
      this.activeStats = activeStats;
      activeStats.setStatsInfo(this.getTelemetryStatsInfo());
   }

   @VisibleForTesting
   protected BuildInfo getBuildInfo() {
      return this.buildInfo;
   }

   @VisibleForTesting
   protected RuntimeInfo getRuntimeInfo() {
      return this.runtimeInfo;
   }

   @VisibleForTesting
   protected TelemetryOptIn getTelemetryOptIn() {
      return this.telemetryOptIn;
   }

   @VisibleForTesting
   protected File getOptFile() {
      return this.telemetryOptIn.getOptFile();
   }

   @VisibleForTesting
   protected File getTelemetrySnapshotFile() {
      return this.telemetrySnapshotFile;
   }

   protected SysInfo getSysInfo() {
      return this.sysInfo;
   }

   protected Activation getActivation() {
      return this.activation;
   }

   @VisibleForTesting
   protected long getTelemetryRollFrequencyMillis() {
      return this.telemetryRollFrequencyMillis;
   }

   protected long getMeteringRollFrequencyMillis() {
      return this.meteringRollFrequencyMillis;
   }

   private void setMeteringRollFrequencyMillis(long meteringRollFrequencyMillis) {
      this.meteringRollFrequencyMillis = Math.max(METERING_ROLL_PERIOD_CONFIG_MIN, Math.min(METERING_ROLL_PERIOD_CONFIG_MAX, meteringRollFrequencyMillis));
   }

   public TelemetryStatsInfo getTelemetryStatsInfo() {
      return this.telemetryStatsInfo;
   }

   public MeteringStatsInfo getMeteringStatsInfo() {
      return this.meteringStatsInfo;
   }

   @VisibleForTesting
   SystemInfo getSystemInfo() {
      return this.systemInfo;
   }

   protected void configureTelemetry() {
      this.getTelemetryStatsInfo().setBuildInfoVersion(this.buildInfo.getVersion());
      this.getTelemetryStatsInfo().setRuntimeInfoId(this.runtimeInfo.getId());
      this.getTelemetryStatsInfo().setConfig(this.config);
   }

   private void readCollectedStats(File statsFile, AbstractStatsInfo statsInfo) {
      if (statsFile.exists()) {
         statsInfo.readCollectedStats();
      }

   }

   protected void delayedInitTask() {
      this.meteringActive = this.config.get("metering.reportingV4.enabled", false);
      LOG.info("Metering active '{}'", this.meteringActive);
      this.meteringStatsInfo = new MeteringStatsInfo(this.runtimeInfo, this.config);
      if (this.runtimeInfo.isClusterSlave()) {
         this.telemetryOptIn.initClusterSlave();
         LOG.debug("Cluster slave, stats collection is disabled");
      } else {
         this.telemetryOptIn.init();
         DataStore ds;
         if (this.isTelemetryActive()) {
            if (this.telemetrySnapshotFile.exists()) {
               ds = new DataStore(this.telemetrySnapshotFile);

               try {
                  InputStream is = ds.getInputStream();

                  try {
                     TelemetryStatsBeanSnapshot data = (TelemetryStatsBeanSnapshot)ObjectMapperFactory.get().readValue(is, TelemetryStatsBeanSnapshot.class);
                     if (data == null) {
                        this.telemetryOptIn.reset();
                        LOG.warn("Stats collection data is missing, switching off and re-opting");
                     } else {
                        this.getTelemetryStatsInfo().setStatsBeanSnapshot(data);
                        this.getActiveStats().getExtensions().forEach((e) -> {
                           e.setStatsInfo(this.getTelemetryStatsInfo());
                        });
                        LOG.debug("Stats collection loaded");
                     }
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
                  this.telemetryOptIn.reset();
                  LOG.warn("Stats collection data is invalid, switching off and re-opting. Error: {}", var9.getMessage(), var9);
               }
            }

            this.readCollectedStats(this.telemetryStatsFile, this.getTelemetryStatsInfo());
         }

         if (this.isMeteringActive()) {
            if (this.meteringSnapshotFile.exists()) {
               ds = new DataStore(this.meteringSnapshotFile);
               LOG.warn("Found metering snapshot file, discarding its contents.");

               try {
                  ds.delete();
               } catch (IOException var6) {
                  LOG.error("Unable to access metering snapshot file: {}", var6.getMessage(), var6);
               }
            }

            this.readCollectedStats(this.meteringStatsFile, this.getMeteringStatsInfo());
         }

         if (!this.telemetryOptIn.isOpted()) {
            this.telemetryOptIn.reset();
         }

         if (!this.isTelemetryActive()) {
            try {
               if (!Files.deleteIfExists(this.telemetrySnapshotFile.toPath())) {
                  LOG.error("Could not delete stats collected data file. Stats Collection is disabled.");
               }
            } catch (Exception var5) {
               LOG.error("Could not delete stats collected data file. Stats Collection is disabled. Error: {}", var5.getMessage(), var5);
            }
         }
      }

      if (!this.getRuntimeInfo().isClusterSlave()) {
         LOG.info("Stats Collection, opted '{}, active '{}'", this.telemetryOptIn.isOpted(), this.isTelemetryActive());
      }

      this.configureTelemetry();
      this.syncStats(true);
      this.getActiveStats().startSystem();
      this.futureCollector = this.executorService.scheduleAtFixedRate(this.getCollectorRunnable(), 60L, 60L, TimeUnit.SECONDS);
      this.futureTelemetryReporter = this.executorService.scheduleAtFixedRate(this.getTelemetryReporterRunnable(), 60L, 60L, TimeUnit.SECONDS);
      this.futureMeteringReporter = this.executorService.scheduleAtFixedRate(this.getMeteringReporterRunnable(), 60L, 60L, TimeUnit.SECONDS);
   }

   protected void runTask() {
      super.runTask();
      this.delayedInitTask();
      if (!this.runtimeInfo.isClusterSlave() && this.runtimeInfo.isDefaultTelemetryOptIn()) {
         this.setTelemetryActive(true);
      }

   }

   @VisibleForTesting
   public StatsBean rollActiveStats() {
      boolean existingStats = this.getActiveStats().getDataCollectorVersion() != null && !this.getActiveStats().getDataCollectorVersion().isEmpty();
      this.rollExtensions(this.getTelemetryStatsInfo());
      ActiveStats currentActiveStats;
      if (!existingStats) {
         currentActiveStats = this.getActiveStats().roll();
         this.setActiveStats(currentActiveStats);
      } else {
         currentActiveStats = this.getActiveStats();
         this.setActiveStats(currentActiveStats.roll());
         currentActiveStats.setEndTime(this.getActiveStats().getStartTime());
      }

      if (this.isTelemetryActive()) {
         this.telemetryStatsInfo.updateExtensions(currentActiveStats);
      }

      if (this.isMeteringActive()) {
         this.meteringStatsInfo.updateExtensions(currentActiveStats);
      }

      return new StatsBean(currentActiveStats);
   }

   boolean checkIfRollNeeded(long rollFrequencyMillis, boolean forceNextRoll, long currentTimeMillis, long startTime, ActiveStats activeStats) {
      boolean existingStats = activeStats.getDataCollectorVersion() != null && !activeStats.getDataCollectorVersion().isEmpty();
      boolean overFrequency = existingStats && (double)(currentTimeMillis - startTime) > (double)rollFrequencyMillis * 0.99;
      boolean roll = forceNextRoll || !existingStats || overFrequency;
      LOG.debug("Rolling {} due to isForceNextReport()={} || !(existingStats={}) || overFrequency={}", new Object[]{roll, forceNextRoll, existingStats, overFrequency});
      return roll;
   }

   @VisibleForTesting
   public void collectTelemetrySnapshot(TelemetryStatsInfo statsInfo) {
      statsInfo.collectSnapshot();
   }

   void collectMeteringSnapshot(MeteringStatsInfo statsInfo) {
      statsInfo.collectSnapshot();
   }

   @VisibleForTesting
   TelemetryStatsInfo rollExtensions(TelemetryStatsInfo telemetryStatsInfo) {
      if (this.getSystemInfo().hasChanged()) {
         this.getSystemInfo().resetChanges();
      }

      this.getActiveStats().copyFrom(this.getSystemInfo().getSystemStats());
      Map<String, AbstractStatsExtension> existingToProcess = (Map)this.getActiveStats().getExtensions().stream().collect(Collectors.toMap((e) -> {
         return e.getClass().getName();
      }, (e) -> {
         return e;
      }, (x, y) -> {
         throw new RuntimeException("No merge expected");
      }));
      ImmutableList.Builder updatedStats = ImmutableList.builder();
      this.provideStatsExtensions().forEach((e) -> {
         AbstractStatsExtension existing = (AbstractStatsExtension)existingToProcess.remove(e.getClass().getName());
         if (existing == null) {
            updatedStats.add(e.snapshot());
            LOG.info("Added stats extension: {}", e.getName());
         } else {
            updatedStats.add(existing);
            if (!e.getVersion().equals(existing.getVersion())) {
               LOG.warn("Stats extension {} not upgraded. Version is {} but expected {}.", new Object[]{e.getName(), existing.getVersion(), e.getVersion()});
            }
         }

      });
      existingToProcess.values().forEach((e) -> {
         LOG.warn("Removing stats extension {} of version {}", e.getName(), e.getVersion());
      });
      this.getActiveStats().setExtensions(updatedStats.build());
      this.getActiveStats().getExtensions().forEach((e) -> {
         e.setStatsInfo(this.getTelemetryStatsInfo());
      });
      return telemetryStatsInfo;
   }

   void collectorRunnableLogic(boolean forceRoll) {
      StatsBean snapshot = this.rollActiveStats();
      if (this.isTelemetryActive()) {
         this.getTelemetryStatsInfo().incrementSnapshot(snapshot);
         if (this.checkIfRollNeeded(this.getTelemetryRollFrequencyMillis(), forceRoll, this.getCurrentTimeMillis(), this.getTelemetryStatsInfo().getStatsBeanSnapshot().getSnapshotStartTime(), this.getActiveStats())) {
            this.collectTelemetrySnapshot(this.getTelemetryStatsInfo());
            LOG.debug("Stats collection data rolled");
         }

         this.saveStatsInternal(this.telemetrySnapshotFile, this.getTelemetryStatsInfo(), "telemetry");
      }

      if (this.isMeteringActive()) {
         this.getMeteringStatsInfo().incrementSnapshot(snapshot);
         if (this.checkIfRollNeeded(this.getMeteringRollFrequencyMillis(), forceRoll, this.getCurrentTimeMillis(), this.getMeteringStatsInfo().getStatsBeanSnapshot().getSnapshotStartTime(), this.getActiveStats())) {
            this.collectMeteringSnapshot(this.getMeteringStatsInfo());
            LOG.debug("Stats collection data rolled");
         }

         this.saveStatsInternal(this.meteringSnapshotFile, this.getMeteringStatsInfo(), "metering");
      }

   }

   Runnable getCollectorRunnable() {
      return () -> {
         synchronized(this) {
            this.collectorRunnableLogic(false);
         }
      };
   }

   void reporterRunnableLogic(boolean forceReport, boolean active, AbstractStatsInfo statsInfo, String mode) {
      if (active) {
         if (statsInfo.shouldReport(forceReport, this.getCurrentTimeMillis(), statsInfo.getReportStatsBackOffUntil())) {
            LOG.debug("Reporting {}", mode);
            if (this.reportStats(statsInfo)) {
               LOG.debug("Reported {}", mode);
               statsInfo.setReportStatsBackOffCount(0);
               statsInfo.setReportStatsBackOffUntil(0L);
               if (mode.equals("telemetry")) {
                  this.telemetryOptIn.onTelemetryReporting().run();
               }

               statsInfo.clearFirstNotReported();
            } else {
               statsInfo.setReportStatsBackOffCount(statsInfo.getReportStatsBackOffCount() + 1);
               LOG.debug("Reporting {} has failed {} times in a row (with exponential back off).", mode, statsInfo.getReportStatsBackOffCount());
               long backOffMinutes = Math.min(REPORT_STATS_MAX_BACK_OFF_MINUTES, 1L << Math.min(30, statsInfo.getReportStatsBackOffCount()));
               LOG.warn("Due to reporting failures, telemetry reporting will back off for {} minutes", backOffMinutes);
               statsInfo.setReportStatsBackOffUntil(this.getCurrentTimeMillis() + TimeUnit.MINUTES.toMillis(backOffMinutes));
            }
         }

         statsInfo.saveCollectedStats();
      }

   }

   Runnable getTelemetryReporterRunnable() {
      return () -> {
         synchronized(this) {
            this.reporterRunnableLogic(false, this.isTelemetryActive(), this.getTelemetryStatsInfo(), "telemetry");
         }
      };
   }

   Runnable getMeteringReporterRunnable() {
      return () -> {
         synchronized(this) {
            this.reporterRunnableLogic(false, this.isMeteringActive(), this.getMeteringStatsInfo(), "metering");
            this.setMeteringRollFrequencyMillis(TimeUnit.SECONDS.toMillis(this.getMeteringStatsInfo().getReportIntervalSeconds()));
         }
      };
   }

   @VisibleForTesting
   void syncStats(boolean forceNextRollAndReport) {
      this.collectorRunnableLogic(forceNextRollAndReport);
      if (forceNextRollAndReport) {
         this.reporterRunnableLogic(true, this.isTelemetryActive(), this.getTelemetryStatsInfo(), "telemetry");
         this.reporterRunnableLogic(true, this.isMeteringActive(), this.getMeteringStatsInfo(), "metering");
      }

   }

   @VisibleForTesting
   long getCurrentTimeMillis() {
      return System.currentTimeMillis();
   }

   @VisibleForTesting
   boolean reportStats(AbstractStatsInfo statsInfo) {
      return statsInfo.reportStats();
   }

   @VisibleForTesting
   protected RestClient.Response postToGetTelemetryUrl(RestClient client, Object data) throws IOException {
      return this.getTelemetryStatsInfo().postToGetTelemetryUrl(client, data);
   }

   @VisibleForTesting
   protected HttpURLConnection getHttpURLConnection(URL uploadUrl) throws IOException {
      return this.getTelemetryStatsInfo().getHttpURLConnection(uploadUrl);
   }

   protected void saveStatsInternal(File snapshotFile, AbstractStatsInfo statsInfo, String mode) {
      DataStore ds = new DataStore(snapshotFile);

      try {
         OutputStream os = ds.getOutputStream();

         try {
            ObjectMapperFactory.get().writeValue(os, statsInfo.snapshot());
            ds.commit(os);
            LOG.debug("Saved {} snapshot", mode);
         } catch (Throwable var14) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var13) {
                  var14.addSuppressed(var13);
               }
            }

            throw var14;
         }

         if (os != null) {
            os.close();
         }
      } catch (IOException var15) {
         LOG.warn("Could not save {} snapshot, Disabling and re-opting. Error: {}", new Object[]{mode, var15.getMessage(), var15});
         if (mode.equals("telemetry")) {
            this.telemetryOptIn.reset();
         }
      } finally {
         ds.release();
      }

   }

   protected void stopTask() {
      if (this.getFutureCollector() != null) {
         this.getFutureCollector().cancel(false);
      }

      if (this.getFutureTelemetryReporter() != null) {
         this.getFutureTelemetryReporter().cancel(false);
      }

      if (this.getFutureMeteringReporter() != null) {
         this.getFutureMeteringReporter().cancel(false);
      }

      this.getActiveStats().stopSystem();
      this.syncStats(true);
      super.stopTask();
   }

   public boolean isOpted() {
      return this.telemetryOptIn.isOpted();
   }

   public boolean isTelemetryActive() {
      return this.telemetryOptIn.isActive();
   }

   public boolean isMeteringActive() {
      return this.meteringActive;
   }

   public void setTelemetryActive(boolean active) {
      boolean wasActive = this.telemetryOptIn.isActive();
      if (this.telemetryOptIn.optIn(active)) {
         this.getTelemetryStatsInfo().reset();
         if (wasActive || this.telemetryOptIn.isActive()) {
            this.syncStats(true);
         }

         if (!this.telemetryOptIn.isActive()) {
            this.saveStatsInternal(this.telemetrySnapshotFile, this.getTelemetryStatsInfo(), "telemetry");
         }
      }

   }

   public void saveStats() {
      this.syncStats(false);
   }

   public void createPipeline(String pipelineId) {
      this.getActiveStats().createPipeline(pipelineId);
   }

   public void previewPipeline(String pipelineId) {
      this.getActiveStats().previewPipeline(pipelineId);
   }

   public void registerPipeline(PipelineConfiguration pipeline, String rev, MeteringParameters pipelineMeteringParameters) {
      this.getMeteringStatsInfo().addMeteringParameters(pipeline.getPipelineId(), pipelineMeteringParameters);
      File pipelineDir = PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, pipeline.getPipelineId(), rev);
      File meteringParametersFile = new File(pipelineDir, "meteringParameters.json");
      DataStore ds = new DataStore(meteringParametersFile);

      try {
         OutputStream os = ds.getOutputStream();

         try {
            ObjectMapperFactory.get().writeValue(os, pipelineMeteringParameters);
            ds.commit(os);
         } catch (Throwable var16) {
            if (os != null) {
               try {
                  os.close();
               } catch (Throwable var15) {
                  var16.addSuppressed(var15);
               }
            }

            throw var16;
         }

         if (os != null) {
            os.close();
         }
      } catch (IOException var17) {
         throw new MeteringException(var17);
      } finally {
         ds.release();
      }

   }

   public void loadPipeline(String name, String rev) {
      File pipelineDir = PipelineDirectoryUtil.getPipelineDir(this.runtimeInfo, name, rev);
      File meteringParametersFile = new File(pipelineDir, "meteringParameters.json");
      DataStore ds = new DataStore(meteringParametersFile);

      try {
         InputStream is = ds.getInputStream();

         try {
            ObjectMapper mapper = ObjectMapperFactory.get();
            MeteringParametersImpl meteringParameters = (MeteringParametersImpl)mapper.readValue(is, MeteringParametersImpl.class);
            this.getMeteringStatsInfo().addMeteringParameters(name, meteringParameters);
         } catch (Throwable var10) {
            if (is != null) {
               try {
                  is.close();
               } catch (Throwable var9) {
                  var10.addSuppressed(var9);
               }
            }

            throw var10;
         }

         if (is != null) {
            is.close();
         }

      } catch (IOException var11) {
         throw new MeteringException(var11);
      }
   }

   public void startPipeline(PipelineConfiguration pipeline) {
      this.getActiveStats().startPipeline(pipeline);
   }

   public void stopPipeline(PipelineConfiguration pipeline) {
      this.getActiveStats().stopPipeline(pipeline);
   }

   public void errorCode(ErrorCode errorCode) {
      this.getActiveStats().errorCode(errorCode);
   }

   public void incrementRecordCount(long count) {
      this.getActiveStats().incrementRecordCount(count);
   }

   public void previewStatusChanged(PreviewStatus previewStatus, String id, Previewer previewer) {
      this.getActiveStats().previewStatusChanged(previewStatus, id, previewer);
   }

   public void pipelineStatusChanged(PipelineStatus pipelineStatus, PipelineConfiguration conf, Pipeline pipeline) {
      MeteringParameters meteringParameters = conf == null ? MeteringParameters.EMPTY : this.getMeteringStatsInfo().getMeteringParameters(conf.getPipelineId());
      this.getActiveStats().pipelineStatusChanged(pipelineStatus, conf, pipeline, meteringParameters);
   }

   public ScheduledFuture getFutureCollector() {
      return this.futureCollector;
   }

   public ScheduledFuture getFutureTelemetryReporter() {
      return this.futureTelemetryReporter;
   }

   public ScheduledFuture getFutureMeteringReporter() {
      return this.futureMeteringReporter;
   }

   static {
      METERING_ROLL_PERIOD_CONFIG_MAX = TimeUnit.MINUTES.toMillis(5L);
      METERING_ROLL_PERIOD_CONFIG_MIN = TimeUnit.MINUTES.toMillis(1L);
      REPORT_STATS_MAX_BACK_OFF_MINUTES = TimeUnit.DAYS.toMinutes(1L);
   }
}
