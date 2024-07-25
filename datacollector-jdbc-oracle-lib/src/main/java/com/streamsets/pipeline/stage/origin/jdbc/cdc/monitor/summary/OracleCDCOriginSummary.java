package com.streamsets.pipeline.stage.origin.jdbc.cdc.monitor.summary;

import com.codahale.metrics.Gauge;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.companion.Formatter;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.OracleConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function.OracleSystemValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.table.Instance;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.LatencyState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.MiningPhase;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.ResilienceStatus;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import org.apache.commons.lang3.StringUtils;

public class OracleCDCOriginSummary {
   private static final String SYMBOL_WHEN_NULL = "-";
   private static final String SYMBOL_WHEN_NONE = "";
   private static final String YES = "Yes";
   private static final String NO = "No";
   private static final String NUMBER_TEMPLATE = "#,###";
   private static final String OFFSET_NUMBER_TEMPLATE = "+#,#00 Hours;-#,#00 Hours";
   private static final String INSTANT_TEMPLATE = "yyyy-M-dd HH:mm:ss,SSS";
   private static final DecimalFormat NUMBER_FORMAT;
   private static final DecimalFormat OFFSET_NUMBER_FORMAT;
   private static final DateTimeFormatter INSTANT_FORMAT;
   public static final long SNAPSHOT_INTERVAL = 1000L;
   private final OracleCDCOriginRealm realm;
   private Gauge statusGauge;
   private Gauge latencyGauge;
   private Gauge trafficGauge;
   private Gauge progressGauge;
   private Gauge infoGauge;
   private Gauge logminerGauge;
   private Gauge loadedLogsGauge;
   private Gauge delverActivityGauge;
   private Gauge readerActivityGauge;

   public OracleCDCOriginSummary(OracleCDCOriginRealm realm) {
      this.realm = realm;
      this.initializeGauges();
   }

   private void initializeGauges() {
      this.statusGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.STATUS_TITLE.getName(), OracleCDCOriginSummaryComparator.STATUS_TITLE.getComparator());
      this.latencyGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.LATENCY_TITLE.getName(), OracleCDCOriginSummaryComparator.LATENCY_TITLE.getComparator());
      this.trafficGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.TRAFFIC_TITLE.getName(), OracleCDCOriginSummaryComparator.TRAFFIC_TITLE.getComparator());
      this.progressGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.PROGRESS_TITLE.getName(), OracleCDCOriginSummaryComparator.PROGRESS_TITLE.getComparator());
      this.infoGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.INFO_TITLE.getName(), OracleCDCOriginSummaryComparator.INFO_TITLE.getComparator());
      this.logminerGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.LOGMINER_TITLE.getName(), OracleCDCOriginSummaryComparator.LOGMINER_TITLE.getComparator());
      this.loadedLogsGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.LOADED_LOGS_TITLE.getName(), OracleCDCOriginSummaryComparator.LOGS_TITLE.getComparator());
      this.delverActivityGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.DELVER_ACTIVITY_TITLE.getName(), OracleCDCOriginSummaryComparator.DELVER_ACTIVITY_TITLE.getComparator());
      this.readerActivityGauge = this.realm.getContext().createGauge(OracleCDCOriginSummaryTitle.READER_ACTIVITY_TITLE.getName(), OracleCDCOriginSummaryComparator.READER_ACTIVITY_TITLE.getComparator());
   }

   public void populateGauges() {
      if (this.publishGauges()) {
         BigDecimal currentDatabaseChange;
         try {
            currentDatabaseChange = OracleSystemValues.getCurrentDatabaseSystemChange(this.realm, SessionScope.MONITOR);
         } catch (Throwable var6) {
            currentDatabaseChange = null;
         }

         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.PIPELINE_INITIAL_SYSTEM_CHANGE_NUMBER.getName(), this.number((Number)this.realm.getMeasures().getPipelineInitialChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_SYSTEM_CHANGE_NUMBER.getName(), this.number(currentDatabaseChange, OracleConstants.EMPTY_LOGMINER_CHANGE));

         LocalDateTime currentDatabaseInstant;
         try {
            currentDatabaseInstant = OracleSystemValues.getCurrentDatabaseInstantPrecise(this.realm, SessionScope.MONITOR);
            this.getRealm().setDatabaseCurrentInstant(currentDatabaseInstant);
         } catch (Throwable var5) {
            currentDatabaseInstant = null;
         }

         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_TIME.getName(), this.instant(currentDatabaseInstant));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_TIMEZONE_ID.getName(), this.string(((ZoneId)this.realm.getMeasures().getDatabaseTimeZoneId().get()).toString()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_TIMEZONE_NAME.getName(), this.string(((TimeZone)this.realm.getMeasures().getDatabaseTimeZone().get()).getDisplayName(false, 1, Locale.ENGLISH)));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_DST_RULES_VERSION.getName(), this.string((String)this.realm.getMeasures().getDatabaseRulesVersion().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_DST_HONORED.getName(), this.truth(this.realm.getMeasures().getDatabaseHonorsDST().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_TIMEZONE_OFFSET.getName(), this.offset(TimeUnit.MILLISECONDS.toHours((long)((TimeZone)this.realm.getMeasures().getDatabaseTimeZone().get()).getRawOffset())));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_DST_SAVINGS.getName(), this.offset(TimeUnit.MILLISECONDS.toHours((long)((TimeZone)this.realm.getMeasures().getDatabaseTimeZone().get()).getDSTSavings())));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_TIME.getName(), this.instant(LocalDateTime.now()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_TIMEZONE_ID.getName(), this.string(((ZoneId)this.realm.getMeasures().getServerTimeZoneId().get()).toString()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_TIMEZONE_NAME.getName(), this.string(((TimeZone)this.realm.getMeasures().getServerTimeZone().get()).getDisplayName(false, 1, Locale.ENGLISH)));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_DST_RULES_VERSION.getName(), this.string((String)this.realm.getMeasures().getServerRulesVersion().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_DST_HONORED.getName(), this.truth(this.realm.getMeasures().getServerHonorsDST().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_TIMEZONE_OFFSET.getName(), this.offset(TimeUnit.MILLISECONDS.toHours((long)((TimeZone)this.realm.getMeasures().getServerTimeZone().get()).getRawOffset())));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_DST_SAVINGS.getName(), this.offset(TimeUnit.MILLISECONDS.toHours((long)((TimeZone)this.realm.getMeasures().getServerTimeZone().get()).getDSTSavings())));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.ROOT_DATABASE_ORACLE_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getRootDatabaseOracleCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.ROOT_DATABASE_ORACLE_NATIONAL_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getRootDatabaseOracleNationalCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.ROOT_DATABASE_JAVA_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getRootDatabaseJavaCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.ROOT_DATABASE_JAVA_NATIONAL_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getRootDatabaseJavaNationalCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.OWNER_DATABASE_ORACLE_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getOwnerDatabaseOracleCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.OWNER_DATABASE_ORACLE_NATIONAL_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getOwnerDatabaseOracleNationalCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.OWNER_DATABASE_JAVA_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getOwnerDatabaseJavaCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.OWNER_DATABASE_JAVA_NATIONAL_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getOwnerDatabaseJavaNationalCharacterSet().get()));
         ((Map)this.statusGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_CHARACTER_SET.getName(), this.string((String)this.realm.getMeasures().getServerCharacterSet().get()));

         try {
            LatencyState latencyState = OracleSystemValues.getLatencyState(this.realm, SessionScope.MONITOR, null);
            latencyState.normalize();
            this.realm.getMeasures().getLatencyDatabaseCurrentInstant().set(latencyState.getDatabaseCurrentInstant());
            this.realm.getMeasures().getLatencyDatabaseCurrentChange().set(latencyState.getDatabaseCurrentChange());
            this.realm.getMeasures().getLatencyDatabaseAvailableInstant().set(latencyState.getDatabaseAvailableInstant());
            this.realm.getMeasures().getLatencyDatabaseAvailableChange().set(latencyState.getDatabaseAvailableChange());
         } catch (StageError var4) {
            throw new StageException(var4.getErrorCode(), var4.getParameters());
         }

         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_CURRENT_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getLatencyDatabaseCurrentChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_AVAILABLE_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getLatencyDatabaseAvailableChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_CURRENT_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getLatencyServerCurrentChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_CURRENT_INSTANT.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getLatencyDatabaseCurrentInstant().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_AVAILABLE_INSTANT.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getLatencyDatabaseAvailableInstant().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_CURRENT_INSTANT.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getLatencyServerCurrentInstant().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_CHANGE_LATENCY.getName(), this.difference((BigDecimal)this.realm.getMeasures().getLatencyDatabaseAvailableChange().get(), (BigDecimal)this.realm.getMeasures().getLatencyDatabaseCurrentChange().get()));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_CHANGE_LATENCY.getName(), this.difference((BigDecimal)this.realm.getMeasures().getLatencyServerCurrentChange().get(), (BigDecimal)this.realm.getMeasures().getLatencyDatabaseAvailableChange().get()));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.DATABASE_INSTANT_LATENCY.getName(), this.duration((LocalDateTime)this.realm.getMeasures().getLatencyDatabaseAvailableInstant().get(), (LocalDateTime)this.realm.getMeasures().getLatencyDatabaseCurrentInstant().get(), "∅"));
         ((Map)this.latencyGauge.getValue()).put(OracleCDCOriginSummaryCaption.SERVER_INSTANT_LATENCY.getName(), this.duration((LocalDateTime)this.realm.getMeasures().getLatencyServerCurrentInstant().get(), (LocalDateTime)this.realm.getMeasures().getLatencyDatabaseAvailableInstant().get(), "∅"));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_INPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getDelverRecordsInput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_OUTPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getDelverRecordsOutput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_INPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getReaderRecordsInput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_OUTPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getReaderRecordsOutput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.MERGER_INPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getMergerRecordsInput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.MERGER_OUTPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getMergerRecordsOutput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.WRITER_INPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getWriterRecordsInput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.WRITER_BUFFER_RECORDS.getName(), this.number(this.realm.getMeasures().getWriterRecordsBuffer().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.WRITER_OUTPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getWriterRecordsOutput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.WRITER_BUFFER_BATCHES.getName(), this.number(this.realm.getMeasures().getWriterBatchesBuffer().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.WRITER_OUTPUT_BATCHES.getName(), this.number(this.realm.getMeasures().getWriterBatchesOutput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.SENDER_INPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getSenderRecordsInput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.SENDER_OUTPUT_RECORDS.getName(), this.number(this.realm.getMeasures().getSenderRecordsOutput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.SENDER_INPUT_BATCHES.getName(), this.number(this.realm.getMeasures().getSenderBatchesInput().get()));
         ((Map)this.trafficGauge.getValue()).put(OracleCDCOriginSummaryCaption.SENDER_OUTPUT_BATCHES.getName(), this.number(this.realm.getMeasures().getSenderBatchesOutput().get()));
         ((Map)this.progressGauge.getValue()).put(OracleCDCOriginSummaryCaption.PHASE_NAME.getName(), this.string(((MiningPhase)this.realm.getMeasures().getPhaseName().get()).getLabel()));
         ((Map)this.progressGauge.getValue()).put(OracleCDCOriginSummaryCaption.PHASE_START.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getPhaseStart().get()));
         ((Map)this.progressGauge.getValue()).put(OracleCDCOriginSummaryCaption.PHASE_DURATION.getName(), this.duration((LocalDateTime)this.realm.getMeasures().getPhaseStart().get()));
         ((Map)this.progressGauge.getValue()).put(OracleCDCOriginSummaryCaption.RESILIENCE_STATUS.getName(), this.string(((ResilienceStatus)this.realm.getMeasures().getResilienceStatus().get()).getLabel()));
         ((Map)this.progressGauge.getValue()).put(OracleCDCOriginSummaryCaption.RESILIENCE_START.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getResilienceStart().get()));
         ((Map)this.progressGauge.getValue()).put(OracleCDCOriginSummaryCaption.RESILIENCE_DURATION.getName(), this.duration((LocalDateTime)this.realm.getMeasures().getResilienceStart().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES.getName(), this.number(this.realm.getMeasures().getMinedTables().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_COLUMNS.getName(), this.number(this.realm.getMeasures().getMinedColumns().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_PARTITIONS.getName(), this.number(this.realm.getMeasures().getMinedPartitions().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_SUBPARTITIONS.getName(), this.number(this.realm.getMeasures().getMinedSubPartitions().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITH_COLUMNS.getName(), this.number(this.realm.getMeasures().getMinedTablesWithColumns().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITHOUT_COLUMNS.getName(), this.number(this.realm.getMeasures().getMinedTablesWithoutColumns().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITH_PRIMARY_KEY.getName(), this.number(this.realm.getMeasures().getMinedTablesWithPrimaryKey().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITHOUT_PRIMARY_KEY.getName(), this.number(this.realm.getMeasures().getMinedTablesWithoutPrimaryKey().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITH_PARTITIONS.getName(), this.number(this.realm.getMeasures().getMinedTablesWithPartitions().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITHOUT_PARTITIONS.getName(), this.number(this.realm.getMeasures().getMinedTablesWithoutPartitions().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITH_SUBPARTITIONS.getName(), this.number(this.realm.getMeasures().getMinedTablesWithSubPartitions().get()));
         ((Map)this.infoGauge.getValue()).put(OracleCDCOriginSummaryCaption.MINED_TABLES_WITHOUT_SUBPARTITIONS.getName(), this.number(this.realm.getMeasures().getMinedTablesWithoutSubPartitions().get()));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.SESSION_START_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getSessionStartChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.SESSION_END_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getSessionEndChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.SESSION_ANCHORED_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getSessionAnchoredChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.SESSION_ANCHORED_INSTANT.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getSessionAnchoredInstant().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.SESSION_ANCHORED_TIME.getName(), this.duration((LocalDateTime)this.realm.getMeasures().getSessionAnchoredInstant().get(), LocalDateTime.now(), "∅"));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_WINDOW_FACTOR.getName(), this.number(this.realm.getMeasures().getLogminerWindowFactor().get(), Integer.MIN_VALUE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_START_DATE.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getLogminerStartDate().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_REQUIRED_START_DATE.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getLogminerRequiredStartDate().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_END_DATE.getName(), this.instant((LocalDateTime)this.realm.getMeasures().getLogminerEndDate().get(), OracleConstants.EMPTY_LOGMINER_DATETIME));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_START_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getLogminerStartChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_REQUIRED_START_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getLogminerRequiredStartChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_END_CHANGE.getName(), this.number((Number)this.realm.getMeasures().getLogminerEndChange().get(), OracleConstants.EMPTY_LOGMINER_CHANGE));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_OPTIONS.getName(), this.plain((BigDecimal)this.realm.getMeasures().getLogminerOptions().get()));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_INFO.getName(), this.string((String)this.realm.getMeasures().getLogminerInfo().get()));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_STATUS.getName(), this.string((String)this.realm.getMeasures().getLogminerStatus().get()));
         ((Map)this.logminerGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGMINER_CONTAINER.getName(), this.string((String)this.realm.getMeasures().getLogminerContainer().get()));
         ((Map)this.realm.getSummary().loadedLogsGauge.getValue()).clear();
         List logsList = (List)this.realm.getMeasures().getLogsList().get();
         if (logsList != null) {
            ((Map)this.loadedLogsGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGS_TOTAL.getName(), this.number(logsList.size()));
            logsList.forEach((log) -> {
               ((Map)this.loadedLogsGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGS_LOG.getName() + this.string(log), "");
            });
         } else {
            ((Map)this.loadedLogsGauge.getValue()).put(OracleCDCOriginSummaryCaption.LOGS_TOTAL.getName(), this.number(null));
         }

         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DICTIONARY_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverDictionaryOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DATA_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverDataOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_INSERT_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverInsertOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_UPDATE_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverUpdateOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DELETE_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverDeleteOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_TRANSACTION_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverTransactionOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_START_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverStartOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverRollbackOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_COMMIT_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverCommitOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_INSERT_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverInsertRollbackOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_UPDATE_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverUpdateRollbackOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DELETE_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getDelverDeleteRollbackOperations().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DICTIONARY_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverDictionaryOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DATA_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverDataOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_INSERT_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverInsertOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_UPDATE_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverUpdateOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DELETE_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverDeleteOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_TRANSACTION_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverTransactionOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_START_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverStartOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_ROLLBACK_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverRollbackOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_COMMIT_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverCommitOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_INSERT_ROLLBACK_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverInsertRollbackOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_UPDATE_ROLLBACK_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverUpdateRollbackOperationGroups().get()));
         ((Map)this.delverActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.DELVER_DELETE_ROLLBACK_GROUPS.getName(), this.number(this.realm.getMeasures().getDelverDeleteRollbackOperationGroups().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderTotalTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_EMPTY_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderTotalEmptyTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_FILLED_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderTotalFilledTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderCurrentTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_EMPTY_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderCurrentEmptyTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_FILLED_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderCurrentFilledTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_START_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderStartActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderRollbackActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_COMMIT_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderCommitActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_COMMIT_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderIgnoredCommitActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_COMMIT_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderAcceptedCommitActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_COMMIT_ACTIONS.getName(), this.number(this.realm.getMeasures().getReaderAbandonedCommitActions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderEvictedTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_TRANSACTIONS_BY_TRANSACTION.getName(), this.number(this.realm.getMeasures().getReaderEvictedTransactionsByTransaction().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_TRANSACTIONS_BY_OPERATION.getName(), this.number(this.realm.getMeasures().getReaderEvictedTransactionsByOperation().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_TRANSACTIONS.getName(), this.number(this.realm.getMeasures().getReaderDestroyedTransactions().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_TRANSACTIONS_BY_TRANSACTION.getName(), this.number(this.realm.getMeasures().getReaderDestroyedTransactionsByTransaction().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_TRANSACTIONS_BY_OPERATION.getName(), this.number(this.realm.getMeasures().getReaderDestroyedTransactionsByOperation().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderTotalOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderTotalOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderTotalOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderTotalOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderTotalOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderTotalOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_TOTAL_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderTotalOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_CURRENT_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderCurrentOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderAbandonedOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ROLLBACK_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderRollbackOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_IGNORED_ROLLBACK_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderIgnoredRollbackOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ACCEPTED_ROLLBACK_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderAcceptedRollbackOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DISCARDED_ROLLBACK_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderDiscardedRollbackOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_ABANDONED_ROLLBACK_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderAbandonedRollbackOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransaction().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION_INSERT.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransactionInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransactionUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION_DELETE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransactionDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransactionLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransactionLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_TRANSACTION_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByTransactionLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperation().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION_INSERT.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperationInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperationUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION_DELETE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperationDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperationLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperationLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_EVICTED_OPERATIONS_BY_OPERATION_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderEvictedOperationsByOperationLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperations().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_INSERT.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_DELETE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransaction().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION_INSERT.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransactionInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransactionUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION_DELETE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransactionDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransactionLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransactionLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_TRANSACTION_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByTransactionLobTrim().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperation().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION_INSERT.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperationInsert().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION_UPDATE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperationUpdate().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION_DELETE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperationDelete().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION_LOB_WRITE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperationLobWrite().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION_LOB_ERASE.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperationLobErase().get()));
         ((Map)this.readerActivityGauge.getValue()).put(OracleCDCOriginSummaryCaption.READER_DESTROYED_OPERATIONS_BY_OPERATION_LOB_TRIM.getName(), this.number(this.realm.getMeasures().getReaderDestroyedOperationsByOperationLobTrim().get()));
         this.realm.getMeasures().setLastSnapshot(System.currentTimeMillis());
      }

   }

   public boolean publishGauges() {
      return this.realm.getMeasures().getLastSnapshot() == null || System.currentTimeMillis() - this.realm.getMeasures().getLastSnapshot() > 1000L;
   }

   private String string(String string) {
      return string == null ? "-" : string;
   }

   private String truth(Boolean truth) {
      return truth == null ? "-" : (truth ? "Yes" : "No");
   }

   private String number(Number number) {
      return number == null ? "-" : NUMBER_FORMAT.format(number);
   }

   private String number(Number number, Number empty) {
      return number != null && !number.equals(empty) ? NUMBER_FORMAT.format(number) : "-";
   }

   private String offset(Number number) {
      return number == null ? "-" : OFFSET_NUMBER_FORMAT.format(number);
   }

   private String offset(Number number, Number empty) {
      return number != null && !number.equals(empty) ? OFFSET_NUMBER_FORMAT.format(number) : "-";
   }

   private String plain(BigDecimal number) {
      return number == null ? "-" : number.toPlainString();
   }

   private String instant(LocalDateTime instant) {
      return instant == null ? "-" : INSTANT_FORMAT.format(instant);
   }

   private String instant(LocalDateTime instant, LocalDateTime empty) {
      return instant != null && !instant.equals(empty) ? INSTANT_FORMAT.format(instant) : "-";
   }

   private String duration(LocalDateTime instant) {
      return instant == null ? "-" : this.elapsed(instant);
   }

   private String duration(LocalDateTime left, LocalDateTime right) {
      return left != null && right != null ? Formatter.elapsed(left, right) : "-";
   }

   private String duration(LocalDateTime left, LocalDateTime right, String symbolWhenBlank) {
      String duration = left != null && right != null ? Formatter.elapsed(left, right) : "-";
      return StringUtils.isBlank(duration) ? symbolWhenBlank : duration;
   }

   private String elapsed(LocalDateTime instant) {
      return Formatter.elapsed(instant, LocalDateTime.now());
   }

   private String difference(BigDecimal left, BigDecimal right) {
      return left != null && right != null ? this.number(right.subtract(left)) : "-";
   }

   public OracleCDCOriginRealm getRealm() {
      return this.realm;
   }

   public Gauge getTrafficGauge() {
      return this.trafficGauge;
   }

   public Gauge getProgressGauge() {
      return this.progressGauge;
   }

   public Gauge getInfoGauge() {
      return this.infoGauge;
   }

   public Gauge getLogminerGauge() {
      return this.logminerGauge;
   }

   public Gauge getLoadedLogsGauge() {
      return this.loadedLogsGauge;
   }

   static {
      NUMBER_FORMAT = new DecimalFormat("#,###", new DecimalFormatSymbols(Locale.ENGLISH));
      OFFSET_NUMBER_FORMAT = new DecimalFormat("+#,#00 Hours;-#,#00 Hours", new DecimalFormatSymbols(Locale.ENGLISH));
      INSTANT_FORMAT = DateTimeFormatter.ofPattern("yyyy-M-dd HH:mm:ss,SSS", Locale.ENGLISH);
   }
}
