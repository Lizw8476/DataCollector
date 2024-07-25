package com.streamsets.pipeline.stage.origin.http;

import com.google.common.collect.ImmutableList;
import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ConfigDefBean;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.api.el.ELEval;
import com.streamsets.pipeline.api.el.ELEvalException;
import com.streamsets.pipeline.api.el.ELVars;
import com.streamsets.pipeline.config.DataFormat;
import com.streamsets.pipeline.config.TimeZoneChooserValues;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.lib.el.TimeUnitEL;
import com.streamsets.pipeline.lib.el.VaultEL;
import com.streamsets.pipeline.lib.http.DataFormatChooserValues;
import com.streamsets.pipeline.lib.http.Errors;
import com.streamsets.pipeline.lib.http.HttpMethod;
import com.streamsets.pipeline.lib.http.JerseyClientConfigBean;
import com.streamsets.pipeline.stage.origin.lib.BasicConfig;
import com.streamsets.pipeline.stage.origin.lib.DataParserFormatConfig;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class HttpClientConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(HttpClientConfigBean.class);
   @ConfigDefBean(
      groups = {"HTTP"}
   )
   public BasicConfig basic = new BasicConfig();
   @ConfigDefBean(
      groups = {"DATA_FORMAT"}
   )
   public DataParserFormatConfig dataFormatConfig = new DataParserFormatConfig();
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Resource URL",
      defaultValue = "https://random-data-api.com/api/v2/users",
      description = "Specify the HTTP resource URL",
      elDefs = {TimeEL.class, TimeNowEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   public String resourceUrl = "";
   @ConfigDef(
      required = false,
      type = Type.MAP,
      label = "Headers",
      description = "Headers to include in the request",
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 156,
      displayMode = DisplayMode.BASIC,
      elDefs = {VaultEL.class},
      group = "HTTP"
   )
   public Map headers = new HashMap();
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Additional Security Headers",
      description = "Headers to include in the request. These properties take precedence over common headers",
      defaultValue = "[]",
      displayPosition = 157,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ListBeanModel
   public List secureHeaders = new ArrayList();
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "HTTP Method",
      defaultValue = "GET",
      description = "HTTP method to send",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ValueChooserModel(HttpMethodChooserValues.class)
   public HttpMethod httpMethod;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "UTC",
      label = "Body Time Zone",
      description = "Time zone to use for request body evaluation (if time or time now ELs are used)",
      displayPosition = 35,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   @ValueChooserModel(TimeZoneChooserValues.class)
   public String timeZoneID;
   @ConfigDef(
      required = false,
      type = Type.TEXT,
      label = "Request Body",
      description = "Data that should be included as the body of the request",
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      elDefs = {VaultEL.class, TimeEL.class, TimeNowEL.class},
      lines = 2,
      dependsOn = "httpMethod",
      triggeredByValue = {"POST", "PUT", "DELETE"},
      group = "HTTP"
   )
   public String requestBody;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Default Request Content Type",
      defaultValue = "application/json",
      description = "Content-Type header to be sent with the request; used if that header is not already present",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependsOn = "httpMethod",
      elDefs = {VaultEL.class},
      evaluation = Evaluation.EXPLICIT,
      triggeredByValue = {"POST", "PUT", "DELETE"},
      group = "HTTP"
   )
   public String defaultRequestContentType;
   @ConfigDefBean
   public JerseyClientConfigBean client;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Mode",
      defaultValue = "STREAMING",
      displayPosition = 25,
      displayMode = DisplayMode.BASIC,
      group = "HTTP"
   )
   @ValueChooserModel(HttpClientModeChooserValues.class)
   public HttpClientMode httpMode;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Polling Interval (ms)",
      defaultValue = "5000",
      displayPosition = 26,
      displayMode = DisplayMode.BASIC,
      group = "HTTP",
      dependsOn = "httpMode",
      elDefs = {TimeUnitEL.class},
      triggeredByValue = {"POLLING"}
   )
   public long pollingInterval;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      defaultValue = "JSON",
      label = "Data Format",
      displayPosition = 1,
      displayMode = DisplayMode.BASIC,
      group = "DATA_FORMAT"
   )
   @ValueChooserModel(DataFormatChooserValues.class)
   public DataFormat dataFormat;
   @ConfigDef(
      required = false,
      type = Type.MODEL,
      label = "Per-Status Actions",
      description = "List of actions to take for specific response statuses.",
      displayPosition = 27,
      displayMode = DisplayMode.ADVANCED,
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
      displayPosition = 28,
      displayMode = DisplayMode.ADVANCED,
      group = "HTTP"
   )
   public boolean propagateAllHttpResponses;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Error Response Body Field",
      description = "Field to store the error response body after performing per-status actions",
      defaultValue = "outErrorBody",
      displayPosition = 29,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "propagateAllHttpResponses",
      triggeredByValue = {"true"},
      group = "HTTP"
   )
   public String errorResponseField;
   @ConfigDefBean(
      groups = {"TIMEOUT"}
   )
   public HttpTimeoutOriginResponseActionConfigBean responseTimeoutActionConfig;
   @ConfigDefBean(
      groups = {"PAGINATION"}
   )
   public PaginationConfigBean pagination;

   public HttpClientConfigBean() {
      this.httpMethod = HttpMethod.GET;
      this.timeZoneID = "UTC";
      this.requestBody = "";
      this.defaultRequestContentType = "application/json";
      this.client = new JerseyClientConfigBean();
      this.httpMode = HttpClientMode.STREAMING;
      this.pollingInterval = 5000L;
      this.dataFormat = DataFormat.JSON;
      this.propagateAllHttpResponses = false;
      this.errorResponseField = "outErrorBody";
      this.responseTimeoutActionConfig = new HttpTimeoutOriginResponseActionConfigBean(0L, ResponseAction.RETRY_IMMEDIATELY);
      this.pagination = new PaginationConfigBean();
   }

   public void init(Source.Context context, String groupName, String prefix, List issues) {
      List elConfigs = ImmutableList.of("resourceUrl", "requestBody");
      Iterator var6 = elConfigs.iterator();

      while(var6.hasNext()) {
         String configName = (String)var6.next();
         ELVars vars = context.createELVars();
         vars.addVariable("startAt", 0);
         ELEval eval = context.createELEval(configName);

         try {
            eval.eval(vars, (String)this.getClass().getField(configName).get(this), String.class);
         } catch (NoSuchFieldException | IllegalAccessException | ELEvalException var12) {
            LOG.error(Errors.HTTP_06.getMessage(), var12.toString(), var12);
            issues.add(context.createConfigIssue(groupName, prefix + configName, Errors.HTTP_06, new Object[]{var12.toString()}));
         }
      }

      this.client.init(context, Groups.PROXY.name(), prefix + "client.", issues);
      ELVars headerVars = context.createELVars();
      ELEval headerEval = context.createELEval("headers");
      Iterator var15 = this.headers.values().iterator();

      while(var15.hasNext()) {
         String headerValue = (String)var15.next();

         try {
            headerEval.eval(headerVars, headerValue, String.class);
         } catch (ELEvalException var11) {
            LOG.error(Errors.HTTP_06.getMessage(), var11.toString(), var11);
            issues.add(context.createConfigIssue(groupName, prefix + "headers", Errors.HTTP_06, new Object[]{var11.toString()}));
         }
      }

   }
}
