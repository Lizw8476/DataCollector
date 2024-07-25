package com.streamsets.pipeline.lib.io.fileref;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.impl.Utils;
import com.streamsets.pipeline.lib.generator.StreamCloseEventHandler;
import java.util.Map;

public class FileRefStreamCloseEventHandler implements StreamCloseEventHandler<Map> {
   private final Record eventRecord;

   public FileRefStreamCloseEventHandler(Record eventRecord) {
      this.eventRecord = eventRecord;
   }

   public void handleCloseEvent(Map eventInfo) {
      if (eventInfo.containsKey("checksumAlgorithm")) {
         Utils.checkState(eventInfo.containsKey("checksum"), "Calculated checksum should be present in the info");
         Map rootField = this.eventRecord.get().getValueAsMap();
         rootField.put("checksumAlgorithm", Field.create(Type.STRING, eventInfo.get("checksumAlgorithm")));
         rootField.put("checksum", Field.create(Type.STRING, eventInfo.get("checksum")));
      }

   }
}
