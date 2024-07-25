package com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.MultiValueChooserModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeChooserValues;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.CDCSourceConfigBean;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordContentsChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.RecordContentsValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.Wal2JsonFormatChooserValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.postgres.common.Wal2JsonFormatValues;
import java.util.List;

public class PostgresCDCConfigBean {
   @ConfigDefBean
   public CDCSourceConfigBean baseConfigBean = new CDCSourceConfigBean();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Database Time Zone",
      description = "Time zone that the database operates in.",
      displayPosition = 40,
      group = "CDC",
      defaultValue = "UTC",
      evaluation = Evaluation.EXPLICIT
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String dbTimeZone = "UTC";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Initial Change",
      description = "Determines where to start reading.",
      displayPosition = 50,
      group = "CDC",
      defaultValue = "LATEST"
   )
   @ValueChooserModel(StartChooserValues.class)
   public StartValues startValue;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Start Date",
      description = "Datetime to use for the initial change. Use the following format: MM-DD-YYYY HH24:MM:SS.",
      displayPosition = 60,
      group = "CDC",
      dependsOn = "startValue",
      triggeredByValue = {"DATE"}
   )
   public String startDate;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Start LSN",
      description = "Logical Sequence Number to use for the initial change.",
      displayPosition = 70,
      group = "CDC",
      dependsOn = "startValue",
      triggeredByValue = {"LSN"}
   )
   public String startLSN;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Remove Replication Slot on Close",
      description = "Removing on close means no WAL updates for that slot will be generated, but system performance will not be impacted.",
      displayPosition = 80,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean removeSlotOnClose;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Replication Slot",
      description = "Name of slot to create.",
      displayPosition = 90,
      group = "CDC",
      defaultValue = "sdc"
   )
   public String slot;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Minimum PostgreSQL Version",
      description = "Minimum PostgreSQL version to assume.",
      defaultValue = "NINEFOUR",
      displayPosition = 100,
      group = "CDC"
   )
   @ValueChooserModel(PgVerChooserValues.class)
   public PgVersionValues minVersion;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Operations",
      description = "Operations to capture as records. All other operations are ignored.",
      displayPosition = 110,
      group = "CDC",
      defaultValue = "[\"INSERT\", \"UPDATE\", \"DELETE\"]"
   )
   @MultiValueChooserModel(PostgresChangeTypesChooserValues.class)
   public List postgresChangeTypes;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Wal2Json Format",
      description = "Ingestion format to use with wal2json. When using PostgresSQL wal2json plugin version 2.0 or higher, setting this value to 'Operation' will give better performance.",
      displayPosition = 120,
      group = "CDC",
      defaultValue = "TRANSACTION"
   )
   @ValueChooserModel(Wal2JsonFormatChooserValues.class)
   public Wal2JsonFormatValues wal2jsonFormat;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Record Contents",
      description = "Determines if a record contains the data from a full transaction or from an single operation.",
      displayPosition = 130,
      group = "CDC",
      defaultValue = "TRANSACTION"
   )
   @ValueChooserModel(RecordContentsChooserValues.class)
   public RecordContentsValues recordContents;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Batch Wait Time (ms)",
      description = "Maximum amount of time to wait for data before sending a partial or empty batch.",
      displayPosition = 140,
      group = "CDC",
      defaultValue = "15000",
      min = 1L,
      max = 2147483647L
   )
   public long maxBatchWaitTime = 1000L;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Unsupported Field Type",
      description = "Action to take if an unsupported field type is encountered.",
      displayPosition = 110,
      group = "CDC",
      defaultValue = "TO_ERROR"
   )
   @ValueChooserModel(UnsupportedFieldTypeChooserValues.class)
   public UnsupportedFieldTypeValues unsupportedFieldOp;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Add Unsupported Fields",
      description = "Add values of unsupported fields as unparsed strings to records.",
      displayPosition = 150,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean sendUnsupportedFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Parse Datetimes",
      description = "Parse dates and times as DATETIME instead of STRING.",
      displayPosition = 160,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean parseDateTime;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Query Timeout",
      description = "Time to wait before timing out a WAL query and returning the batch.",
      displayPosition = 170,
      group = "CDC",
      defaultValue = "${5 * MINUTES}",
      elDefs = {TimeEL.class},
      min = 1L,
      max = 2147483647L
   )
   public int queryTimeout;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Poll Interval",
      description = "Interval between checking for CDC updates when no data (in milliseconds).",
      displayPosition = 180,
      group = "CDC",
      defaultValue = "${1 * SECONDS * 1000}",
      elDefs = {TimeEL.class},
      min = 1L,
      max = 2147483647L
   )
   public int pollInterval;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Status Interval",
      description = "Interval between sending heart beats to Postgres. It should be less than wal_sender_timeout.",
      displayPosition = 190,
      group = "CDC",
      defaultValue = "${30 * SECONDS}",
      elDefs = {TimeEL.class},
      min = 1L,
      max = 2147483647L
   )
   public int statusInterval;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "CDC Generator Queue Size",
      description = "CDC Generator Queue Size.",
      displayPosition = 200,
      group = "CDC",
      defaultValue = "500",
      min = 1L,
      max = 2147483647L
   )
   public int generatorQueueMaxSize;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Replication Type",
      description = "Database support.",
      displayPosition = 40,
      group = "CDC",
      defaultValue = "database"
   )
   public String replicationType;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Output Decoder",
      description = "Output Decoder installed in Postgres.",
      displayPosition = 40,
      group = "CDC",
      defaultValue = "WAL2JSON"
   )
   @ValueChooserModel(DecoderChooserValues.class)
   public DecoderValues decoderValue;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Parse SQL Query",
      description = "",
      displayPosition = 40,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean parseQuery;
}
