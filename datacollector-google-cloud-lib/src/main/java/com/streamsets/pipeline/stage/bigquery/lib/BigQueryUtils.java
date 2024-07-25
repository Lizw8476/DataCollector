package com.streamsets.pipeline.stage.bigquery.lib;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import java.util.Map;

public class BigQueryUtils {
   public static void publishLineageEvent(LineageEventType type, Stage.Context context, Map props, String entityName) {
      LineageEvent event = context.createLineageEvent(type);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.GCP.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, context.getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, entityName);
      event.setProperties(props);
      context.publishLineageEvent(event);
   }

   private BigQueryUtils() {
   }
}
