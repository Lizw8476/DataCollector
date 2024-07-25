package com.streamsets.pipeline.lib.salesforce;

import com.google.common.collect.ImmutableMap;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import com.streamsets.pipeline.api.StageException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.apache.avro.Schema;
import org.apache.avro.SchemaBuilder;
import org.jetbrains.annotations.NotNull;

public class ChangeDataCaptureRecordCreator extends EventRecordCreator {
   private static final String HEADER_ATTRIBUTE_PREFIX = "salesforce.cdc.";
   private static final Map SFDC_TO_SDC_OPERATION = (new ImmutableMap.Builder()).put("CREATE", 1).put("UPDATE", 3).put("DELETE", 2).put("UNDELETE", 6).put("GAP_CREATE", 5).put("GAP_UPDATE", 5).put("GAP_DELETE", 5).put("GAP_UNDELETE", 5).put("GAP_OVERFLOW", 5).build();
   private static final String CHANGE_EVENT_HEADER = "ChangeEventHeader";

   public ChangeDataCaptureRecordCreator(Stage.Context context, ForceConfigBean conf) {
      super(context, conf);
   }

   Record createRecord(String sourceId, LinkedHashMap map, Map payload) {
      Record record = this.context.createRecord(sourceId);
      String objectType = null;
      Record.Header recordHeader = record.getHeader();
      Map headers = (Map)payload.get("ChangeEventHeader");
      if (headers == null) {
         throw new StageException(Errors.FORCE_40, new Object[0]);
      } else {
         Iterator var8 = headers.entrySet().iterator();

         while(var8.hasNext()) {
            Map.Entry header = (Map.Entry)var8.next();
            if ("recordIds".equals(header.getKey())) {
               recordHeader.setAttribute("salesforce.cdc." + (String)header.getKey(), String.join(",", (List)header.getValue()));
            } else {
               recordHeader.setAttribute("salesforce.cdc." + (String)header.getKey(), header.getValue().toString());
               if ("changeType".equals(header.getKey())) {
                  int operationCode = (Integer)SFDC_TO_SDC_OPERATION.get(header.getValue().toString());
                  recordHeader.setAttribute("sdc.operation.type", String.valueOf(operationCode));
               } else if ("entityName".equals(header.getKey())) {
                  objectType = header.getValue().toString();
                  recordHeader.setAttribute("salesforce.sobjectType", objectType);
               }
            }
         }

         payload.remove("ChangeEventHeader");
         this.createRecordFields(record, map, payload);
         return record;
      }
   }

   @NotNull
   protected Schema.@NotNull Parser getParser() {
      Schema.Parser parser = new Schema.Parser();
      Map types = new HashMap();
      types.put("diff", (Schema)SchemaBuilder.record("diff").fields().requiredString("diff").endRecord());
      parser.addTypes(types);
      return parser;
   }
}
