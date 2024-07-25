package com.streamsets.pipeline.stage.lib.common.snowflake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.stage.lib.common.snowflake.fileformat.SnowflakeFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.CsvFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.FileFormat;
import com.streamsets.stage.config.data.fileformat.JsonFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.ParquetFileFormatConfig;
import com.streamsets.stage.config.data.fileformat.QuotingMode;
import com.streamsets.stage.config.data.fileformat.StringSerializableFileFormatConfig;
import com.streamsets.stage.config.definitions.DataConfigs;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public abstract class SnowflakeBaseDataConfig implements DataConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(SnowflakeBaseDataConfig.class);
   @ConfigDef(
      required = true,
      defaultValue = "CSV",
      type = Type.MODEL,
      label = "Staging File Format",
      displayPosition = 5,
      group = "FILE_FORMAT"
   )
   @ValueChooserModel(SnowflakeFileFormatChooserValues.class)
   public FileFormat fileFormat;
   @ConfigDef(
      required = false,
      displayMode = DisplayMode.ADVANCED,
      type = Type.STRING,
      label = "Snowflake File Format",
      description = "If there is no File Format specified, it gets created and dropped as needed",
      displayPosition = 6,
      group = "FILE_FORMAT"
   )
   public String fileFormatName;
   @ConfigDef(
      displayMode = DisplayMode.ADVANCED,
      required = true,
      defaultValue = "true",
      type = Type.BOOLEAN,
      label = "Defaults from Snowflake File Format",
      description = "If enabled and Snowflake File Format is specified, uses properties defined in Snowflake. Else, uses defaults values configured",
      displayPosition = 40,
      group = "FILE_FORMAT",
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"CSV"}
)}
   )
   public boolean defaultsFromSnowflake;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"CSV", "JSON"}
)}
   )
   public StringSerializableFileFormatConfig stringSerializableFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "defaultsFromSnowflake",
   triggeredByValues = {"false"}
), @Dependency(
   configName = "fileFormat",
   triggeredByValues = {"CSV"}
)}
   )
   public CsvFileFormatConfig csvFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"JSON"}
)}
   )
   public JsonFileFormatConfig jsonFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "fileFormat",
   triggeredByValues = {"PARQUET"}
)}
   )
   public ParquetFileFormatConfig parquetFileFormatConfig;
   @ConfigDefBean(
      groups = {"FILE_FORMAT"},
      dependencies = {@Dependency(
   configName = "defaultsFromSnowflake",
   triggeredByValues = {"false"}
)}
   )
   public SnowflakeFileFormatConfig snowflakeFileFormatConfig;

   public SnowflakeBaseDataConfig() {
      this.fileFormat = FileFormat.CSV;
      this.fileFormatName = "";
      this.defaultsFromSnowflake = true;
   }

   public FileFormat getFileFormat() {
      return this.fileFormat;
   }

   public List setFileFormatDefaultsFromSnowflake(Statement statement, String entityName) throws SQLException {
      List issues = new ArrayList();
      ResultSet fileFormatResultSet = statement.executeQuery("describe file format " + entityName);

      try {
         Map fileFormatProperties = new HashMap();

         label35:
         while(true) {
            if (!fileFormatResultSet.next()) {
               switch (this.getFileFormat()) {
                  case CSV:
                     this.setCSVFileFormatDefaultsFromSnowflake(fileFormatProperties);
                  case JSON:
                  case PARQUET:
                  default:
                     break label35;
               }
            }

            fileFormatProperties.put(fileFormatResultSet.getString("property"), fileFormatResultSet.getString("property_value"));
         }
      } catch (Throwable var8) {
         if (fileFormatResultSet != null) {
            try {
               fileFormatResultSet.close();
            } catch (Throwable var7) {
               var8.addSuppressed(var7);
            }
         }

         throw var8;
      }

      if (fileFormatResultSet != null) {
         fileFormatResultSet.close();
      }

      return issues;
   }

   public void setCSVFileFormatDefaultsFromSnowflake(Map fileFormatProperties) {
      boolean hasEscape = false;
      Iterator var3 = fileFormatProperties.entrySet().iterator();

      while(var3.hasNext()) {
         Map.Entry entry = (Map.Entry)var3.next();
         String property = (String)entry.getKey();
         String propertyValue = (String)entry.getValue();
         switch (property) {
            case "FIELD_DELIMITER":
               this.csvFileFormatConfig.columnSeparator = propertyValue.charAt(0);
               break;
            case "FIELD_OPTIONALLY_ENCLOSED_BY":
               if (!propertyValue.equals("NONE")) {
                  this.csvFileFormatConfig.quotingMode = QuotingMode.QUOTED;
                  this.csvFileFormatConfig.quoteChar = propertyValue.charAt(0);
               }
               break;
            case "ESCAPE":
               if (!propertyValue.equals("NONE")) {
                  this.csvFileFormatConfig.quotingMode = QuotingMode.ESCAPED;
                  this.csvFileFormatConfig.escapeChar = propertyValue.charAt(0);
                  hasEscape = true;
               }
               break;
            case "ESCAPE_UNENCLOSED_FIELD":
               if (!hasEscape && !propertyValue.equals("NONE")) {
                  this.csvFileFormatConfig.quotingMode = QuotingMode.ESCAPED;
                  this.csvFileFormatConfig.escapeChar = propertyValue.charAt(0);
               }
               break;
            case "TRIM_SPACE":
               this.snowflakeFileFormatConfig.trimSpaces = Boolean.parseBoolean(propertyValue);
               break;
            case "NULL_IF":
               String[] nullIfValues = propertyValue.substring(1, propertyValue.length() - 1).split("\"%s\"");
               this.snowflakeFileFormatConfig.nullIf.addAll(Arrays.asList(nullIfValues));
         }
      }

   }

   public CsvFileFormatConfig getCsvFileFormatConfig() {
      this.csvFileFormatConfig.trimSpaces = this.snowflakeFileFormatConfig.isTrimSpaces();
      return this.csvFileFormatConfig;
   }

   public JsonFileFormatConfig getJsonFileFormatConfig() {
      return this.jsonFileFormatConfig;
   }

   public ParquetFileFormatConfig getParquetFileFormatConfig() {
      return this.parquetFileFormatConfig;
   }

   public StringSerializableFileFormatConfig getStringSerializableFileFormatConfig() {
      return this.stringSerializableFileFormatConfig;
   }

   public SnowflakeFileFormatConfig getSnowflakeFileFormatConfig() {
      return this.snowflakeFileFormatConfig;
   }

   public String getFileFormatName() {
      return this.fileFormatName;
   }

   public boolean isDefaultsFromSnowflake() {
      return this.defaultsFromSnowflake;
   }
}
