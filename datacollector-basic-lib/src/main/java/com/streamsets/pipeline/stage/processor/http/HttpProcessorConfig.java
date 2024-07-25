package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.Dependency;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.VaultEL;
import com.streamsets.pipeline.lib.http.DataFormatChooserValues;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.lib.http.JerseyClientConfigBean;
import com.streamsets.pipeline.stage.common.MissingValuesBehavior;
import com.streamsets.pipeline.stage.common.MissingValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.common.MultipleValuesBehavior;
import com.streamsets.pipeline.stage.common.MultipleValuesBehaviorChooserValues;
import com.streamsets.pipeline.stage.origin.http.ResponseAction;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class HttpProcessorConfig {
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDefBean(
      groups = {"BATCH_REQUEST_DATA_FORMAT"},
      dependencies = {@Dependency(
   configName = "singleRequestPerBatch",
   triggeredByValues = {"true"}
)}
   )
   public DataFormatRequestConfig dataFormatRequest = new DataFormatRequestConfig();
   @ConfigDefBean(
      groups = {"HTTP"}
   )
   public HTTPBasicConfig basic = new HTTPBasicConfig();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Output Field",
      description = "Field in which to place the result of the HTTP request",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String outputField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Header Output Location",
      description = "Field in which to place the result of the HTTP request",
      defaultValue = "HEADER",
      displayPosition = 20,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   @ValueChooserModel(HeaderOutputLocationChooserValues.class)
   public HeaderOutputLocation headerOutputLocation;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Header Attribute Prefix",
      description = "A prefix to add to record header attributes in the response",
      displayPosition = 30,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      dependsOn = "headerOutputLocation",
      triggeredByValue = {"HEADER"}
   )
   public String headerAttributePrefix = "";
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Header Output Field",
      description = "Field in which to place the HTTP response headers.",
      displayPosition = 40,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP",
      dependsOn = "headerOutputLocation",
      triggeredByValue = {"FIELD"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String headerOutputField;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      description = "Data Format of the response. Response will be parsed before being placed in the record.",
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
      displayPosition = 1,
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
      defaultValue = "GET",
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
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Request Data",
      description = "Data that should be included as a part of the request",
      displayPosition = 100,
      displayMode = DisplayMode.BASIC,
      lines = 2,
      dependsOn = "httpMethod",
      elDefs = {RecordEL.class, VaultEL.class},
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"POST", "PUT", "DELETE", "PATCH", "EXPRESSION"},
      group = "HTTP"
   )
   public String requestBody;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Default Request Content Type",
      defaultValue = "application/json",
      description = "Content-Type header to be sent with the request; used if that header is not already present",
      displayPosition = 110,
      displayMode = DisplayMode.BASIC,
      dependsOn = "httpMethod",
      elDefs = {RecordEL.class, VaultEL.class},
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"POST", "PUT", "DELETE", "PATCH", "EXPRESSION"},
      group = "HTTP"
   )
   public String defaultRequestContentType;
   @ConfigDefBean
   public JerseyClientConfigBean client;
   @ConfigDef(
      required = false,
      type = Type.NUMBER,
      label = "Rate Limit (ms)",
      defaultValue = "0",
      description = "Time between requests (in ms, 0 for unlimited). Useful for rate-limited APIs.",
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
      displayPosition = 999,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public long maxRequestCompletionSecs;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Missing Values Behavior",
      description = "How to handle missing values when no default value is defined.",
      defaultValue = "PASS_RECORD_ON",
      displayPosition = 11,
      group = "HTTP"
   )
   @ValueChooserModel(MissingValuesBehaviorChooserValues.class)
   public MissingValuesBehavior missingValuesBehavior;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Multiple Values Behavior",
      description = "How to handle multiple values produced by the parser",
      defaultValue = "FIRST_ONLY",
      displayPosition = 12,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ValueChooserModel(MultipleValuesBehaviorChooserValues.class)
   public MultipleValuesBehavior multipleValuesBehavior;
   @ConfigDefBean(
      groups = {"PAGINATION"}
   )
   public PaginationProcessorConfigBean pagination;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Per-Status Actions",
      description = "List of actions to take for specific response statuses.",
      displayPosition = 1200,
      group = "HTTP"
   )
   @ListBeanModel
   public List responseStatusActionConfigs;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Records for Remaining Statuses",
      description = "Produces records for all HTTP status codes not listed in Per-Status Actions.",
      defaultValue = "false",
      displayPosition = 1201,
      group = "HTTP"
   )
   public boolean propagateAllHttpResponses;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Error Response Body Field",
      description = "Field to store the error response body after performing per-status actions",
      defaultValue = "outErrorBody",
      displayPosition = 1202,
      dependsOn = "propagateAllHttpResponses",
      triggeredByValue = {"true"},
      group = "HTTP"
   )
   public String errorResponseField;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      defaultValue = "false",
      label = "One Request per Batch",
      description = "Generates a single HTTP request with all records in the batch",
      displayPosition = 141,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public boolean singleRequestPerBatch;
   @ConfigDefBean(
      groups = {"TIMEOUT"}
   )
   public HttpTimeoutProcessorResponseActionConfigBean responseTimeoutActionConfig;

   public HttpProcessorConfig() {
      this.dataFormat = DataFormat.JSON;
      this.resourceUrl = "";
      this.headers = new HashMap();
      this.secureHeaders = new ArrayList();
      this.httpMethod = HttpMethod.GET;
      this.methodExpression = "";
      this.requestBody = "";
      this.defaultRequestContentType = "application/json";
      this.client = new JerseyClientConfigBean();
      this.maxRequestCompletionSecs = 60L;
      this.missingValuesBehavior = MissingValuesBehavior.DEFAULT;
      this.multipleValuesBehavior = MultipleValuesBehavior.DEFAULT;
      this.pagination = new PaginationProcessorConfigBean();
      this.propagateAllHttpResponses = false;
      this.errorResponseField = "outErrorBody";
      this.responseTimeoutActionConfig = new HttpTimeoutProcessorResponseActionConfigBean(0L, ResponseAction.RETRY_IMMEDIATELY);
   }

   public void init(Stage.Context context, String group, String prefix, List issues) {
      this.client.init(context, group, prefix + "client", issues);
   }
}
