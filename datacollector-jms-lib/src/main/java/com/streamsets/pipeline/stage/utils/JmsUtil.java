package com.streamsets.pipeline.stage.utils;

import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.lineage.EndPointType;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import com.streamsets.pipeline.lib.lineage.LineageEventKeyType;
import java.util.HashMap;
import java.util.Map;

public class JmsUtil {
   public static void publishLineageEvent(Stage.Context context, String providerURL, String name, LineageEventType type, String assetType) {
      LineageEvent event = context.createLineageEvent(type);
      event.setSpecificAttribute(LineageSpecificAttribute.ENDPOINT_TYPE, EndPointType.JMS.name());
      event.setSpecificAttribute(LineageSpecificAttribute.DESCRIPTION, context.getStageInfo().getName());
      event.setSpecificAttribute(LineageSpecificAttribute.ENTITY_NAME, providerURL);
      Map props = new HashMap();
      props.put(LineageEventKeyType.ASSET.getLabel(), assetType);
      props.put(LineageEventKeyType.LEVEL_1.getLabel(), "jms");
      props.put(LineageEventKeyType.LEVEL_2.getLabel(), "jms");
      props.put(LineageEventKeyType.LEVEL_3.getLabel(), name);
      event.setProperties(props);
      context.publishLineageEvent(event);
   }
}
