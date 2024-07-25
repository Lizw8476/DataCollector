package com.streamsets.datacollector.record;

import com.fasterxml.jackson.core.JsonParser;
import com.fasterxml.jackson.databind.DeserializationContext;
import com.fasterxml.jackson.databind.JsonDeserializer;
import com.streamsets.datacollector.restapi.bean.FieldJson;
import com.streamsets.datacollector.util.EscapeUtil;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.commons.codec.binary.Base64;

public class FieldDeserializer extends JsonDeserializer<FieldJson>  {
   public FieldJson deserialize(JsonParser jp, DeserializationContext ctxt) throws IOException {
      Field field = this.parse((Map)jp.readValueAs(Map.class));
      return new FieldJson(field);
   }

   private Field parse(Map map) {
      Field field = null;
      if (map != null) {
         Field.Type type = Type.valueOf((String)map.get("type"));
         Object value = map.get("value");
         Map attributes = (Map)map.get("attributes");
         if (value != null) {
            switch (type) {
               case MAP:
                  Map fMap = new HashMap();
                  Iterator var12 = ((Map)value).entrySet().iterator();

                  while(var12.hasNext()) {
                     Map.Entry entry = (Map.Entry)var12.next();
                     fMap.put((String)entry.getKey(), this.parse((Map)entry.getValue()));
                  }

                  value = fMap;
                  break;
               case LIST:
                  List fList = new ArrayList();
                  Iterator var13 = ((List)value).iterator();

                  while(var13.hasNext()) {
                     Map element = (Map)var13.next();
                     fList.add(this.parse(element));
                  }

                  value = fList;
                  break;
               case LIST_MAP:
                  Map listMap = new LinkedHashMap();
                  Iterator var9 = ((List)value).iterator();

                  while(var9.hasNext()) {
                     Map element = (Map)var9.next();
                     String path = (String)element.get("sqpath");
                     listMap.put(EscapeUtil.getLastFieldNameFromPath(path), this.parse(element));
                  }

                  value = listMap;
                  break;
               case BYTE_ARRAY:
                  value = Base64.decodeBase64((String)value);
                  break;
               case INTEGER:
                  value = Integer.parseInt((String)value);
                  break;
               case LONG:
                  value = Long.parseLong((String)value);
                  break;
               case FLOAT:
                  value = Float.parseFloat((String)value);
                  break;
               case DOUBLE:
                  value = Double.parseDouble((String)value);
            }
         }

         field = Field.create(type, value, attributes);
      }

      return field;
   }
}
