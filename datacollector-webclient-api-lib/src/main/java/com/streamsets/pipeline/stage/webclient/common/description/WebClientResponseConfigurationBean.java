package com.streamsets.pipeline.stage.webclient.common.description;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ListBeanModel;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.el.TimeEL;
import com.streamsets.pipeline.lib.el.TimeNowEL;
import com.streamsets.pipeline.stage.webclient.common.condition.error.WebClientError;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientGroup;
import com.streamsets.pipeline.stage.webclient.common.definition.WebClientSetting;
import com.streamsets.pipeline.stage.webclient.common.description.contract.WebClientResponseConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientConfiguration;
import com.streamsets.pipeline.stage.webclient.common.description.feature.WebClientInitialization;
import com.streamsets.pipeline.stage.webclient.common.domain.HttpStatusValues;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValues;
import com.streamsets.pipeline.stage.webclient.common.domain.PaginationModeValuesChooser;
import com.streamsets.pipeline.stage.webclient.common.domain.TimeoutTypeValues;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

public abstract class WebClientResponseConfigurationBean implements WebClientInitialization, WebClientResponseConfiguration {
   @ConfigDef(
      defaultValue = "None",
      description = "Way to process partial responses and how to retrieve remaining data.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1000,
      group = "Response",
      label = "Pagination Mode",
      required = true,
      type = Type.MODEL
   )
   @ValueChooserModel(PaginationModeValuesChooser.class)
   public PaginationModeValues paginationMode;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "paginationMode",
      description = "Base URL for next page relative links.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1010,
      group = "Response",
      label = "Next Page Link Base",
      required = false,
      triggeredByValue = {"LinkInHeader", "LinkInBody"},
      type = Type.STRING
   )
   public String nextPageLinkBase;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "paginationMode",
      description = "Field path in the response containing the link to the next page.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1020,
      group = "Response",
      label = "Next Page Link Field Path",
      required = true,
      triggeredByValue = {"LinkInBody"},
      type = Type.MODEL
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String nextPageLinkFieldPath;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "paginationMode",
      description = "Header name in the response containing the link to the next page.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1030,
      group = "Response",
      label = "Next Page Link Header",
      required = true,
      triggeredByValue = {"LinkInHeader"},
      type = Type.STRING
   )
   public String nextPageLinkHeader;
   @ConfigDef(
      defaultValue = "${false}",
      dependsOn = "paginationMode",
      description = "Expression that causes the stage to stop when evaluated to true.",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class, TimeEL.class, TimeNowEL.class},
      displayMode = DisplayMode.BASIC,
      displayPosition = 1040,
      group = "Response",
      label = "Stop Condition",
      required = false,
      triggeredByValue = {"LinkInHeader", "LinkInBody"},
      type = Type.STRING
   )
   public String stopCondition;
   @ConfigDef(
      defaultValue = "1",
      min = 0L,
      dependsOn = "paginationMode",
      description = "Value of ${startAt} variable the first time the pipeline is run or Reset Origin is invoked.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1050,
      group = "Response",
      label = "Initial Offset",
      required = true,
      triggeredByValue = {"Offset"},
      type = Type.NUMBER
   )
   public long startAtOffset;
   @ConfigDef(
      defaultValue = "-1",
      min = -1L,
      dependsOn = "paginationMode",
      description = "Page from which the stage will stop processing records. Use -1 to disable.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1060,
      group = "Response",
      label = "Final Offset",
      required = false,
      triggeredByValue = {"Page"},
      type = Type.NUMBER
   )
   public long stopAtOffset;
   @ConfigDef(
      defaultValue = "1",
      min = 0L,
      dependsOn = "paginationMode",
      description = "Value of ${startAt} variable the first time the pipeline is run or Reset Origin is invoked.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1070,
      group = "Response",
      label = "Initial Page",
      required = true,
      triggeredByValue = {"Page"},
      type = Type.NUMBER
   )
   public long startAtPage;
   @ConfigDef(
      defaultValue = "-1",
      min = -1L,
      dependsOn = "paginationMode",
      description = "Page from which the stage will stop processing records. Use -1 to disable.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1080,
      group = "Response",
      label = "Final Page",
      required = false,
      triggeredByValue = {"Page"},
      type = Type.NUMBER
   )
   public long stopAtPage;
   @ConfigDef(
      defaultValue = "",
      dependsOn = "paginationMode",
      description = "Field path to process as records. The field type must be a list.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1090,
      group = "Response",
      label = "Result Field Path",
      required = true,
      triggeredByValue = {"LinkInHeader", "LinkInBody", "Offset", "Page"},
      type = Type.MODEL
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String resultFieldPath;
   @ConfigDef(
      defaultValue = "false",
      required = true,
      dependsOn = "paginationMode",
      description = "Include every field from the input record in the output record.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 1100,
      group = "Response",
      label = "Keep All Fields",
      triggeredByValue = {"LinkInHeader", "LinkInBody", "Offset", "Page"},
      type = Type.BOOLEAN
   )
   public boolean keepAllFields;
   @ConfigDef(
      defaultValue = "true",
      description = "Generate output records from all informational (1xx) statuses.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2000,
      group = "Response",
      label = "Accept Informational Statuses (1xx)",
      required = true,
      type = Type.BOOLEAN
   )
   public boolean informationalHandling;
   @ConfigDef(
      defaultValue = "true",
      description = "Generate output records from all successful (2xx) statuses.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2010,
      group = "Response",
      label = "Accept Successful Statuses (2xx)",
      required = true,
      type = Type.BOOLEAN
   )
   public boolean successfulHandling;
   @ConfigDef(
      defaultValue = "true",
      description = "Generate output records from all redirection (3xx) statuses.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2020,
      group = "Response",
      label = "Accept Redirection Statuses (3xx)",
      required = true,
      type = Type.BOOLEAN
   )
   public boolean redirectionHandling;
   @ConfigDef(
      description = "Actions to apply for specific HTTP response statuses.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2030,
      group = "Response",
      label = "Per-Status Actions",
      required = true,
      type = Type.MODEL
   )
   @ListBeanModel
   public List statusActions;
   @ConfigDef(
      description = "Actions to apply for specific timeout types.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2040,
      group = "Response",
      label = "Per-Timeout Actions",
      required = true,
      type = Type.MODEL
   )
   @ListBeanModel
   public List timeoutActions;
   @ConfigDef(
      defaultValue = "outErrorBody",
      description = "Field in which to store the error response body when generating protocol error records.",
      displayMode = DisplayMode.BASIC,
      displayPosition = 2050,
      group = "Response",
      label = "Error Field",
      required = true,
      type = Type.STRING
   )
   public String errorField;

   public PaginationModeValues paginationMode() {
      return this.paginationMode;
   }

   public String nextPageLinkBase() {
      return this.nextPageLinkBase;
   }

   public String nextPageLinkFieldPath() {
      return this.nextPageLinkFieldPath;
   }

   public String nextPageLinkHeader() {
      return this.nextPageLinkHeader;
   }

   public String stopCondition() {
      return this.stopCondition;
   }

   public long startAtOffset() {
      return this.startAtOffset;
   }

   public long stopAtOffset() {
      return this.stopAtOffset;
   }

   public long startAtPage() {
      return this.startAtPage;
   }

   public long stopAtPage() {
      return this.stopAtPage;
   }

   public String resultFieldPath() {
      return this.resultFieldPath;
   }

   public boolean keepAllFields() {
      return this.keepAllFields;
   }

   public List statusActions() {
      return this.statusActions;
   }

   public List timeoutActions() {
      return this.timeoutActions;
   }

   public String errorField() {
      return this.errorField;
   }

   public List init(Stage.Context context, WebClientConfiguration configuration, List issues) {
      AtomicInteger index = new AtomicInteger();
      long statusActionsDefault = this.statusActions.stream().filter((statusAction) -> {
         return statusAction.codes.contains(HttpStatusValues.Default);
      }).count();
      if (statusActionsDefault == 0L) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.statusActions), WebClientError.WEB_CLIENT_CONFIGURATION_0006, new Object[0]));
      } else if (statusActionsDefault > 1L) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.statusActions), WebClientError.WEB_CLIENT_CONFIGURATION_0007, new Object[0]));
      }

      long timeoutActionsDefault = this.timeoutActions.stream().filter((statusAction) -> {
         return statusAction.types.contains(TimeoutTypeValues.Default);
      }).count();
      if (timeoutActionsDefault == 0L) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.timeoutActions), WebClientError.WEB_CLIENT_CONFIGURATION_0008, new Object[0]));
      } else if (timeoutActionsDefault > 1L) {
         issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.timeoutActions), WebClientError.WEB_CLIENT_CONFIGURATION_0009, new Object[0]));
      }

      Set statusActionsCodes = new HashSet();
      index.set(0);
      this.statusActions.forEach((statusAction) -> {
         statusAction.init(context, configuration, issues, index.get());
         statusAction.codes.forEach((code) -> {
            if (statusActionsCodes.contains(code)) {
               issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.statusActions), WebClientError.WEB_CLIENT_CONFIGURATION_0010, new Object[0]));
            } else {
               statusActionsCodes.add(code);
            }

         });
         index.incrementAndGet();
      });
      Set timeoutActionsTypes = new HashSet();
      index.set(0);
      this.timeoutActions.forEach((timeoutAction) -> {
         timeoutAction.init(context, configuration, issues, index.get());
         timeoutAction.types.forEach((type) -> {
            if (timeoutActionsTypes.contains(type)) {
               issues.add(context.createConfigIssue(WebClientGroup.Response.getLabel(), configuration.rootSetting(WebClientSetting.timeoutActions), WebClientError.WEB_CLIENT_CONFIGURATION_0011, new Object[0]));
            } else {
               timeoutActionsTypes.add(type);
            }

         });
         index.incrementAndGet();
      });
      return issues;
   }
}
