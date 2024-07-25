package com.streamsets.pipeline.lib.salesforce;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Source;
import com.streamsets.pipeline.api.StageException;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import org.apache.commons.lang3.tuple.Pair;

public class PushTopicRecordCreator extends SobjectRecordCreator {
   private static final String HEADER_ATTRIBUTE_PREFIX = "salesforce.cdc.";
   private static final Map SFDC_TO_SDC_OPERATION = (new ImmutableMap.Builder()).put("created", 1).put("updated", 3).put("deleted", 2).put("undeleted", 6).build();

   public PushTopicRecordCreator(Source.Context context, ForceSourceConfigBean conf, String sobjectType) {
      super(context, conf, sobjectType);
   }

   public PushTopicRecordCreator(SobjectRecordCreator recordCreator) {
      super(recordCreator);
   }

   public Record createRecord(String sourceId, Object source) throws StageException {
      Pair pair = (Pair)source;
      Map data = (Map)pair.getRight();
      Map event = (Map)data.get("event");
      Map sobject = (Map)data.get("sobject");
      Record rec = this.context.createRecord(sourceId);
      LinkedHashMap map = new LinkedHashMap();

      String key;
      Field field;
      for(Iterator var9 = sobject.entrySet().iterator(); var9.hasNext(); map.put(key, field)) {
         Map.Entry entry = (Map.Entry)var9.next();
         key = (String)entry.getKey();
         Object val = entry.getValue();
         com.sforce.soap.partner.Field sfdcField = this.getFieldMetadata(this.sobjectType, key);
         field = this.createField(val, sfdcField);
         if (this.conf.createSalesforceNsHeaders) {
            this.setHeadersOnField(field, this.getFieldMetadata(this.sobjectType, key));
         }
      }

      rec.set(Field.createListMap(map));
      Record.Header recordHeader = rec.getHeader();
      Iterator var15 = event.entrySet().iterator();

      while(var15.hasNext()) {
         Map.Entry entry = (Map.Entry)var15.next();
         recordHeader.setAttribute("salesforce.cdc." + (String)entry.getKey(), entry.getValue().toString());
         if ("type".equals(entry.getKey())) {
            int operationCode = (Integer)SFDC_TO_SDC_OPERATION.get(entry.getValue().toString());
            recordHeader.setAttribute("sdc.operation.type", String.valueOf(operationCode));
         }
      }

      recordHeader.setAttribute("salesforce.sobjectType", this.sobjectType);
      return rec;
   }
}
