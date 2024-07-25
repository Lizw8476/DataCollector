package com.streamsets.pipeline.stage.destination.influxdb;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import org.influxdb.dto.Point;

public class GenericRecordConverter implements RecordConverter {
   private final GenericRecordConverterConfigBean conf;

   public GenericRecordConverter(GenericRecordConverterConfigBean conf) {
      this.conf = conf;
   }

   public List getPoints(Record record) throws OnRecordErrorException {
      List points = new ArrayList();
      this.verifyRequireFieldsPresent(record);
      String measurementName = record.get(this.conf.measurementField).getValueAsString();
      Iterator var4 = this.conf.valueFields.iterator();

      while(var4.hasNext()) {
         String fieldPath = (String)var4.next();
         if (record.has(fieldPath)) {
            Point.Builder point = Point.measurement(measurementName).tag(RecordConverterUtil.getTags(this.conf.tagFields, record)).field(CollectdRecordConverter.stripPathPrefix(fieldPath), record.get(fieldPath).getValue());
            if (!this.conf.timeField.isEmpty()) {
               point.time(this.getTime(record), this.conf.timeUnit);
            }

            points.add(point.build());
         }
      }

      return points;
   }

   private long getTime(Record record) throws OnRecordErrorException {
      Field timeField = record.get(this.conf.timeField);
      if (timeField.getType() != Type.DATE && timeField.getType() != Type.DATETIME && timeField.getType() != Type.TIME) {
         if (timeField.getType() != Type.LONG && timeField.getType() != Type.INTEGER) {
            throw new OnRecordErrorException(Errors.INFLUX_09, new Object[]{this.conf.timeField, timeField.getType()});
         } else {
            return timeField.getValueAsLong();
         }
      } else {
         return timeField.getValueAsDatetime().getTime();
      }
   }

   private void verifyRequireFieldsPresent(Record record) throws OnRecordErrorException {
      if (!record.has(this.conf.measurementField)) {
         throw new OnRecordErrorException(Errors.INFLUX_07, new Object[]{this.conf.measurementField});
      } else if (!this.conf.timeField.isEmpty() && !record.has(this.conf.timeField)) {
         throw new OnRecordErrorException(Errors.INFLUX_07, new Object[]{this.conf.timeField});
      }
   }
}
