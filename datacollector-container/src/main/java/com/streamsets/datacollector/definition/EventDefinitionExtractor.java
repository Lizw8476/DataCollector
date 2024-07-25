package com.streamsets.datacollector.definition;

import com.streamsets.datacollector.restapi.bean.EventDefinitionJson;
import com.streamsets.datacollector.restapi.bean.EventFieldDefinitionJson;
import com.streamsets.pipeline.api.EventDef;
import com.streamsets.pipeline.api.EventFieldDef;
import java.lang.reflect.Field;
import java.util.LinkedList;
import java.util.List;

public abstract class EventDefinitionExtractor {
   private static final EventDefinitionExtractor EXTRACTOR = new EventDefinitionExtractor() {
   };

   public static EventDefinitionExtractor get() {
      return EXTRACTOR;
   }

   public EventDefinitionJson extractEventDefinition(Class klass) {
      EventDef eventDef = (EventDef)klass.getAnnotation(EventDef.class);
      if (eventDef != null) {
         List fieldDefinitions = new LinkedList();
         Field[] var4 = klass.getFields();
         int var5 = var4.length;

         for(int var6 = 0; var6 < var5; ++var6) {
            Field field = var4[var6];
            EventFieldDef eventFieldDef = (EventFieldDef)field.getAnnotation(EventFieldDef.class);
            if (eventFieldDef != null) {
               fieldDefinitions.add(new EventFieldDefinitionJson(eventFieldDef.name(), eventFieldDef.description(), eventFieldDef.optional()));
            }
         }

         return new EventDefinitionJson(eventDef.type(), eventDef.description(), eventDef.version(), fieldDefinitions);
      } else {
         return null;
      }
   }
}
