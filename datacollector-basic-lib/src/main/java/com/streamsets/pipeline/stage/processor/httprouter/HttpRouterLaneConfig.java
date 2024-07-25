package com.streamsets.pipeline.stage.processor.httprouter;

import com.streamsets.pipeline.api.ConfigDef;
import com.streamsets.pipeline.api.ValueChooserModel;
import com.streamsets.pipeline.api.ConfigDef.DisplayMode;
import com.streamsets.pipeline.api.ConfigDef.Evaluation;
import com.streamsets.pipeline.api.ConfigDef.Type;
import com.streamsets.pipeline.lib.el.RecordEL;
import com.streamsets.pipeline.lib.http.HttpMethod;

public class HttpRouterLaneConfig {
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "",
      label = "Stream",
      description = "Records that match the specified method and path pass to the stream",
      displayPosition = 10,
      displayMode = DisplayMode.BASIC,
      group = "ROUTER"
   )
   public String outputLane;
   @ConfigDef(
      required = true,
      type = Type.MODEL,
      label = "HTTP Method",
      defaultValue = "GET",
      description = "HTTP method in record header attribute",
      elDefs = {RecordEL.class},
      evaluation = Evaluation.EXPLICIT,
      displayPosition = 20,
      displayMode = DisplayMode.BASIC,
      group = "ROUTER"
   )
   @ValueChooserModel(HttpMethodChooserValues.class)
   public HttpMethod httpMethod;
   @ConfigDef(
      required = true,
      type = Type.STRING,
      defaultValue = "/",
      label = "Path Parameter",
      description = "URL path in record header attribute",
      displayPosition = 30,
      displayMode = DisplayMode.BASIC,
      group = "ROUTER"
   )
   public String pathParam;

   public HttpRouterLaneConfig() {
      this.httpMethod = HttpMethod.GET;
      this.pathParam = "/";
   }
}
