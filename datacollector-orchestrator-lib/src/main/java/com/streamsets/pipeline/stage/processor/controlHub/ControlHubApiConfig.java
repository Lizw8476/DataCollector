package com.streamsets.pipeline.stage.processor.controlHub;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.config.ControlHubConfig;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.VaultEL;
import java.util.HashMap;
import java.util.Map;

public class ControlHubApiConfig {
   @ConfigDefBean(
      groups = {"HTTP", "CREDENTIALS", "HTTP", "PROXY", "TLS", "LOGGING"}
   )
   public ControlHubConfig controlHubConfig = new ControlHubConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Output Field",
      description = "Field to store the response",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputField;
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Headers",
      description = "Headers to include in the request",
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 70,
      displayMode = DisplayMode.BASIC,
      elDefs = {RecordEL.class, VaultEL.class},
      group = "HTTP"
   )
   public Map headers = new HashMap();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "HTTP Method",
      defaultValue = "GET",
      description = "HTTP method for the request",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 80,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ValueChooserModel(HttpMethodChooserValues.class)
   public HttpMethod httpMethod;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "HTTP Method Expression",
      description = "Expression that evaluates to a valid HTTP method",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      dependsOn = "httpMethod",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"EXPRESSION"},
      group = "HTTP"
   )
   public String methodExpression;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Request Data",
      description = "Data to include with the request",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      lines = 2,
      dependsOn = "httpMethod",
      elDefs = {RecordEL.class, VaultEL.class},
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"POST", "PUT", "DELETE", "EXPRESSION"},
      group = "HTTP"
   )
   public String requestBody;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Request Time (sec)",
      defaultValue = "60",
      description = "Maximum number of seconds to wait for a request to complete",
      displayPosition = 999,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public long maxRequestCompletionSecs;

   public ControlHubApiConfig() {
      this.httpMethod = HttpMethod.GET;
      this.methodExpression = "";
      this.requestBody = "";
      this.maxRequestCompletionSecs = 60L;
   }
}
