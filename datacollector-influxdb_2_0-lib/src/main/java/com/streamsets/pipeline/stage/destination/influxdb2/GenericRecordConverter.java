package com.streamsets.pipeline.stage.destination.influxdb2;

import com.influxdb.client.domain.WritePrecision;
import com.influxdb.client.write.Point;
import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class GenericRecordConverter implements RecordConverter {
   private final GenericRecordConverterConfigBean conf;

   public GenericRecordConverter(GenericRecordConverterConfigBean conf) {
      this.conf = conf;
   }

   static Instant getTimeAdInstant(Record record, String timeFieldName) throws OnRecordErrorException {
      Field timeField = record.get(timeFieldName);
      if (timeField.getType() != Type.DATE && timeField.getType() != Type.DATETIME && timeField.getType() != Type.TIME) {
         if (timeField.getType() == Type.LONG) {
            return Instant.ofEpochMilli(timeField.getValueAsLong());
         } else {
            throw new OnRecordErrorException(Errors.INFLUX_06, new Object[]{timeFieldName, timeField.getType()});
         }
      } else {
         return timeField.getValueAsDatetime().toInstant();
      }
   }

   public List getPoints(Record record) throws OnRecordErrorException {
      List points = new ArrayList();
      this.verifyRequireFieldsPresent(record);
      String measurementName = record.get(this.conf.measurementField).getValueAsString();
      Iterator var4 = this.conf.valueFields.iterator();

      while(var4.hasNext()) {
         String fieldPath = (String)var4.next();
         if (record.has(fieldPath)) {
            Point point = Point.measurement(measurementName).addTags(RecordConverterUtil.getTags(this.conf.tagFields, record)).addField(RecordConverterUtil.stripPathPrefix(fieldPath), record.get(fieldPath).getValue().toString());
            if (!this.conf.timeField.isEmpty()) {
               point.time(getTimeAdInstant(record, this.conf.timeField), this.conf.writePrecision);
            } else {
               point.time(Instant.now(), WritePrecision.NS);
            }

            points.add(point);
         }
      }

      return points;
   }

   private void verifyRequireFieldsPresent(Record record) throws OnRecordErrorException {
      if (!record.has(this.conf.measurementField)) {
         throw new OnRecordErrorException(Errors.INFLUX_04, new Object[]{this.conf.measurementField});
      } else if (!this.conf.timeField.isEmpty() && !record.has(this.conf.timeField)) {
         throw new OnRecordErrorException(Errors.INFLUX_04, new Object[]{this.conf.timeField});
      }
   }
}
