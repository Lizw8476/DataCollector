package com.streamsets.pipeline.lib.couchbase;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import com.streamsets.pipeline.stage.origin.couchbase.CouchbaseLocationSelect;
import java.util.HashMap;
import java.util.Map;

public class CouchbaseLineagePublisher {
   private CouchbaseLineagePublisher() {
   }

   public static void publishEntityRead(Stage.Context context, String query, CouchbaseLocationSelect location) {
      LineageEvent event = context.createLineageEvent(LineageEventType.ENTITY_READ);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.COUCHBASE.name());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, location.getBucket());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, context.getStageInfo().getName());
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), query);
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), location.getBucket());
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), location.getScope());
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), location.getCollection());
      event.setProperties(props);
      context.publishLineageEvent(event);
   }
}
