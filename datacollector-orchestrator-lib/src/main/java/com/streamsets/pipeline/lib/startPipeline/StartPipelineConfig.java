package com.streamsets.pipeline.lib.startPipeline;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.List;

public class StartPipelineConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Task Name",
      description = "Task name to use in the generated record. Must be unique within the pipeline.",
      displayPosition = 5,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   public String taskName;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "http://localhost:18630",
      label = "Execution Engine URL",
      description = "URL of Data Collector, Edge, or Transformer to run the pipelines",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   public String baseUrl = "http://localhost:18630";
   @ConfigDef(
      label = "Pipelines",
      required = true,
      type = Type.MODEL,
      description = "Pipelines to start in parallel",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   @ListBeanModel
   public List pipelineIdConfigList;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Reset Origin",
      description = "When possible, resets the origin before starting a pipeline",
      defaultValue = "false",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   public boolean resetOrigin = false;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Control Hub Enabled",
      description = "Indicates the execution engine is registered with Control Hub",
      defaultValue = "false",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   public boolean controlHubEnabled = false;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "https://cloud.streamsets.com",
      label = "Control Hub URL",
      description = "Control Hub URL",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE",
      dependsOn = "controlHubEnabled",
      triggeredByValue = {"true"}
   )
   public String controlHubUrl = "https://cloud.streamsets.com";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Run in Background",
      description = "Run started pipelines in the background and pass the record to the next stage immediately. If not selected, the record passes downstream after all started pipelines finish.",
      defaultValue = "false",
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   public boolean runInBackground = false;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5000",
      label = "Status Check Interval",
      description = "Milliseconds to wait between pipeline status checks",
      displayPosition = 80,
      displayMode = DisplayMode.ADVANCED,
      group = "PIPELINE",
      min = 0L,
      max = 2147483647L,
      dependsOn = "runInBackground",
      triggeredByValue = {"false"}
   )
   public int waitTime;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "User Name",
      description = "User to run the pipeline. Enter a Data Collector, Edge, or Transformer user, or specify a Control Hub user for execution engines registered with Control Hub",
      defaultValue = "admin",
      displayPosition = 81,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   public CredentialValue username = () -> {
      return "admin";
   };
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Password",
      description = "Password",
      defaultValue = "admin",
      displayPosition = 82,
      displayMode = DisplayMode.BASIC,
      group = "CREDENTIALS"
   )
   public CredentialValue password = () -> {
      return "admin";
   };
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfig = new TlsConfigBean();
}
