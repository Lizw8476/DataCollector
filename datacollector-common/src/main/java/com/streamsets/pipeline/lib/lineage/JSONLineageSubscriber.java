package com.streamsets.pipeline.lib.lineage;

import com.streamsets.pipeline.api.lineage.ExtendedPropertyValue;
import com.streamsets.pipeline.api.lineage.LineageEvent;
import com.streamsets.pipeline.api.lineage.LineageEventType;
import com.streamsets.pipeline.api.lineage.LineageSpecificAttribute;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;

import org.json.JSONArray;
import org.json.JSONObject;

public class JSONLineageSubscriber {
   private static final Map<String, Function<LineageEvent, Object>> ROOT_FUNCTIONS = new HashMap();
   private static final Map<String, Function<LineageEvent, Object>> ASSET_FUNCTIONS = new HashMap();

   //public static Object update(LineageEvent event, JSONObject rootObj, JSONObject assetObj) {
   public static Object update(Object e, Object rootObj, Object assetObj) {
      LineageEvent event = (LineageEvent)e;
      JSONObject root = (JSONObject)rootObj;
      JSONObject asset = (JSONObject)rootObj;

      ROOT_FUNCTIONS.forEach((key, func) -> {
         root.put(key, func.apply(event));
      });
      ASSET_FUNCTIONS.forEach((key, func) -> {
         asset.put(key, func.apply(event));
      });
      flattenAttributes(asset, event);
      if (event.getEventType() != LineageEventType.ENTITY_READ && event.getEventType() != LineageEventType.ENTITY_WRITTEN) {
         root.put("properties", getProperties(event));
      } else {
         flattenProperties(asset, event);
         putLineageEventProperties(asset, event.getExtendedProperties());
      }

      return null;
   }

   private static JSONObject getProperties(LineageEvent e) {
      JSONObject properties = new JSONObject();
      Map<String, String> var10000 = e.getProperties();
      Objects.requireNonNull(properties);
      var10000.forEach(properties::put);
      return properties;
   }

   private static JSONArray getTags(LineageEvent e) {
      JSONArray tags = new JSONArray();
      List var10000 = e.getTags();
      Objects.requireNonNull(tags);
      var10000.forEach(tags::put);
      return tags;
   }

   private static void flattenAttributes(JSONObject obj, LineageEvent e) {
      LineageSpecificAttribute[] var2 = LineageSpecificAttribute.values();
      int var3 = var2.length;

      for(int var4 = 0; var4 < var3; ++var4) {
         LineageSpecificAttribute attr = var2[var4];
         obj.put(attr.getLabel(), e.getSpecificAttribute(attr));
      }

   }

   private static void flattenProperties(JSONObject obj, LineageEvent e) {
      Map<String, String> var10000 = e.getProperties();
      Objects.requireNonNull(obj);
      var10000.forEach(obj::put);
   }

   private static void putLineageEventProperties(JSONObject obj, Map<String, ExtendedPropertyValue> property) {
      property.forEach((key, value) -> {
         if (value.isLeaf()) {
            obj.put(key, value.getValue());
         } else {
            JSONArray list = new JSONArray();
            value.getChildren().forEach((childProperty) -> {
               JSONObject childObject = new JSONObject();
               putLineageEventProperties(childObject, childProperty);
               list.put(childObject);
            });
            obj.put(key, list);
         }

      });
   }

   private JSONLineageSubscriber() {
   }

   static {
      ROOT_FUNCTIONS.put("pipelineId", LineageEvent::getPipelineId);
      ROOT_FUNCTIONS.put("permalink", LineageEvent::getPermalink);
      ROOT_FUNCTIONS.put("pipelineStartTime", (e) -> {
         return Long.toString(e.getPipelineStartTime());
      });
      ROOT_FUNCTIONS.put("pipelineTitle", LineageEvent::getPipelineTitle);
      ROOT_FUNCTIONS.put("pipelineUser", LineageEvent::getPipelineUser);
      ROOT_FUNCTIONS.put("tags", JSONLineageSubscriber::getTags);
      ASSET_FUNCTIONS.put("eventType", (e) -> {
         return e.getEventType().getLabel();
      });
      ASSET_FUNCTIONS.put("stageName", LineageEvent::getStageName);
   }

}
