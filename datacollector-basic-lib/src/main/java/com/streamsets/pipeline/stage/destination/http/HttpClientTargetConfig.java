package com.streamsets.pipeline.stage.destination.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.VaultEL;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.lib.http.JerseyClientConfigBean;
import com.streamsets.pipeline.stage.destination.lib.DataGeneratorFormatConfig;
import com.streamsets.pipeline.stage.destination.lib.ToOriginResponseConfig;
import com.streamsets.pipeline.stage.processor.http.HttpMethodChooserValues;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HttpClientTargetConfig {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataGeneratorFormatConfig dataGeneratorFormatConfig;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "HTTP Client writes data to HTTP endpoints based on the data format that you select.",
      displayPosition = 1,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Resource URL",
      description = "The HTTP resource URL",
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 60,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   public String resourceUrl;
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
   public Map<String, String> headers;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      defaultValue = "[]",
      label = "Additional Security Headers",
      description = "Headers to include in the request. These properties take precedence over common headers",
      displayPosition = 75,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ListBeanModel
   public List secureHeaders;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "HTTP Method",
      defaultValue = "POST",
      description = "HTTP method to send",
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
      description = "Expression used to determine the HTTP method to use",
      displayPosition = 90,
      displayMode = DisplayMode.BASIC,
      dependsOn = "httpMethod",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"EXPRESSION"},
      group = "HTTP"
   )
   public String methodExpression;
   @ConfigDefBean
   public JerseyClientConfigBean client;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "true",
      label = "One Request per Batch",
      description = "Generates a single HTTP request with all records in the batch",
      displayPosition = 141,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public boolean singleRequestPerBatch;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Rate Limit (Requests/sec)",
      defaultValue = "0",
      description = "Maximum requests per second (0 for unlimited). Useful for rate-limited APIs.",
      displayPosition = 160,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public int rateLimit;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Maximum Request Time (sec)",
      defaultValue = "60",
      description = "Maximum time to wait for each request completion.",
      displayPosition = 250,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public long maxRequestCompletionSecs;
   @ConfigDefBean(
      groups = {"RESPONSE"}
   )
   public ToOriginResponseConfig responseConf;

   public HttpClientTargetConfig() {
      this.dataFormat = DataFormat.JSON;
      this.resourceUrl = "";
      this.headers = new HashMap();
      this.secureHeaders = new ArrayList();
      this.httpMethod = HttpMethod.POST;
      this.methodExpression = "";
      this.client = new JerseyClientConfigBean();
      this.maxRequestCompletionSecs = 60L;
      this.responseConf = new ToOriginResponseConfig();
   }
}
