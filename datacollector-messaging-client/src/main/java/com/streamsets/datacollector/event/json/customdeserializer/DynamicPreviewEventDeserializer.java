package com.streamsets.datacollector.event.json.customdeserializer;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.deser.std.StdDeserializer;
import com.streamsets.datacollector.event.binding.MessagingJsonToFromDto;
import com.streamsets.datacollector.event.dto.EventType;
import com.streamsets.datacollector.event.json.DynamicPreviewEventJson;
import com.streamsets.datacollector.event.json.EventJson;
import com.streamsets.datacollector.event.json.PipelinePreviewEventJson;
import java.io.IOException;

public class DynamicPreviewEventDeserializer extends StdDeserializer<DynamicPreviewEventJson> {
   public DynamicPreviewEventDeserializer() {
      super(DynamicPreviewEventJson.class);
   }

   public DynamicPreviewEventJson deserialize(JsonParser p, DeserializationContext ctxt) throws IOException, JsonProcessingException {
      DynamicPreviewEventJson.Builder builder = new DynamicPreviewEventJson.Builder();
      JsonNode node = (JsonNode)p.getCodec().readTree(p);
      MessagingJsonToFromDto instance = MessagingJsonToFromDto.INSTANCE;
      addActionHelper(builder, false, node, instance);
      addActionHelper(builder, true, node, instance);
      String previewEventJsonText = node.get("previewEvent").toString();
      int previewEventTypeId = node.get("previewEventTypeId").asInt();
      PipelinePreviewEventJson previewEventJson = (PipelinePreviewEventJson)instance.deserialize(previewEventJsonText, PipelinePreviewEventJson.class);
      builder.setPreviewEvent(previewEventJson, previewEventTypeId);
      return builder.build();
   }

   private static void addActionHelper(DynamicPreviewEventJson.Builder builder, boolean after, JsonNode rootNode, MessagingJsonToFromDto instance) throws IOException {
      String prefix = after ? "after" : "before";
      JsonNode actionTypeIds = rootNode.get(prefix + "ActionsEventTypeIds");
      JsonNode actions = rootNode.get(prefix + "Actions");

      for(int i = 0; i < actionTypeIds.size(); ++i) {
         int typeId = actionTypeIds.get(i).asInt();
         String eventJsonText = actions.get(i).toString();
         EventJson eventJson = (EventJson)instance.getEventJsonAndDto(EventType.fromValue(typeId), (cls) -> {
            return (EventJson)instance.deserialize(eventJsonText, cls);
         }).getValue();
         if (after) {
            builder.addAfterAction(eventJson, typeId);
         } else {
            builder.addBeforeAction(eventJson, typeId);
         }
      }

   }
}
