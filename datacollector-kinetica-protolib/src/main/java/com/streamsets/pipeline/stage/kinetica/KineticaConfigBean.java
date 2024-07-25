package com.streamsets.pipeline.stage.kinetica;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import java.util.List;

public class KineticaConfigBean {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "http://127.0.0.1:9191",
      label = "Kinetica URL",
      description = "URL of the Kinetica Head Node",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "CONNECTION"
   )
   public String url;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      defaultValue = "10000",
      label = "Batch Size",
      description = "Bulk Inserter batch size",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "CONNECTION"
   )
   public int batchSize;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Transport Compression",
      description = "Compress data sent to Kinetica",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "CONNECTION"
   )
   public boolean transportCompressionEnabled;
   @ConfigDef(
      required = false,
      type = Type.BOOLEAN,
      label = "Disable Multihead Ingest",
      description = "If set, all inserts wil be routed to the Kinetica Head Node. If not set, multihead ingest will be used when applicable for sharded tables",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "CONNECTION"
   )
   public boolean disableMultihead;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "IP Regex",
      description = "Regex expression to filter Kinetica Host names",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      group = "CONNECTION"
   )
   public String ipRegex;
   @ConfigDef(
      required = false,
      type = Type.LIST,
      label = "Custom Worker URL List",
      description = "Worker node URLs that will override the default worker node URLs. Worker URLs must be added in order and all ranks must be included.",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "CONNECTION"
   )
   public List customWorkerUrlList;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Table Name",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "TABLE"
   )
   public String tableName;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Update On Existing PK",
      description = "If set, inserted rows with existing primary key will perform updates; if false, inserted rows with existing primary key will be ignored",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "TABLE"
   )
   public boolean updateOnExistingPk;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Username",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      defaultValue = "",
      label = "Password",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   public CredentialValue password;
}
