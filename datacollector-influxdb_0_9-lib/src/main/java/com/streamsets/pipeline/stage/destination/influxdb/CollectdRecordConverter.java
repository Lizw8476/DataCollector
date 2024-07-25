package com.streamsets.pipeline.stage.destination.influxdb;

import com.google.common.annotations.VisibleForTesting;
import com.google.common.base.Joiner;
import com.google.common.collect.ImmutableSet;
import com.streamsets.pipeline.api.Record;
import com.streamsets.pipeline.api.base.OnRecordErrorException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;
import org.influxdb.dto.Point;

public class CollectdRecordConverter implements RecordConverter {
   private static final Joiner joiner = Joiner.on("_");
   private static final String FIELD_PATH_PREFIX = "/";
   private static final Set TAG_FIELDS = ImmutableSet.of("host", "plugin_instance", "instance", "type", "type_instance");
   private static final Set NON_VALUE_FIELDS = ImmutableSet.of("time", "time_hires", "plugin");
   private static final String PLUGIN = "plugin";
   private static final String TIME = "time";
   private static final String TIME_HIRES = "time_hires";
   private final GenericRecordConverterConfigBean conf;

   public CollectdRecordConverter() {
      this.conf = new GenericRecordConverterConfigBean();
   }

   public CollectdRecordConverter(GenericRecordConverterConfigBean conf) {
      this.conf = conf;
   }

   @VisibleForTesting
   static Map getTags(List tagFields, Record record) throws OnRecordErrorException {
      Map tags = new HashMap(TAG_FIELDS.size());
      Iterator var3 = TAG_FIELDS.iterator();

      while(var3.hasNext()) {
         String tag = (String)var3.next();
         putIfTag(record, tags, tag);
      }

      tags.putAll(RecordConverterUtil.getTags(tagFields, record));
      return tags;
   }

   private static void putIfTag(Record record, Map tags, String tag) {
      if (record.has("/" + tag)) {
         String tagValue = record.get("/" + tag).getValueAsString();
         if (tagValue != null && !tagValue.isEmpty()) {
            if ("plugin_instance".equals(tag)) {
               tags.put("instance", tagValue);
            } else {
               tags.put(tag, tagValue);
            }
         }
      }

   }

   @VisibleForTesting
   static String getMeasurementBaseName(Record record) throws OnRecordErrorException {
      if (!record.has("/plugin")) {
         throw new OnRecordErrorException(Errors.INFLUX_03, new Object[0]);
      } else {
         return record.get("/plugin").getValueAsString();
      }
   }

   @VisibleForTesting
   static long getTime(Record record) throws OnRecordErrorException {
      if (record.has("/time_hires")) {
         return fromCollectdHighResTime(record.get("/time_hires").getValueAsLong());
      } else if (record.has("/time")) {
         return record.get("/time").getValueAsLong();
      } else {
         throw new OnRecordErrorException(Errors.INFLUX_03, new Object[0]);
      }
   }

   private static long fromCollectdHighResTime(long value) {
      return (value >> 30) * 1000000000L + ((value & 1073741823L) << 30) / 1000000000L;
   }

   @VisibleForTesting
   static TimeUnit getTimePrecision(Record record) throws OnRecordErrorException {
      if (record.has("/time_hires")) {
         return TimeUnit.NANOSECONDS;
      } else if (record.has("/time")) {
         return TimeUnit.MILLISECONDS;
      } else {
         throw new OnRecordErrorException(Errors.INFLUX_04, new Object[0]);
      }
   }

   @VisibleForTesting
   List getValueFields(Record record) throws OnRecordErrorException {
      List fields = new ArrayList();
      Set fieldPaths = record.getEscapedFieldPaths();
      Iterator var4 = fieldPaths.iterator();

      while(var4.hasNext()) {
         String fieldPath = (String)var4.next();
         if (this.isValueField(fieldPath)) {
            fields.add(stripPathPrefix(fieldPath));
         }
      }

      if (fields.isEmpty()) {
         throw new OnRecordErrorException(Errors.INFLUX_06, new Object[0]);
      } else {
         return fields;
      }
   }

   static String stripPathPrefix(String fieldPath) {
      return fieldPath.substring(fieldPath.lastIndexOf("/") + 1);
   }

   @VisibleForTesting
   boolean isValueField(String fieldPath) {
      String fieldName = stripPathPrefix(fieldPath);
      if (!fieldPath.isEmpty() && !"/".equals(fieldPath)) {
         return !TAG_FIELDS.contains(fieldName) && !NON_VALUE_FIELDS.contains(fieldName) && !this.conf.tagFields.contains(fieldPath);
      } else {
         return false;
      }
   }

   public List getPoints(Record record) throws OnRecordErrorException {
      List points = new ArrayList();
      List fieldNames = this.getValueFields(record);
      Iterator var4 = fieldNames.iterator();

      while(var4.hasNext()) {
         String fieldName = (String)var4.next();
         points.add(Point.measurement(joiner.join(getMeasurementBaseName(record), fieldName, new Object[0])).tag(getTags(this.conf.tagFields, record)).time(getTime(record), getTimePrecision(record)).field("value", record.get("/" + fieldName).getValue()).build());
      }

      return points;
   }
}
