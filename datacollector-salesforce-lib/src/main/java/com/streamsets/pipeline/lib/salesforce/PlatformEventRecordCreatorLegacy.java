package com.streamsets.pipeline.lib.salesforce;

import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Stage;
import java.util.LinkedHashMap;
import java.util.Map;

public class PlatformEventRecordCreatorLegacy extends EventRecordCreator {
   private String platformEventName;

   public PlatformEventRecordCreatorLegacy(Stage.Context context, String platformEventName, ForceConfigBean conf) {
      super(context, conf);
      this.platformEventName = platformEventName;
   }

   Record createRecord(String sourceId, LinkedHashMap map, Map payload) {
      Record record = this.context.createRecord(sourceId);
      this.createRecordFields(record, map, payload);
      record.getHeader().setAttribute("salesforce.sobjectType", this.platformEventName);
      return record;
   }
}
