package com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.event;

import com.streamsets.pipeline.api.BatchContext;
import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import com.streamsets.pipeline.lib.event.EventCreator;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.error.OracleCDCOriginError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.condition.exception.StageError;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.constants.RuntimeConstants;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.context.OracleCDCOriginRealm;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.database.function.OracleSystemValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.entity.view.DatabaseState;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.model.collector.SessionScope;
import java.time.ZonedDateTime;

@EventDef(
   type = "initial-database-state",
   version = 1,
   description = "Relevant database system values when pipeline starts"
)
public class InitialDatabaseStateEvent extends OracleCDCOriginEvent {
   public static final String TAG = "initial-database-state";
   public static final int VERSION = 1;
   public static final String NONE = "";
   @EventFieldDef(
      name = "scope",
      optional = false,
      description = "Scope of the event values"
   )
   public static final String SCOPE = "scope";
   @EventFieldDef(
      name = "catalog",
      optional = false,
      description = "Database/Catalog for the database connections"
   )
   public static final String CATALOG = "catalog";
   @EventFieldDef(
      name = "root-instance",
      optional = false,
      description = "Instance of the root connection"
   )
   public static final String ROOT_INSTANCE = "root-instance";
   @EventFieldDef(
      name = "owner-instance",
      optional = false,
      description = "Instance of the owner connection"
   )
   public static final String OWNER_INSTANCE = "owner-instance";
   @EventFieldDef(
      name = "incarnation",
      optional = false,
      description = "Incarnation of the database"
   )
   public static final String INCARNATION = "incarnation";
   @EventFieldDef(
      name = "system-change-number",
      optional = false,
      description = "System change number of the database"
   )
   public static final String SYSTEM_CHANGE_NUMBER = "system-change-number";
   @EventFieldDef(
      name = "database-time-zone",
      optional = false,
      description = "System time zone of the database"
   )
   public static final String DATABASE_TIME_ZONE = "database-time-zone";
   @EventFieldDef(
      name = "session-time-zone",
      optional = false,
      description = "Session time zone of the database"
   )
   public static final String SESSION_TIME_ZONE = "session-time-zone";
   @EventFieldDef(
      name = "system-date",
      optional = false,
      description = "Oracle system sysdate"
   )
   public static final String SYSTEM_DATE = "system-date";
   @EventFieldDef(
      name = "system-timestamp",
      optional = false,
      description = "Oracle system systimestamp"
   )
   public static final String SYSTEM_TIMESTAMP = "system-timestamp";
   @EventFieldDef(
      name = "current-date",
      optional = false,
      description = "Oracle session current_date"
   )
   public static final String CURRENT_DATE = "current-date";
   @EventFieldDef(
      name = "local-timestamp",
      optional = false,
      description = "Oracle session localtimestamp"
   )
   public static final String LOCALTIMESTAMP = "local-timestamp";
   @EventFieldDef(
      name = "current-timestamp",
      optional = false,
      description = "Oracle session current_timestamp"
   )
   public static final String CURRENT_TIMESTAMP = "current-timestamp";
   @EventFieldDef(
      name = "language",
      optional = false,
      description = "Oracle session nls_language"
   )
   public static final String LANGUAGE = "language";
   @EventFieldDef(
      name = "territory",
      optional = false,
      description = "Oracle session nls_territory"
   )
   public static final String TERRITORY = "territory";
   @EventFieldDef(
      name = "sort",
      optional = false,
      description = "Oracle session nls_sort"
   )
   public static final String SORT = "sort";
   @EventFieldDef(
      name = "numeric-characters",
      optional = false,
      description = "Oracle session nls_numeric_characters"
   )
   public static final String NUMERIC_CHARACTERS = "numeric-characters";
   @EventFieldDef(
      name = "calendar",
      optional = false,
      description = "Oracle session nls_calendar"
   )
   public static final String CALENDAR = "calendar";
   @EventFieldDef(
      name = "date-language",
      optional = false,
      description = "Oracle session nls_date_language"
   )
   public static final String DATE_LANGUAGE = "date-language";
   @EventFieldDef(
      name = "date-format",
      optional = false,
      description = "Oracle session nls_date_format"
   )
   public static final String DATE_FORMAT = "date-format";
   @EventFieldDef(
      name = "time-format",
      optional = false,
      description = "Oracle session nls_time_format"
   )
   public static final String TIME_FORMAT = "time-format";
   @EventFieldDef(
      name = "timestamp-format",
      optional = false,
      description = "Oracle session nls_timestamp_format"
   )
   public static final String TIMESTAMP_FORMAT = "timestamp-format";
   @EventFieldDef(
      name = "time-zoned-format",
      optional = false,
      description = "Oracle session nls_time_tz_format"
   )
   public static final String TIME_ZONED_FORMAT = "time-zoned-format";
   @EventFieldDef(
      name = "timestamp-zoned-format",
      optional = false,
      description = "Oracle session nls_timestamp_tz_format"
   )
   public static final String TIMESTAMP_ZONED_FORMAT = "timestamp-zoned-format";
   @EventFieldDef(
      name = "comparison",
      optional = false,
      description = "Oracle session nls_comp"
   )
   public static final String COMPARISON = "comparison";
   @EventFieldDef(
      name = "length-semantics",
      optional = false,
      description = "Oracle session nls_length_semantics"
   )
   public static final String LENGTH_SEMANTICS = "length-semantics";
   @EventFieldDef(
      name = "nchar-conversion-exception",
      optional = false,
      description = "Oracle session nls_nchar_conv_excp"
   )
   public static final String NCHAR_CONVERSION_EXCEPTION = "nchar-conversion-exception";
   @EventFieldDef(
      name = "currency",
      optional = false,
      description = "Oracle session nls_currency"
   )
   public static final String CURRENCY = "currency";
   @EventFieldDef(
      name = "iso-currency",
      optional = false,
      description = "Oracle session nls_iso_currency"
   )
   public static final String ISO_CURRENCY = "iso-currency";
   @EventFieldDef(
      name = "dual-currency",
      optional = false,
      description = "Oracle session nls_dual_currency"
   )
   public static final String DUAL_CURRENCY = "dual-currency";
   @EventFieldDef(
      name = "nls_characterset",
      optional = false,
      description = "Oracle session nls_character_set"
   )
   public static final String CHARACTERSET = "nls_characterset";
   @EventFieldDef(
      name = "nls_nchar_characterset",
      optional = false,
      description = "Oracle session nls_nchar_characterset"
   )
   public static final String NATIONAL_CHARACTERSET = "nls_nchar_characterset";
   @EventFieldDef(
      name = "instant",
      optional = false,
      description = "Event instant"
   )
   public static final String INSTANT = "instant";
   private final EventCreator eventCreator = (new EventCreator.Builder("initial-database-state", 1)).withRequiredField("scope").withRequiredField("catalog").withRequiredField("root-instance").withRequiredField("owner-instance").withRequiredField("incarnation").withRequiredField("system-change-number").withRequiredField("database-time-zone").withRequiredField("session-time-zone").withRequiredField("system-date").withRequiredField("system-timestamp").withRequiredField("current-date").withRequiredField("local-timestamp").withRequiredField("current-timestamp").withRequiredField("language").withRequiredField("territory").withRequiredField("sort").withRequiredField("numeric-characters").withRequiredField("calendar").withRequiredField("date-language").withRequiredField("date-format").withRequiredField("time-format").withRequiredField("timestamp-format").withRequiredField("time-zoned-format").withRequiredField("timestamp-zoned-format").withRequiredField("comparison").withRequiredField("length-semantics").withRequiredField("nchar-conversion-exception").withRequiredField("currency").withRequiredField("iso-currency").withRequiredField("dual-currency").withRequiredField("nls_characterset").withRequiredField("nls_nchar_characterset").withRequiredField("instant").build();

   public InitialDatabaseStateEvent(OracleCDCOriginRealm realm) {
      super(realm);
   }

   public EventCreator creator() {
      return this.eventCreator;
   }

   public void cast() throws StageError {
      if (this.enabled()) {
         this.cast(SessionScope.ROOT);
         this.cast(SessionScope.OWNER);
      }

   }

   private void cast(SessionScope scope) throws StageError {
      String rootInstance = OracleSystemValues.getDatabaseInstance(this.realm(), SessionScope.ROOT);
      String ownerInstance = OracleSystemValues.getDatabaseInstance(this.realm(), SessionScope.OWNER);
      DatabaseState databaseState = OracleSystemValues.getCurrentDatabaseState(this.realm(), scope);
      BatchContext batchContext = this.realm().getContext().startBatch();
      this.creator().create(this.realm().getContext(), batchContext).with("scope", scope.getLabel()).with("catalog", databaseState.getCatalog()).with("root-instance", rootInstance != null ? rootInstance : "").with("owner-instance", ownerInstance != null ? ownerInstance : "").with("incarnation", databaseState.getIncarnation().toPlainString()).with("system-change-number", databaseState.getSystemChangeNumber().toPlainString()).with("database-time-zone", databaseState.getDatabaseTimeZone()).with("session-time-zone", databaseState.getSessionTimeZone()).with("system-date", databaseState.getSystemDate()).with("system-timestamp", databaseState.getSystemTimestamp()).with("current-date", databaseState.getCurrentDate()).with("local-timestamp", databaseState.getLocalTimestamp()).with("current-timestamp", databaseState.getCurrentTimestamp()).with("language", databaseState.getLanguage()).with("territory", databaseState.getTerritory()).with("sort", databaseState.getSort()).with("numeric-characters", databaseState.getNumericCharacters()).with("calendar", databaseState.getCalendar()).with("date-language", databaseState.getDateLanguage()).with("date-format", databaseState.getDateFormat()).with("time-format", databaseState.getTimeFormat()).with("timestamp-format", databaseState.getTimestampFormat()).with("time-zoned-format", databaseState.getTimeZonedFormat()).with("timestamp-zoned-format", databaseState.getTimestampZonedFormat()).with("comparison", databaseState.getComparison()).with("length-semantics", databaseState.getLengthSemantics()).with("nchar-conversion-exception", databaseState.getNcharConversionException()).with("currency", databaseState.getCurrency()).with("iso-currency", databaseState.getIsoCurrency()).with("dual-currency", databaseState.getDualCurrency()).with("nls_characterset", databaseState.getCharacterSet()).with("nls_nchar_characterset", databaseState.getNationalCharacterSet()).with("instant", ZonedDateTime.now().format(RuntimeConstants.LOCAL_DATETIME_FORMATTER)).createAndSend();
      if (!this.realm().getContext().processBatch(batchContext)) {
         throw new StageError(OracleCDCOriginError.ORACLE_CDC_1156, new Object[0]);
      }
   }
}
