package com.streamsets.pipeline.stage.processor.parser.sql;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeChooserValues;
import com.streamsets.pipeline.lib.jdbc.parser.sql.UnsupportedFieldTypeValues;

public class SqlParserConfigBean {
   @ConfigDefBean(
      dependencies = {@Dependency(
   configName = "resolveSchema",
   triggeredByValues = {"true"}
)}
   )
   public PrivateHikariConfigBean hikariConfigBean = new PrivateHikariConfigBean();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "SQL Field",
      description = "Field containing the plSql query",
      displayPosition = 10,
      group = "PARSE"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String sqlField;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Target Field",
      description = "Target field to which fields from the SQL query are to be added as sub-fields",
      displayPosition = 20,
      group = "PARSE"
   )
   public String resultFieldPath;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use PEG Parser",
      description = "Optionally use the alternate parser to enhance performance",
      displayPosition = 22,
      group = "PARSE",
      defaultValue = "false"
   )
   public boolean useNewParser;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Parsing Thread Pool Size",
      description = "Number of threads to use to parse. Set 0 to use as many threads as available processors.",
      displayPosition = 23,
      group = "PARSE",
      defaultValue = "1",
      min = 0L
   )
   public int parseThreadPoolSize;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Pseudocolumns in Header",
      description = "Remove pseudocolumns from parsed redolog and place them in pseudocolumns header attributes. Use only when parsing Oracle statements.",
      displayPosition = 24,
      group = "PARSE",
      defaultValue = "false"
   )
   public boolean putPseudocolumnsInHeader;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Resolve Schema from DB",
      description = "Connect to the DB to resolve the schema. Automatically resolves fields to the correct supported types",
      displayPosition = 26,
      group = "PARSE"
   )
   public boolean resolveSchema;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Unsupported Field Type",
      description = "Action to take if an unsupported field type is encountered. When buffering locally, the action is triggered immediately when the record is read without waiting for the commit",
      displayPosition = 30,
      group = "PARSE",
      defaultValue = "TO_ERROR"
   )
   @ValueChooserModel(UnsupportedFieldTypeChooserValues.class)
   public UnsupportedFieldTypeValues unsupportedFieldOp;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Add unsupported fields to records",
      description = "Add values of unsupported fields as unparsed strings to records",
      displayPosition = 40,
      group = "PARSE",
      defaultValue = "false"
   )
   public boolean sendUnsupportedFields;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Include Nulls",
      description = "Includes null values passed from the database from full supplemental logging rather than not returning those fields.",
      displayPosition = 45,
      group = "PARSE",
      defaultValue = "false"
   )
   public boolean allowNulls;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Case Sensitive Names",
      description = "Use for lower or mixed-case database, table and field names. By default, names are changed to all caps. Select only when the database or tables were created with quotation marks around the names.",
      displayPosition = 50,
      group = "PARSE",
      defaultValue = "false"
   )
   public boolean caseSensitive;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Date format",
      description = "Format to use to parse date, time, timestamp fields. ",
      displayPosition = 60,
      group = "PARSE",
      defaultValue = "dd-MM-yyyy HH:mm:ss"
   )
   public String dateFormat = "dd-MM-yyyy HH:mm:ss";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Timestamp with local timezone format",
      description = "Format to use to parse date, time, timestamp fields. ",
      displayPosition = 60,
      group = "PARSE",
      defaultValue = "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS]"
   )
   public String localDatetimeFormat = "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS]";
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Zoned DateTime format",
      description = "Format to use to parse timestamp with timezone fields. ",
      displayPosition = 60,
      group = "PARSE",
      defaultValue = "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS] VV"
   )
   public String zonedDatetimeFormat = "yyyy-MM-dd HH:mm:ss[.SSSSSSSSS] VV";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "DB Time Zone",
      description = "Time Zone that the DB is operating in",
      displayPosition = 999,
      group = "PARSE"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String dbTimeZone;
}
