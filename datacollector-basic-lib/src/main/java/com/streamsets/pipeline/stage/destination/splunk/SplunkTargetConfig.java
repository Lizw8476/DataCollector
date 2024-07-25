package com.streamsets.pipeline.stage.destination.splunk;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.credential.CredentialValue;
import com.streamsets.pipeline.lib.el.RecordEL;

public class SplunkTargetConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Splunk API Endpoint",
      description = "Splunk API Endpoint, in the form https://server.example.com:8089/",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "SPLUNK"
   )
   public String splunkEndpoint = "";
   @ConfigDef(
      required = true,
      type = Type.CREDENTIAL,
      label = "Splunk Token",
      description = "Splunk HTTP Event Collector token",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "SPLUNK"
   )
   public CredentialValue splunkToken = () -> {
      return "";
   };
   @ConfigDefBean
   public SplunkJerseyClientConfigBean client = new SplunkJerseyClientConfigBean();
}
