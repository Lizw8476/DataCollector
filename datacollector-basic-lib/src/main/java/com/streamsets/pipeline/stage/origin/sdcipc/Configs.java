package com.streamsets.pipeline.stage.origin.sdcipc;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.http.HttpConfigs;
import com.streamsets.pipeline.lib.tls.TlsConfigBean;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class Configs extends HttpConfigs {
   private static final Logger LOG = LoggerFactory.getLogger(Configs.class);
   private static final String CONFIG_PREFIX = "config.";
   private static final String PORT = "config.port";
   @ConfigDefBean(
      groups = {"TLS"}
   )
   public TlsConfigBean tlsConfigBean = new TlsConfigBean();
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "20000",
      label = "SDC RPC Listening Port",
      description = "Port number to listen for data. Must match one of the port numbers used by the SDC RPC destination of the origin pipeline.",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "RPC",
      min = 1L,
      max = 65535L
   )
   public int port;
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "SDC RPC ID",
      description = "User-defined ID. Must match the SDC RPC ID used by the SDC RPC destination of the origin pipeline.",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "RPC"
   )
   public CredentialValue appId = () -> {
      return "";
   };
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "5",
      label = "Batch Wait Time (secs)",
      description = "Maximum amount of time to wait for a batch before sending an empty one",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "RPC",
      min = 1L,
      max = 2147483647L
   )
   public int maxWaitTimeSecs;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      defaultValue = "10",
      label = "Max Record Size (MB)",
      description = "",
      displayPosition = 10,
      displayMode = DisplayMode.ADVANCED,
      group = "ADVANCED",
      min = 1L,
      max = 100L
   )
   public int maxRecordSize;

   public Configs() {
      super("RPC", "configs.");
   }

   public int getPort() {
      return this.port;
   }

   public int getMaxConcurrentRequests() {
      return 100;
   }

   public List getAppIds() {
      return new ArrayList(Arrays.asList(this.appId));
   }

   public int getMaxHttpRequestSizeKB() {
      return 10000;
   }

   public boolean isTlsEnabled() {
      return this.tlsConfigBean.isEnabled();
   }

   public boolean isAppIdViaQueryParamAllowed() {
      return false;
   }

   public TlsConfigBean getTlsConfigBean() {
      return this.tlsConfigBean;
   }

   public boolean isApplicationIdEnabled() {
      return true;
   }
}
