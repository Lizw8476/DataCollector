package com.streamsets.pipeline.stage.origin.jdbc.cdc.context;

import com.streamsets.pipeline.api.PushSource;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.lib.offset.OffsetManager;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.DisruptorError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function.OracleSystemValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.definition.OracleCDCOrigin;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.description.OracleCDCOriginConfigurationBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.Container;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.DatabaseState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.handler.DataHandler;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.ContainerType;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.oracle.OracleSpecialCharacterSet;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.summary.OracleCDCOriginMeasures;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.summary.OracleCDCOriginSummary;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.OracleCDCOriginOffset;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.offset.bean.LogMinerFuzzyRecordSink;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.entity.DayLightSavingTimeAnalysis;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle.state.DayLightSavingTimeAssistant;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.parser.parboiled.SQLParser;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.repository.BeanRepository;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.repository.DatabaseCatalog;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.repository.DatabaseRepository;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.storage.queue.LogMinerContentQueue;
import java.nio.charset.Charset;
import java.text.MessageFormat;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.HashMap;
import java.util.Map;
import java.util.TimeZone;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;
import org.apache.commons.lang3.StringUtils;
import org.parboiled.Parboiled;

public class OracleCDCOriginRealm {
   private final boolean ignoreMissingRowIdIssue = true;
   private final boolean ignoreUnmatchedRollbackOperationIssue = true;
   private final boolean smartLeftOverOperationIssueHandling = true;
   private final boolean operationsSettlementWhenWrongConsolidationOrderIssueHandling = true;
   private final boolean duplicateRecordsInBatchIssueHandling = true;
   private final AtomicBoolean producing = new AtomicBoolean(false);
   private final AtomicBoolean shutdown = new AtomicBoolean(false);
   private UUID instance;
   private final Stage.Info info;
   private final PushSource.Context context;
   private final OracleCDCOriginConfigurationBean configuration;
   private final JsonMapper jsonEngine;
   private ThreadLocal sqlParserVault;
   private DatabaseRepository databaseRootRepository;
   private DatabaseRepository databaseOwnerRepository;
   private DatabaseRepository databaseMonitorRepository;
   private DatabaseRepository databaseLargeObjectRepository;
   private BeanRepository beanRepository;
   private Container databaseContainer;
   private String vendor;
   private LocalDateTime databaseCurrentInstant;
   private DatabaseCatalog databaseCatalog;
   private DataHandler dataHandler;
   private Map lastOffsets;
   private OffsetManager offsetManager;
   private OracleCDCOriginBucketVault bucketVault;
   private int maxBatchSize;
   private int maxBatchWaitTime;
   private OracleCDCOriginSummary summary;
   private OracleCDCOriginMeasures measures;
   private DayLightSavingTimeAnalysis databaseDayLightSavingTimeAnalysis;
   private DayLightSavingTimeAnalysis serverDayLightSavingTimeAnalysis;
   private final AtomicReference disruptorError = new AtomicReference(null);
   private LogMinerContentQueue logMinerResultQueueDDL;
   private LogMinerContentQueue logMinerResultQueueDML;
   private final LogMinerFuzzyRecordSink.FuzzyPolicy fuzzyPolicy;

   public OracleCDCOriginRealm(Stage.Info info, PushSource.Context context, OracleCDCOriginConfigurationBean configuration) {
      this.fuzzyPolicy = LogMinerFuzzyRecordSink.FuzzyPolicy.label;
      this.info = info;
      this.context = context;
      this.configuration = configuration;
      this.jsonEngine = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
      this.setup();
   }

   public void setup() {
      this.setupInstance();
      this.setupMainThreadName();
      this.setupSqlParserVault();
      this.setupDatabaseRootRepository();
      this.setupDatabaseOwnerRepository();
      this.setupDatabaseMonitorRepository();
      this.setuoDatabaseLargeRepository();
      this.setupBeanRepository();
      this.setupDatabaseCatalog();
      this.setupDataHandler();
      this.setupBucketVault();
      this.setupMeasures();
      this.setupSummary();
   }

   public void init() throws StageError {
      this.prepareDatabaseVendor();
      this.prepareDatabaseContainer();
      this.prepareDatabaseCurrentInstant();
      this.prepareDataHandler();
      this.prepareTimeZones();
      this.prepareCharacterSets();
      this.prepareOffsetManager();
   }

   public void teardown() {
      this.teardownDataHandler();
      this.teardownBucketVault();
      this.teardownDatabaseRepository();
   }

   private void setupInstance() {
      this.instance = UUID.randomUUID();
   }

   private void setupMainThreadName() {
      Thread.currentThread().setName(MessageFormat.format("{0} - <Oracle CDC Origin Main>::<{1}>", Thread.currentThread().getName(), this.getInstance()));
   }

   private void setupSqlParserVault() {
      this.sqlParserVault = ThreadLocal.withInitial(() -> {
         return (SQLParser)Parboiled.createParser(SQLParser.class, new Object[0]);
      });
   }

   private void setupDatabaseRootRepository() {
      this.databaseRootRepository = new DatabaseRepository(this, SessionScope.ROOT);
   }

   private void setupDatabaseOwnerRepository() {
      this.databaseOwnerRepository = new DatabaseRepository(this, SessionScope.OWNER);
   }

   private void setupDatabaseMonitorRepository() {
      this.databaseMonitorRepository = new DatabaseRepository(this, SessionScope.MONITOR);
   }

   private void setuoDatabaseLargeRepository() {
      this.databaseLargeObjectRepository = new DatabaseRepository(this, SessionScope.LARGE_OBJECT);
   }

   private void setupBeanRepository() {
      this.beanRepository = new BeanRepository(this.getConfiguration().workbench.beanLoadTechnique, this.getConfiguration().workbench.sampleFields);
   }

   private void setupDatabaseCatalog() {
      this.databaseCatalog = new DatabaseCatalog();
   }

   private void setupDataHandler() {
      this.dataHandler = this.getConfiguration().workbench.dataHandler.handler(this);
   }

   private void setupBucketVault() {
      this.bucketVault = new OracleCDCOriginBucketVault(this);
   }

   private void setupMeasures() {
      this.measures = new OracleCDCOriginMeasures();
   }

   private void setupSummary() {
      this.summary = new OracleCDCOriginSummary(this);
   }

   private void prepareDatabaseVendor() {
      this.vendor = this.getDatabaseRootRepository().getVendor();
   }

   private void prepareDatabaseContainer() {
      this.databaseContainer = StringUtils.isBlank(this.getConfiguration().hikari.pluggableDatabase) ? this.getDatabaseRootRepository().getContainer() : this.getDatabaseOwnerRepository().getContainer();
      String containerName = StringUtils.isBlank(this.getConfiguration().hikari.pluggableDatabase) ? "cdb$root".toUpperCase() : this.normalizeContainerName(this.getConfiguration().hikari.pluggableDatabase);
      if (this.databaseContainer != null) {
         if (!this.denormalizeContainerName(this.databaseContainer.getContainerName()).equals(this.denormalizeContainerName(containerName)) && this.databaseContainer.getContainerIdentifier().intValue() != ContainerType.CDB.getCode()) {
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_0074, new Object[]{this.databaseContainer, containerName});
         }
      } else {
         throw new StageException(OracleCDCOriginError.ORACLE_CDC_1155, new Object[]{containerName});
      }
   }

   private void prepareDatabaseCurrentInstant() {
      try {
         this.databaseCurrentInstant = OracleSystemValues.getCurrentDatabaseInstantPrecise(this, SessionScope.OWNER);
      } catch (StageError var2) {
         throw new StageException(var2.getErrorCode(), var2.getParameters());
      }
   }

   private String normalizeContainerName(String container) {
      String containerName;
      if (!StringUtils.isBlank(container)) {
         if (container.length() >= 2 && container.startsWith("\"") && container.endsWith("\"")) {
            containerName = container;
         } else {
            containerName = container.toUpperCase();
         }
      } else {
         containerName = container;
      }

      return containerName;
   }

   private String denormalizeContainerName(String container) {
      String containerName;
      if (!StringUtils.isBlank(container)) {
         if (container.length() >= 2 && container.startsWith("\"") && container.endsWith("\"")) {
            containerName = container.substring(1, container.length() - 1);
         } else {
            containerName = container;
         }
      } else {
         containerName = container;
      }

      return containerName;
   }

   private void prepareDataHandler() {
      this.dataHandler.prepare();
   }

   private void prepareTimeZones() throws StageError {
      String timeZoneFilesVersion = OracleSystemValues.getTimeZoneFileVersion(this, SessionScope.ROOT);
      TimeZone databaseTimeZone = OracleSystemValues.getCurrentTimeZone(this, SessionScope.ROOT);
      DayLightSavingTimeAssistant databaseDayLightSavingTimeAgent = new DayLightSavingTimeAssistant(databaseTimeZone.toZoneId());
      this.databaseDayLightSavingTimeAnalysis = databaseDayLightSavingTimeAgent.checkCriticalZone();
      this.getMeasures().getDatabaseTimeZoneId().set(databaseDayLightSavingTimeAgent.getZoneId());
      this.getMeasures().getDatabaseTimeZone().set(databaseDayLightSavingTimeAgent.getTimeZone());
      this.getMeasures().getDatabaseRulesVersion().set(timeZoneFilesVersion);
      this.getMeasures().getDatabaseHonorsDST().set(this.databaseDayLightSavingTimeAnalysis.isCriticalZone());
      TimeZone serverTimeZone = TimeZone.getDefault();
      DayLightSavingTimeAssistant serverDayLightSavingTimeAgent = new DayLightSavingTimeAssistant(serverTimeZone.toZoneId());
      this.serverDayLightSavingTimeAnalysis = serverDayLightSavingTimeAgent.checkCriticalZone();
      this.getMeasures().getServerTimeZoneId().set(serverDayLightSavingTimeAgent.getZoneId());
      this.getMeasures().getServerTimeZone().set(serverDayLightSavingTimeAgent.getTimeZone());
      this.getMeasures().getServerRulesVersion().set(serverDayLightSavingTimeAgent.getRulesVersion());
      this.getMeasures().getServerHonorsDST().set(this.serverDayLightSavingTimeAnalysis.isCriticalZone());
   }

   private void prepareCharacterSets() throws StageError {
      DatabaseState rootDatabaseState = OracleSystemValues.getCurrentDatabaseState(this, SessionScope.ROOT);
      this.getMeasures().getRootDatabaseOracleCharacterSet().set(rootDatabaseState.getCharacterSet());
      this.getMeasures().getRootDatabaseOracleNationalCharacterSet().set(rootDatabaseState.getNationalCharacterSet());
      this.getMeasures().getRootDatabaseJavaCharacterSet().set(OracleSpecialCharacterSet.javaCharacterSet(rootDatabaseState.getCharacterSet()).toString());
      this.getMeasures().getRootDatabaseJavaNationalCharacterSet().set(OracleSpecialCharacterSet.javaCharacterSet(rootDatabaseState.getNationalCharacterSet()).toString());
      DatabaseState ownerDatabaseState = OracleSystemValues.getCurrentDatabaseState(this, SessionScope.OWNER);
      this.getMeasures().getOwnerDatabaseOracleCharacterSet().set(ownerDatabaseState.getCharacterSet());
      this.getMeasures().getOwnerDatabaseOracleNationalCharacterSet().set(ownerDatabaseState.getNationalCharacterSet());
      this.getMeasures().getOwnerDatabaseJavaCharacterSet().set(OracleSpecialCharacterSet.javaCharacterSet(ownerDatabaseState.getCharacterSet()).toString());
      this.getMeasures().getOwnerDatabaseJavaNationalCharacterSet().set(OracleSpecialCharacterSet.javaCharacterSet(ownerDatabaseState.getNationalCharacterSet()).toString());
      this.getMeasures().getServerCharacterSet().set(Charset.defaultCharset().name());
   }

   private void prepareOffsetManager() throws StageError {
      ZoneId zoneId = OracleSystemValues.getCurrentTimeZone(this, SessionScope.ROOT).toZoneId();
      Map offsetParameters = new HashMap();
      offsetParameters.put("zoneId", zoneId);
      this.offsetManager = new OffsetManager(OracleCDCOriginOffset.class, OracleCDCOrigin.class, offsetParameters);
   }

   private void teardownDataHandler() {
      this.getDataHandler().teardown();
   }

   private void teardownBucketVault() {
      this.getBucketVault().teardown();
   }

   private void teardownDatabaseRepository() {
      if (this.getDatabaseRootRepository() != null) {
         this.getDatabaseRootRepository().teardown();
      }

      if (this.getDatabaseOwnerRepository() != null) {
         this.getDatabaseOwnerRepository().teardown();
      }

      if (this.getDatabaseMonitorRepository() != null) {
         this.getDatabaseMonitorRepository().teardown();
      }

      if (this.getDatabaseLargeObjectRepository() != null) {
         this.getDatabaseLargeObjectRepository().teardown();
      }

   }

   public boolean isActive() {
      return !this.isInactive();
   }

   public boolean isInactive() {
      return this.isStopped() || this.isShutdown();
   }

   public boolean isStopped() {
      return this.getContext().isStopped();
   }

   public boolean ignoreMissingRowIdIssue() {
      return true;
   }

   public boolean ignoreUnmatchedRollbackOperationIssue() {
      return true;
   }

   public boolean smartLeftOverOperationIssueHandling() {
      return true;
   }

   public boolean operationsSettlementWhenWrongConsolidationOrderIssueHandling() {
      return true;
   }

   public boolean duplicateRecordsInBatchIssueHandling() {
      return true;
   }

   public AtomicBoolean getProducing() {
      return this.producing;
   }

   public boolean isProducing() {
      return this.producing.get();
   }

   public AtomicBoolean getShutdown() {
      return this.shutdown;
   }

   public boolean isShutdown() {
      return this.shutdown.get();
   }

   public UUID getInstance() {
      return this.instance;
   }

   public Stage.Info getInfo() {
      return this.info;
   }

   public PushSource.Context getContext() {
      return this.context;
   }

   public OracleCDCOriginConfigurationBean getConfiguration() {
      return this.configuration;
   }

   public JsonMapper getJsonEngine() {
      return this.jsonEngine;
   }

   public DatabaseRepository getDatabaseRootRepository() {
      return this.databaseRootRepository;
   }

   public DatabaseRepository getDatabaseOwnerRepository() {
      return this.databaseOwnerRepository;
   }

   public DatabaseRepository getDatabaseMonitorRepository() {
      return this.databaseMonitorRepository;
   }

   public DatabaseRepository getDatabaseLargeObjectRepository() {
      return this.databaseLargeObjectRepository;
   }

   public DatabaseRepository getDatabaseRepository(SessionScope scope) {
      switch (scope) {
         case ROOT:
            return this.getDatabaseRootRepository();
         case OWNER:
            return this.getDatabaseOwnerRepository();
         case MONITOR:
            return this.getDatabaseMonitorRepository();
         case LARGE_OBJECT:
            return this.getDatabaseLargeObjectRepository();
         default:
            throw new StageException(OracleCDCOriginError.ORACLE_CDC_1134, new Object[]{scope});
      }
   }

   public BeanRepository getBeanRepository() {
      return this.beanRepository;
   }

   public Container getDatabaseContainer() {
      return this.databaseContainer;
   }

   public String getVendor() {
      return this.vendor;
   }

   public LocalDateTime getDatabaseCurrentInstant() {
      return this.databaseCurrentInstant;
   }

   public void setDatabaseCurrentInstant(LocalDateTime databaseCurrentInstant) {
      this.databaseCurrentInstant = databaseCurrentInstant;
   }

   public DatabaseCatalog getDatabaseCatalog() {
      return this.databaseCatalog;
   }

   public DataHandler getDataHandler() {
      return this.dataHandler;
   }

   public Map getLastOffsets() {
      return this.lastOffsets;
   }

   public OracleCDCOriginRealm setLastOffsets(Map lastOffsets) {
      this.lastOffsets = lastOffsets;
      return this;
   }

   public OffsetManager getOffsetManager() {
      return this.offsetManager;
   }

   public OracleCDCOriginBucketVault getBucketVault() {
      return this.bucketVault;
   }

   public int getMaxBatchSize() {
      return this.maxBatchSize;
   }

   public OracleCDCOriginRealm setMaxBatchSize(int maxBatchSize) {
      this.maxBatchSize = maxBatchSize;
      return this;
   }

   public int getMaxBatchWaitTime() {
      return this.maxBatchWaitTime;
   }

   public void setMaxBatchWaitTime(int maxBatchWaitTime) {
      this.maxBatchWaitTime = maxBatchWaitTime;
   }

   public OracleCDCOriginMeasures getMeasures() {
      return this.measures;
   }

   public OracleCDCOriginSummary getSummary() {
      return this.summary;
   }

   public DayLightSavingTimeAnalysis getDatabaseDayLightSavingTimeAnalysis() {
      return this.databaseDayLightSavingTimeAnalysis;
   }

   public DayLightSavingTimeAnalysis getServerDayLightSavingTimeAnalysis() {
      return this.serverDayLightSavingTimeAnalysis;
   }

   public DisruptorError getDisruptorError() {
      return (DisruptorError)this.disruptorError.get();
   }

   public void setDisruptorError(DisruptorError error) {
      this.disruptorError.compareAndSet(null, error);
   }

   public ThreadLocal getSqlParserVault() {
      return this.sqlParserVault;
   }

   public LogMinerContentQueue getLogMinerResultQueueDDL() {
      return this.logMinerResultQueueDDL;
   }

   public void setLogMinerResultQueueDDL(LogMinerContentQueue logMinerResultQueueDDL) {
      this.logMinerResultQueueDDL = logMinerResultQueueDDL;
   }

   public LogMinerContentQueue getLogMinerResultQueueDML() {
      return this.logMinerResultQueueDML;
   }

   public void setLogMinerResultQueueDML(LogMinerContentQueue logMinerResultQueueDML) {
      this.logMinerResultQueueDML = logMinerResultQueueDML;
   }

   public LogMinerFuzzyRecordSink.FuzzyPolicy getFuzzyPolicy() {
      return this.fuzzyPolicy;
   }
}
