package com.streamsets.pipeline.lib.util;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.StageException;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.ext.ContextExtensions;
import com.streamsets.pipeline.api.ext.DataCollectorServices;
import com.streamsets.pipeline.api.ext.json.JsonMapper;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class JsonUtil {
   private JsonUtil() {
   }

   public static Field jsonToField(Object json) throws IOException {
      Field field;
      if (json == null) {
         field = Field.create(Type.STRING, null);
      } else {
         Iterator var4;
         if (json instanceof List) {
            List jsonList = (List)json;
            List list = new ArrayList(jsonList.size());
            var4 = jsonList.iterator();

            while(var4.hasNext()) {
               Object element = var4.next();
               list.add(jsonToField(element));
            }

            field = Field.create(list);
         } else if (json instanceof Map) {
            Map jsonMap = (Map)json;
            Map map = new LinkedHashMap();
            var4 = jsonMap.entrySet().iterator();

            while(var4.hasNext()) {
               Map.Entry entry = (Map.Entry)var4.next();
               map.put((String)entry.getKey(), jsonToField(entry.getValue()));
            }

            field = Field.create(map);
         } else if (json instanceof String) {
            field = Field.create((String)json);
         } else if (json instanceof Boolean) {
            field = Field.create((Boolean)json);
         } else if (json instanceof Character) {
            field = Field.create((Character)json);
         } else if (json instanceof Byte) {
            field = Field.create((Byte)json);
         } else if (json instanceof Short) {
            field = Field.create((Short)json);
         } else if (json instanceof Integer) {
            field = Field.create((Integer)json);
         } else if (json instanceof Long) {
            field = Field.create((Long)json);
         } else if (json instanceof Float) {
            field = Field.create((Float)json);
         } else if (json instanceof Double) {
            field = Field.create((Double)json);
         } else if (json instanceof byte[]) {
            field = Field.create((byte[])json);
         } else if (json instanceof Date) {
            field = Field.createDatetime((Date)json);
         } else if (json instanceof BigDecimal) {
            field = Field.create((BigDecimal)json);
         } else {
            if (!(json instanceof UUID)) {
               throw new IOException(Utils.format("Not recognized type '{}', value '{}'", new Object[]{json.getClass(), json}));
            }

            field = Field.create(json.toString());
         }
      }

      return field;
   }

   public static Object fieldToJsonObject(Record record, Field field) throws StageException {
      Object obj;
      if (field.getValue() == null) {
         obj = null;
      } else if (field.getType() == Type.BOOLEAN) {
         obj = field.getValueAsBoolean();
      } else if (field.getType() == Type.BYTE) {
         obj = field.getValueAsByte();
      } else if (field.getType() == Type.BYTE_ARRAY) {
         obj = field.getValueAsByteArray();
      } else if (field.getType() == Type.CHAR) {
         obj = field.getValueAsChar();
      } else if (field.getType() == Type.DATE) {
         obj = field.getValueAsDate();
      } else if (field.getType() == Type.TIME) {
         obj = field.getValueAsTime();
      } else if (field.getType() == Type.DATETIME) {
         obj = field.getValueAsDatetime();
      } else if (field.getType() == Type.DECIMAL) {
         obj = field.getValueAsDecimal();
      } else if (field.getType() == Type.DOUBLE) {
         obj = field.getValueAsDouble();
      } else if (field.getType() == Type.FLOAT) {
         obj = field.getValueAsFloat();
      } else if (field.getType() == Type.INTEGER) {
         obj = field.getValueAsInteger();
      } else if (field.getType() == Type.LONG) {
         obj = field.getValueAsLong();
      } else if (field.getType() == Type.SHORT) {
         obj = field.getValueAsShort();
      } else if (field.getType() == Type.STRING) {
         obj = field.getValueAsString();
      } else {
         Iterator var5;
         if (field.getType() == Type.LIST) {
            List list = field.getValueAsList();
            List toReturn = new ArrayList(list.size());
            var5 = list.iterator();

            while(var5.hasNext()) {
               Field f = (Field)var5.next();
               toReturn.add(fieldToJsonObject(record, f));
            }

            obj = toReturn;
         } else {
            if (field.getType() != Type.MAP && field.getType() != Type.LIST_MAP) {
               throw new StageException(CommonError.CMN_0100, new Object[]{field.getType(), field.getValue(), record.getHeader().getSourceId()});
            }

            Map map = field.getValueAsMap();
            Map toReturn = new LinkedHashMap();
            var5 = map.entrySet().iterator();

            while(var5.hasNext()) {
               Map.Entry entry = (Map.Entry)var5.next();
               toReturn.put((String)entry.getKey(), fieldToJsonObject(record, (Field)entry.getValue()));
            }

            obj = toReturn;
         }
      }

      return obj;
   }

   public static String jsonRecordToString(ContextExtensions ext, Record r) throws StageException {
      try {
         JsonMapper jsonMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
         return jsonMapper.writeValueAsString(fieldToJsonObject(r, r.get()));
      } catch (IOException var3) {
         throw new StageException(CommonError.CMN_0101, new Object[]{r.getHeader().getSourceId(), var3.toString(), var3});
      }
   }

   public static byte[] jsonRecordToBytes(ContextExtensions ext, Record r, Field f) throws StageException {
      try {
         JsonMapper jsonMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
         return jsonMapper.writeValueAsBytes(fieldToJsonObject(r, f));
      } catch (IOException var4) {
         throw new StageException(CommonError.CMN_0101, new Object[]{r.getHeader().getSourceId(), var4.toString(), var4});
      }
   }

   public static Field bytesToField(ContextExtensions ext, byte[] bytes) throws StageException {
      try {
         JsonMapper jsonMapper = (JsonMapper)DataCollectorServices.instance().get("com.streamsets.pipeline.api.ext.json.JsonMapper");
         return jsonToField(jsonMapper.readValue(bytes, Object.class));
      } catch (Exception var3) {
         throw new StageException(CommonError.CMN_0101, new Object[]{new String(bytes, StandardCharsets.UTF_8), var3.toString(), var3});
      }
   }
}
