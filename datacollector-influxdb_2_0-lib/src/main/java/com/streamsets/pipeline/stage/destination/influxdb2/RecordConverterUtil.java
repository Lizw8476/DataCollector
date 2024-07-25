package com.streamsets.pipeline.stage.destination.influxdb2;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;

public class RecordConverterUtil {
   private static final String FIELD_PATH_PREFIX = "/";

   private RecordConverterUtil() {
   }

   static String stripPathPrefix(String fieldPath) {
      return fieldPath.substring(fieldPath.lastIndexOf("/") + 1);
   }

   static Map getTags(List tagFields, Record record) throws OnRecordErrorException {
      Map tags = new HashMap();
      Iterator var3 = tagFields.iterator();

      label31:
      while(true) {
         String fieldPath;
         do {
            if (!var3.hasNext()) {
               return tags;
            }

            fieldPath = (String)var3.next();
         } while(!record.has(fieldPath));

         Field tagField = record.get(fieldPath);
         switch (tagField.getType()) {
            case MAP:
            case LIST_MAP:
               Iterator var6 = tagField.getValueAsMap().entrySet().iterator();

               while(true) {
                  if (!var6.hasNext()) {
                     continue label31;
                  }

                  Map.Entry entry = (Map.Entry)var6.next();
                  tags.put((String)entry.getKey(), ((Field)entry.getValue()).getValueAsString());
               }
            case LIST:
               throw new OnRecordErrorException(Errors.INFLUX_05, new Object[]{fieldPath});
            default:
               tags.put(stripPathPrefix(fieldPath), tagField.getValueAsString());
         }
      }
   }
}
