package com.streamsets.pipeline.stage.origin.jdbc.cdc.oracle;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeChooserValues;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeValues;
import com.streamsets.pipeline.stage.origin.jdbc.cdc.CDCSourceConfigBean;

public class OracleCDCConfigBean {
   @ConfigDefBean
   public CDCSourceConfigBean baseConfigBean = new CDCSourceConfigBean();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Batch Wait Time (secs)",
      description = "Maximum amount of time to wait to fill a batch before sending it. If it's set to 0 it will wait until the batch is full (according the Max Batch Size config) or until the  log miner is not producing any record for 1 second.",
      displayPosition = 40,
      group = "JDBC",
      min = 0L,
      max = 2147483647L
   )
   public int maxBatchWaitTimeSecs;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "PDB",
      description = "The pluggable database containing the database. Required for Oracle 12c if PDB is used.",
      displayPosition = 50,
      group = "JDBC"
   )
   public String pdb;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Initial Change",
      description = "Determines where to start reading",
      displayPosition = 40,
      group = "CDC",
      defaultValue = "LATEST"
   )
   @ValueChooserModel(StartChooserValues.class)
   public StartValues startValue;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Start Date",
      description = "Datetime to use for the initial change. Use the following format: DD-MM-YYYY HH24:MM:SS.",
      displayPosition = 50,
      group = "CDC",
      dependsOn = "startValue",
      triggeredByValue = {"DATE"}
   )
   public String startDate;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Start SCN",
      description = "System change number to use for the initial change",
      displayPosition = 60,
      group = "CDC",
      dependsOn = "startValue",
      triggeredByValue = {"SCN"}
   )
   public String startSCN;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Dictionary Source",
      description = "Location of the LogMiner dictionary",
      displayPosition = 70,
      group = "CDC"
   )
   @ValueChooserModel(DictionaryChooserValues.class)
   public DictionaryValues dictionary;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Buffer Changes Locally",
      description = "Buffer changes in SDC memory or on Disk. Use this to reduce PGA memory usage on the DB",
      displayPosition = 80,
      group = "CDC",
      defaultValue = "true"
   )
   public boolean bufferLocally;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Buffer Location",
      displayPosition = 90,
      group = "CDC",
      defaultValue = "IN_MEMORY",
      dependsOn = "bufferLocally",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(BufferingChooserValues.class)
   public BufferingValues bufferLocation;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Buffer Directory",
      description = "Directory where Oracle CDC buffers changes. The directory must exist and be writable and readable by the user who starts Data Collector.",
      displayPosition = 91,
      group = "CDC",
      dependsOn = "bufferLocation",
      triggeredByValue = {"ON_DISK"}
   )
   public String bufferDirectory;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Fetch Strategy",
      description = "Strategy to apply when buffering LogMiner results before starting records processing for a given LogMiner window.",
      displayPosition = 95,
      group = "CDC",
      defaultValue = "DIRECT",
      dependsOn = "disableContinuousMine",
      triggeredByValue = {"true"}
   )
   @ValueChooserModel(FetchChooserValues.class)
   public FetchValues fetchStrategy;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Fetch Overflow",
      description = "When using fetch strategy Queue in Memory with Overflow on Disk, it indicates the maximum number of records to place in memory before overflowing to disk. -1 indicates never overflow; it is equivalent to strategy Queue in Memory. 0 indicates always overflow; it is equivalent to strategy Queue on Disk.",
      displayPosition = 96,
      group = "CDC",
      min = -1L,
      defaultValue = "500000",
      dependencies = {@Dependency(
   configName = "disableContinuousMine",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "fetchStrategy",
   triggeredByValues = {"MEMORY_OVERFLOW_DISK"}
)}
   )
   public int fetchOverflow;
   @ConfigDef(
      displayMode = DisplayMode.BASIC,
      required = true,
      type = Type.NUMBER,
      label = "Records Cache Size (records)",
      description = "Maximum size of the internal in-memory cache of records ready to be sent to batch. Use a positive number to indicate an absolute value (small values, less than 500, can cause data congestion, deadlocks or even data loss; try to avoid them as much as possible). Use a negative value to indicate a multiple of the batch size.You can use this setting to control memory consumption.",
      displayPosition = 98,
      group = "CDC",
      defaultValue = "-2",
      min = -2147483648L,
      max = 2147483647L
   )
   public int recordsCacheSize;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Discard Old Uncommitted Transactions",
      description = "If uncommitted transactions have gone past the transaction window, discard them. If unchecked, such transactions are sent to error",
      displayPosition = 100,
      group = "CDC",
      dependsOn = "bufferLocally",
      triggeredByValue = {"true"},
      defaultValue = "false"
   )
   public boolean discardExpired;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Unsupported Field Type",
      description = "Action to take if an unsupported field type is encountered. When buffering locally, the action is triggered immediately when the record is read without waiting for the commit",
      displayPosition = 110,
      group = "CDC",
      defaultValue = "TO_ERROR"
   )
   @ValueChooserModel(UnsupportedFieldTypeChooserValues.class)
   public UnsupportedFieldTypeValues unsupportedFieldOp;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Add unsupported fields to records",
      description = "Add values of unsupported fields as unparsed strings to records",
      displayPosition = 115,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean sendUnsupportedFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Scan Unsupported Operations",
      description = "Configure LogMiner to parse and raise errors for unsupported operations.",
      displayPosition = 116,
      group = "ADVANCED",
      defaultValue = "false"
   )
   public boolean scanUnsupportedOperations;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include Nulls",
      description = "Includes null values passed from the database from full supplemental logging rather than not returning those fields.",
      displayPosition = 120,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean allowNulls;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Convert Timestamp To String",
      description = "Rather then representing timestamps as Data Collector DATETIME type, use String.",
      displayPosition = 125,
      group = "CDC"
   )
   public boolean convertTimestampToString;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Transaction Length",
      description = "Time window to look for changes within a transaction before commit (in seconds)",
      displayPosition = 130,
      group = "CDC",
      elDefs = {TimeEL.class},
      defaultValue = "${1 * HOURS}"
   )
   public long txnWindow;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "LogMiner Session Window",
      description = "Time window of time a LogMiner session should be kept open. Must be greater than or equal to Maximum Transaction Length. Keeping this small will reduce memory usage on Oracle.",
      displayPosition = 140,
      group = "CDC",
      elDefs = {TimeEL.class},
      defaultValue = "${2 * HOURS}"
   )
   public long logminerWindow;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Parse SQL Query",
      description = "Parse the SQL Query read from LogMiner into an SDC record. If unselected, the unparsed SQL statement is inserted into the /sql field",
      displayPosition = 150,
      group = "CDC",
      defaultValue = "true"
   )
   public boolean parseQuery;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Pseudocolumns in Header",
      description = "Remove pseudocolumns from parsed redolog and place them in pseudocolumns header attributes. ROWID will always be removed and (additionally) inserted into field /ROWID",
      displayPosition = 160,
      group = "CDC",
      dependsOn = "parseQuery",
      triggeredByValue = {"true"},
      defaultValue = "false"
   )
   public boolean putPseudocolumnsInHeader;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Send Redo Query in Headers",
      description = "Send the actual redo query returned by LogMiner in record headers",
      displayPosition = 170,
      group = "CDC",
      defaultValue = "false"
   )
   public boolean keepOriginalQuery;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "JDBC Fetch Size for Current Window",
      description = "JDBC fetch size used for the current LogMiner session window. Strongly recommended to use 1 in order to make data available as soon as Oracle CDC origin receive redo logs",
      displayPosition = 1,
      group = "ADVANCED",
      min = 1L,
      defaultValue = "1"
   )
   public int fetchSizeLatest;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "JDBC Fetch Size for Past Windows",
      description = "Used for past LogMiner session windows. To reduce latency, set this lower if the write rate to the tables is low.",
      displayPosition = 5,
      group = "ADVANCED",
      min = 1L,
      defaultValue = "1"
   )
   public int jdbcFetchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Time between Session Windows (ms)",
      description = "Time to wait after one LogMiner session has been completely ingested. This ensures a minimum LogMiner window size.",
      displayPosition = 6,
      group = "ADVANCED",
      min = 0L,
      defaultValue = "5000"
   )
   public int windowWaitTime;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Time after Session Window Start (ms)",
      description = "Time to wait after one LogMiner session has been started. This ensures Oracle is given enough time to finish setup before ingesting.",
      displayPosition = 7,
      group = "ADVANCED",
      min = 0L,
      defaultValue = "5000"
   )
   public int windowWarmupTime;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Minimum Lag from Database Time (sec)",
      description = "Operations not older than this lag will not be ingested until distance between operation time and current database time is greater than this setting.",
      displayPosition = 8,
      group = "ADVANCED",
      min = 0L,
      defaultValue = "1"
   )
   public int minimumOperationDistance;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use PEG Parser",
      description = "Optionally use the alternate parser to enhance performance",
      displayPosition = 9,
      group = "ADVANCED",
      dependsOn = "parseQuery",
      triggeredByValue = {"true"},
      defaultValue = "false"
   )
   public boolean useNewParser;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Enable BLOB and CLOB columns processing",
      description = "Enable to process the values of BLOB/CLOB columns. Disable to replace them with null values",
      displayPosition = 50,
      group = "ADVANCED",
      defaultValue = "false"
   )
   public boolean lobsEnabled;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum LOB size",
      description = "Maximum LOB units (bytes for BLOB, characters for CLOB) to include in a record. Records bigger than this size will be discarded. Use 0 to disable this limit",
      displayPosition = 51,
      group = "ADVANCED",
      defaultValue = "0",
      dependsOn = "lobsEnabled",
      triggeredByValue = {"true"}
   )
   public int maxLobSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Parsing Thread Pool Size",
      description = "Number of threads to use to parse",
      displayPosition = 20,
      group = "ADVANCED",
      dependencies = {@Dependency(
   configName = "parseQuery",
   triggeredByValues = {"true"}
), @Dependency(
   configName = "bufferLocally",
   triggeredByValues = {"true"}
)},
      defaultValue = "1",
      min = 1L
   )
   public int parseThreadPoolSize;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Disable Continuous Mine",
      description = "Disables the Continuous Mine option for supported Oracle versions (earlier than 19c) ",
      displayPosition = 40,
      group = "ADVANCED",
      defaultValue = "false"
   )
   public boolean disableContinuousMine;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "DB Time Zone",
      description = "Time Zone that the DB is operating in",
      displayPosition = 180,
      group = "CDC"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String dbTimeZone;
}
