package com.streamsets.pipeline.stage.destination.datalake;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.api.el.SdcEL;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import java.util.List;

/** @deprecated */
@Deprecated
public class DataLakeConfigBean {
   public static final String ADLS_CONFIG_BEAN_PREFIX = "dataLakeConfig.";
   public static final String ADLS_CONFIG_ACCOUNT_FQDN = "dataLakeConfig.accountFQDN";
   public static final String ADLS_CONFIG_CLIENT_KEY = "dataLakeConfig.clientKey";
   public static final String ADLS_CONFIG_CLIENT_ID = "dataLakeConfig.clientId";
   public static final String ADLS_CONFIG_AUTH_ENDPOINT = "dataLakeConfig.authTokenEndpoint";
   private static final String ADLS_DATA_FORMAT_CONFIG_PREFIX = "dataLakeConfig.dataFormatConfig";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application ID",
      description = "Azure Application ID.",
      displayPosition = 10,
      group = "#0"
   )
   public CredentialValue clientId;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "https://login.microsoftonline.com/example-example",
      label = "Auth Token Endpoint",
      description = "Azure Auth Token Endpoint.",
      displayPosition = 20,
      group = "#0"
   )
   public CredentialValue authTokenEndpoint;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "example.azuredatalakestore.net",
      label = "Account FQDN",
      description = "full account FQDN, not just the account name.",
      displayPosition = 30,
      group = "#0"
   )
   public CredentialValue accountFQDN;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Application Key",
      description = "Azure Application Key.",
      displayPosition = 40,
      group = "#0"
   )
   public CredentialValue clientKey;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      elDefs = {SdcEL.class},
      defaultValue = "sdc-${sdc:id()}",
      label = "Files Prefix",
      displayPosition = 100,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT"
   )
   public String uniquePrefix;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Files Suffix",
      defaultValue = "",
      description = "File name suffix e.g.'txt'",
      displayPosition = 101,
      group = "OUTPUT",
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "AVRO", "BINARY", "PROTOBUF"}
   )
   public String fileNameSuffix;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Directory in Header",
      description = "The directory is defined by the 'targetDirectory' record header attribute instead of the Directory Template configuration property.",
      displayPosition = 102,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT"
   )
   public boolean dirPathTemplateInHeader;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      defaultValue = "/tmp/out/${YYYY()}-${MM()}-${DD()}-${hh()}",
      label = "Directory Template",
      displayPosition = 110,
      group = "OUTPUT",
      dependsOn = "dirPathTemplateInHeader",
      triggeredByValue = {"false"}
   )
   public String dirPathTemplate;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Data Time Zone",
      description = "Time zone to use to resolve the date time of a time-based partition prefix",
      displayPosition = 120,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${time:now()}",
      label = "Time Basis",
      description = "Time basis to use for a record. Enter an expression that evaluates to a datetime. To use the processing time, enter ${time:now()}. To use field values, use '${record:value(\"<field path>\")}'.",
      displayPosition = 130,
      group = "OUTPUT",
      displayMode = DisplayMode.ADVANCED,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT
   )
   public String timeDriver;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Max Records in File",
      description = "Number of records that triggers the creation of a new file. Use 0 to opt out.",
      displayPosition = 135,
      group = "OUTPUT",
      min = 0L,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "AVRO", "BINARY", "PROTOBUF"}
   )
   public long maxRecordsPerFile;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "0",
      label = "Max File Size (MB)",
      description = "Exceeding this size triggers the creation of a new file. Use 0 to opt out.",
      displayPosition = 136,
      group = "OUTPUT",
      min = 0L,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "AVRO", "BINARY", "PROTOBUF"}
   )
   public long maxFileSize;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "${1 * HOURS}",
      label = "Idle Timeout",
      description = "Maximum time for a file to remain idle. After no records are written to a file for the specified time, the destination closes the file. Enter a number to specify a value in seconds. You can also use the MINUTES or HOURS constants in an expression. Use -1 to opt out of a timeout.",
      group = "OUTPUT",
      displayPosition = 137,
      elDefs = {TimeEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "dataFormat",
      triggeredByValue = {"TEXT", "JSON", "DELIMITED", "AVRO", "BINARY", "PROTOBUF"}
   )
   public String idleTimeout;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "Use Roll Attribute",
      description = "Closes the current file and creates a new file when processing a record with the specified roll attribute",
      displayPosition = 138,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT"
   )
   public boolean rollIfHeader;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "roll",
      label = "Roll Attribute Name",
      description = "Name of the roll attribute",
      displayPosition = 138,
      group = "OUTPUT",
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "rollIfHeader",
      triggeredByValue = {"true"}
   )
   public String rollHeaderName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "Validate Directory Permissions",
      description = "When checked, ADLS destination will create test file in configured target directory to verify access privileges.",
      displayPosition = 140,
      displayMode = DisplayMode.ADVANCED,
      group = "OUTPUT"
   )
   public boolean checkPermission;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data format to use when writing records to Azure Data Lake Storage",
      displayPosition = 200,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataFormatConfig = new DataGeneratorFormatConfig();

   public void init(Stage.Context context, List issues) {
      if (this.uniquePrefix == null) {
         this.uniquePrefix = "";
      }

      if (this.fileNameSuffix == null) {
         this.fileNameSuffix = "";
      }

      this.dataFormatConfig.init(context, this.dataFormat, Groups.DATALAKE.name(), "dataLakeConfig.dataFormatConfig", issues);
   }
}
