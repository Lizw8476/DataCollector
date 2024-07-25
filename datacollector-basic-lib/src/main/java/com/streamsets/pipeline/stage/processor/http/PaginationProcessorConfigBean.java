package com.streamsets.pipeline.stage.processor.http;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.FieldSelectorModel;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.stage.origin.http.PaginationMode;
import com.streamsets.pipeline.stage.origin.http.PaginationModeChooserValues;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class PaginationProcessorConfigBean {
   private static final Logger LOG = LoggerFactory.getLogger(PaginationProcessorConfigBean.class);
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Pagination Mode",
      defaultValue = "NONE",
      group = "#0",
      displayPosition = 20,
      displayMode = DisplayMode.BASIC
   )
   @ValueChooserModel(PaginationModeChooserValues.class)
   public PaginationMode mode;
   @ConfigDef(
      required = false,
      type = Type.STRING,
      label = "Next Page Link Prefix",
      description = "Prefix to concatenate with the value resolved from the Next Page Link Field. To be used in case the  Next Page Link is relative.",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      group = "#0",
      dependsOn = "mode",
      triggeredByValue = {"LINK_FIELD"},
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   public String nextPageURLPrefix;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Next Page Link Field",
      description = "Field path in the response containing a URL to the next page.",
      group = "#0",
      dependsOn = "mode",
      triggeredByValue = {"LINK_FIELD"},
      displayPosition = 30,
      displayMode = DisplayMode.BASIC
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String nextPageFieldPath;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      label = "Stop Condition",
      description = "Expression that evaluates to true when there are no more pages to process.",
      evaluation = Evaluation.EXPLICIT,
      elDefs = {RecordEL.class},
      group = "#0",
      dependsOn = "mode",
      triggeredByValue = {"LINK_FIELD"},
      displayPosition = 35,
      displayMode = DisplayMode.BASIC
   )
   public String stopCondition;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Initial Page/Offset",
      description = "Value of ${startAt} variable the first time the pipeline is run or Reset Origin is invoked",
      group = "#0",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependsOn = "mode",
      triggeredByValue = {"BY_PAGE", "BY_OFFSET"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public int startAt;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "Result Field Path",
      description = "Field path to parse as Records. The field type must be a list.",
      group = "#0",
      displayPosition = 40,
      displayMode = DisplayMode.BASIC,
      dependsOn = "mode",
      triggeredByValue = {"LINK_HEADER", "LINK_FIELD", "BY_PAGE", "BY_OFFSET"}
   )
   @FieldSelectorModel(
      singleValued = true
   )
   public String resultFieldPath;
   @ConfigDef(
      required = true,
      type = Type.BOOLEAN,
      label = "Keep All Fields",
      description = "Includes all fields in the output record, rather than only fields from Result Field Path",
      defaultValue = "false",
      group = "#0",
      displayPosition = 50,
      displayMode = DisplayMode.BASIC,
      dependsOn = "mode",
      triggeredByValue = {"LINK_HEADER", "LINK_FIELD", "BY_PAGE", "BY_OFFSET"}
   )
   public boolean keepAllFields;
   @ConfigDef(
      required = true,
      type = Type.NUMBER,
      label = "Wait Time Between Pages (ms)",
      defaultValue = "2000",
      description = "Time to wait between requests when paging (rate limit). E.g. 2000 would be 30 requests per minute",
      min = 0L,
      group = "#0",
      displayPosition = 50,
      displayMode = DisplayMode.ADVANCED,
      dependsOn = "mode",
      triggeredByValue = {"LINK_HEADER", "LINK_FIELD", "BY_PAGE", "BY_OFFSET"}
   )
   public long rateLimit;

   public PaginationProcessorConfigBean() {
      this.mode = PaginationMode.NONE;
      this.startAt = 0;
      this.rateLimit = 2000L;
   }
}
