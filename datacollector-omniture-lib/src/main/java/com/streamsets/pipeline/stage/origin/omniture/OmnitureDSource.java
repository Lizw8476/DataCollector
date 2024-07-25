package com.streamsets.pipeline.stage.origin.omniture;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigGroups;
import com.streamsets.pipeline.api.ExecutionMode;
import com.streamsets.pipeline.api.GenerateResourceBundle;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Mode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.base.configurablestage.DSource;
import com.streamsets.pipeline.api.credential.CredentialValue;

/** @deprecated */
@StageDef(
   version = 2,
   label = "Omniture",
   description = "Retrieves Omniture reports via the REST API.",
   icon = "omniture_icon.png",
   execution = {ExecutionMode.STANDALONE},
   recordsByRef = true,
   beta = true,
   upgrader = OmnitureSourceUpgrader.class,
   upgraderDef = "upgrader/OmnitureDSource.yaml",
   onlineHelpRefUrl = "index.html?contextID=task_of4_wpw_1s"
)
@Deprecated
@ConfigGroups(Groups.class)
@GenerateResourceBundle
public class OmnitureDSource extends DSource {
   @ConfigDefBean(
      groups = {"PROXY"}
   )
   public HttpProxyConfigBean proxySettings = new HttpProxyConfigBean();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Omniture REST URL",
      defaultValue = "https://api2.omniture.com/admin/1.4/rest/",
      description = "Specify the Omniture REST endpoint",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "OMNITURE"
   )
   public String resourceUrl;
   @ConfigDef(
      required = true,
      type = Type.TEXT,
      label = "Omniture Report Description",
      description = "Report description to queue",
      displayPosition = 15,
      displayMode = DisplayMode.BASIC,
      mode = Mode.JSON,
      dependsOn = "httpMode",
      lines = 5,
      triggeredByValue = {"POLLING"},
      group = "REPORT"
   )
   public String reportDescription;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Request Timeout",
      defaultValue = "3000",
      description = "HTTP request timeout in milliseconds.",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "OMNITURE"
   )
   public long requestTimeoutMillis;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      defaultValue = "POLLING",
      displayPosition = 25,
      displayMode = DisplayMode.BASIC,
      group = "OMNITURE"
   )
   @ValueChooserModel(HttpClientModeChooserValues.class)
   public HttpClientMode httpMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Report Request Interval (ms)",
      defaultValue = "5000",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "OMNITURE",
      dependsOn = "httpMode",
      triggeredByValue = {"POLLING"}
   )
   public long pollingInterval;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Max Batch Size (reports)",
      defaultValue = "1",
      description = "Maximum number of response entities to queue (e.g. JSON objects).",
      displayPosition = 35,
      displayMode = DisplayMode.ADVANCED,
      group = "OMNITURE"
   )
   public int batchSize;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Batch Wait Time (ms)",
      defaultValue = "5000",
      description = "Maximum amount of time to wait to fill a batch before sending it",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "OMNITURE"
   )
   public long maxBatchWaitTime;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Username",
      description = "Omniture Username",
      displayPosition = 45,
      displayMode = DisplayMode.BASIC,
      group = "OMNITURE"
   )
   public CredentialValue username;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Shared Secret",
      description = "Omniture Shared Secret",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      group = "OMNITURE"
   )
   public CredentialValue sharedSecret;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Use Proxy",
      description = "Whether or not HTTP proxy should be used for connection",
      defaultValue = "false",
      displayPosition = 60,
      displayMode = DisplayMode.ADVANCED,
      group = "OMNITURE"
   )
   public boolean useProxy;

   protected Source createSource() {
      OmnitureConfig config = new OmnitureConfig();
      config.setPollingInterval(this.pollingInterval);
      config.setMaxBatchWaitTime(this.maxBatchWaitTime);
      config.setBatchSize(this.batchSize);
      config.setHttpMode(this.httpMode);
      config.setReportDescription(this.reportDescription);
      config.setRequestTimeoutMillis(this.requestTimeoutMillis);
      config.setResourceUrl(this.resourceUrl);
      config.setSharedSecret(this.sharedSecret);
      config.setUsername(this.username);
      if (this.useProxy) {
         config.setProxySettings(this.proxySettings);
      }

      return new OmnitureSource(config);
   }
}
