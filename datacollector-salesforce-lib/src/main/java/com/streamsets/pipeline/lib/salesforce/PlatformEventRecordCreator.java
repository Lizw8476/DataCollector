package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;

public class PlatformEventRecordCreator extends SobjectRecordCreator {
   public PlatformEventRecordCreator(Stage.Context context, ForceSourceConfigBean conf, String platformEventName) {
      super(context, conf, platformEventName);
   }

   public Record createRecord(String sourceId, Object source) throws StageException {
      Pair pair = (Pair)source;
      Map payload = (Map)((Map)pair.getRight()).get("payload");
      Record rec = this.context.createRecord(sourceId);
      LinkedHashMap map = new LinkedHashMap();

      String key;
      Field field;
      for(Iterator var7 = payload.entrySet().iterator(); var7.hasNext(); map.put(key, field)) {
         Map.Entry entry = (Map.Entry)var7.next();
         key = (String)entry.getKey();
         Object val = entry.getValue();
         com.sforce.soap.partner.Field sfdcField = this.getFieldMetadata(this.sobjectType, key);
         field = this.createField(val, sfdcField);
         if (this.conf.createSalesforceNsHeaders) {
            this.setHeadersOnField(field, this.getFieldMetadata(this.sobjectType, key));
         }
      }

      rec.set(Field.createListMap(map));
      rec.getHeader().setAttribute("salesforce.sobjectType", this.sobjectType);
      return rec;
   }
}
