package com.streamsets.pipeline.stage.kinetica.util;

import com.gpudb.Record;
import com.gpudb.Type;
import com.streamsets.pipeline.api.Field;

public class KineticaRecordUtils {
   public static Record createKineticaRecordFromStreamsetsRecord(com.streamsets.pipeline.api.Record streamsetsRecord, Type type) {
      Record kineticaRecord = type.newInstance();

      for(int index = 0; index < type.getColumnCount(); ++index) {
         Type.Column column = type.getColumn(index);
         String columnName = column.getName();
         String streamSetsFieldName = "/" + columnName;
         Field field = streamsetsRecord.get(streamSetsFieldName);
         if (field != null) {
            Object value = field.getValue();
            kineticaRecord.put(index, value);
         }
      }

      return kineticaRecord;
   }
}
