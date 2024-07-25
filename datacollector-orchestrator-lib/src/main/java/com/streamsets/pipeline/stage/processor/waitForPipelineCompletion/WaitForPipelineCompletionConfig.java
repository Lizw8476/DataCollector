package com.streamsets.pipeline.stage.processor.waitForPipelineCompletion;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;

public class WaitForPipelineCompletionConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "http://localhost:18630",
      label = "Execution Engine URL",
      description = "URL of Data Collector, Edge, or Transformer running the pipelines",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE"
   )
   public String baseUrl = "http://localhost:18630";
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Control Hub Enabled",
      description = "Indicates if the execution engine is registered with Control Hub",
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
      description = "Control Hub URL where the execution engine is registered",
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "PIPELINE",
      dependsOn = "controlHubEnabled",
      triggeredByValue = {"true"}
   )
   public String controlHubUrl = "https://cloud.streamsets.com";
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
      max = 2147483647L
   )
   public int waitTime;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "User Name",
      description = "User to perform status checks. Enter an execution engine user or a Control Hub user if the engine is registered with Control Hub.",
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
