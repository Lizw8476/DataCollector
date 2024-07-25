package com.streamsets.pipeline.lib.event;

import com.streamsets.pipeline.api.EventRecord;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Processor;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.Target;
import com.streamsets.pipeline.api.ToEventContext;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class EventCreator {
   private String name;
   private int version;
   private Set requiredFields;
   private Set requiredAndOptionalFields;

   private EventCreator(String name, int version, Set requiredFields, Set requiredAndOptionalFields) {
      this.name = name;
      this.version = version;
      this.requiredFields = requiredFields;
      this.requiredAndOptionalFields = requiredAndOptionalFields;
   }

   public String getName() {
      return this.name;
   }

   public EventBuilder create(Stage.Context context, ToEventContext toEvent) {
      return new EventBuilder(context, toEvent);
   }

   public EventBuilder create(Source.Context context) {
      return new EventBuilder(context, context);
   }

   public EventBuilder create(Processor.Context context) {
      return new EventBuilder(context, context);
   }

   public EventBuilder create(Target.Context context) {
      return new EventBuilder(context, context);
   }

   // $FF: synthetic method
   EventCreator(String x0, int x1, Set x2, Set x3, Object x4) {
      this(x0, x1, x2, x3);
   }

   public class EventBuilder {
      private Stage.Context context;
      private ToEventContext toEvent;
      private Map rootMap;

      private EventBuilder(Stage.Context context, ToEventContext toEvent) {
         this.context = context;
         this.toEvent = toEvent;
         this.rootMap = new HashMap();
      }

      public EventBuilder with(String key, String value) {
         this.rootMap.put(key, Field.create(Type.STRING, value));
         return this;
      }

      public EventBuilder with(String key, long value) {
         this.rootMap.put(key, Field.create(Type.LONG, value));
         return this;
      }

      public EventBuilder with(String key, Map value) {
         Field field = value instanceof LinkedHashMap ? Field.create(Type.LIST_MAP, value) : Field.create(Type.MAP, value);
         this.rootMap.put(key, field);
         return this;
      }

      public EventBuilder withStringList(String key, List value) {
         List wrappedList = new ArrayList();
         Iterator var4 = value.iterator();

         while(var4.hasNext()) {
            Object object = var4.next();
            wrappedList.add(Field.create(Type.STRING, object.toString()));
         }

         this.rootMap.put(key, Field.create(Type.LIST, wrappedList));
         return this;
      }

      public EventBuilder withDoubleList(String key, List value) {
         List wrappedList = new ArrayList();
         Iterator var4 = value.iterator();

         while(var4.hasNext()) {
            Object object = var4.next();
            wrappedList.add(Field.create(Type.DOUBLE, object));
         }

         this.rootMap.put(key, Field.create(Type.LIST, wrappedList));
         return this;
      }

      public EventBuilder withStringMap(String key, Map value) {
         LinkedHashMap wrappedMap = new LinkedHashMap();
         Iterator var4 = value.entrySet().iterator();

         while(var4.hasNext()) {
            Map.Entry entry = (Map.Entry)var4.next();
            wrappedMap.put((String)entry.getKey(), Field.create(Type.STRING, entry.getValue().toString()));
         }

         this.rootMap.put(key, Field.create(Type.LIST_MAP, wrappedMap));
         return this;
      }

      public EventRecord create() {
         Set missingRequiredFields = new HashSet(EventCreator.this.requiredFields);
         missingRequiredFields.removeAll(this.rootMap.keySet());
         if (!missingRequiredFields.isEmpty()) {
            throw new IllegalStateException("Some of the required fields are missing: " + String.join(",", missingRequiredFields));
         } else {
            Set unknownFields = new HashSet(this.rootMap.keySet());
            unknownFields.removeAll(EventCreator.this.requiredAndOptionalFields);
            if (!unknownFields.isEmpty()) {
               throw new IllegalStateException("There are unknown fields: " + String.join(",", unknownFields));
            } else {
               String recordSourceId = Utils.format("event:{}:{}:{}", new Object[]{EventCreator.this.name, EventCreator.this.version, System.currentTimeMillis()});
               EventRecord event = this.context.createEventRecord(EventCreator.this.name, EventCreator.this.version, recordSourceId);
               event.set(Field.create(Type.MAP, this.rootMap));
               return event;
            }
         }
      }

      public void createAndSend() {
         this.toEvent.toEvent(this.create());
      }

      // $FF: synthetic method
      EventBuilder(Stage.Context x1, ToEventContext x2, Object x3) {
         this(x1, x2);
      }
   }

   public static class Builder {
      private String name;
      private int version;
      private Set requiredFields;
      private Set optionalFields;

      public Builder(String name, int version) {
         this.name = name;
         this.version = version;
         this.requiredFields = new HashSet();
         this.optionalFields = new HashSet();
      }

      public Builder withRequiredField(String field) {
         this.requiredFields.add(field);
         return this;
      }

      public Builder withOptionalField(String field) {
         this.optionalFields.add(field);
         return this;
      }

      public EventCreator build() {
         Set requiredAndOptional = new HashSet();
         requiredAndOptional.addAll(this.requiredFields);
         requiredAndOptional.addAll(this.optionalFields);
         return new EventCreator(this.name, this.version, Collections.unmodifiableSet(this.requiredFields), Collections.unmodifiableSet(requiredAndOptional));
      }
   }
}
