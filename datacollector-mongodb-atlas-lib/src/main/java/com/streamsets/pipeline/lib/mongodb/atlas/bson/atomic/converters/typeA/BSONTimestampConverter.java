package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeA;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.BsonAttributes;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.DateTimeHelper;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.TimestampConverter;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;
import org.bson.types.BSONTimestamp;
import org.bson.types.ObjectId;

public class BSONTimestampConverter extends TimestampConverter {
   public BSONTimestampConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      BSONTimestamp timestamp = (BSONTimestamp)bsonObject;
      attr.put(BsonAttributes.SECONDS.label, Integer.toString(timestamp.getTime()));
      attr.put(BsonAttributes.ORDINAL.label, Integer.toString(timestamp.getInc()));
      return Field.create(Type.DATETIME, this.timestampToDate(timestamp), attr);
   }

   public String toString(Object bsonObject) {
      return String.join(",", this.dateToString(bsonObject), this.ordinalToString(bsonObject));
   }

   public String encodeOffset(Object bsonObject) {
      BSONTimestamp bsonTimestamp = (BSONTimestamp)bsonObject;
      return String.join(",", Integer.toString(bsonTimestamp.getTime()), Integer.toString(bsonTimestamp.getInc()));
   }

   public Object decodeOffset(String offset) {
      String[] timestamp = offset.contains(",") ? offset.split(",") : new String[]{offset, "0"};
      BSONTimestamp bsonTimestamp = null;

      try {
         bsonTimestamp = new BSONTimestamp(millisToSeconds(DateTimeHelper.toDate(timestamp[0])), Integer.parseInt(timestamp[1]));
      } catch (IllegalArgumentException var5) {
         bsonTimestamp = new BSONTimestamp(Integer.parseInt(timestamp[0]), Integer.parseInt(timestamp[1]));
      }

      return bsonTimestamp;
   }

   protected void mapFieldToBsonConversion() {
      Function fromDateType = (field) -> {
         int seconds = millisToSeconds(field.getValueAsDate());
         int ordinal = this.headerGetOrdinal(field);
         return new BSONTimestamp(seconds, ordinal);
      };
      this.registerBsonConverter(Type.DATE, fromDateType);
      this.registerBsonConverter(Type.DATETIME, fromDateType);
      this.registerBsonConverter(Type.TIME, fromDateType);
      this.registerBsonConverter(Type.ZONED_DATETIME, (field) -> {
         ZonedDateTime zonedDateTime = field.getValueAsZonedDateTime().withZoneSameInstant(ZoneOffset.UTC);
         Date date = DateTimeHelper.toDate(field.getValueAsZonedDateTime());
         return new BSONTimestamp(millisToSeconds(date), this.headerGetOrdinal(field));
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         BSONTimestamp timeStamp = null;
         Date date = DateTimeHelper.toDate(field.getValueAsString());
         if (date != null) {
            String ordinalAttr = field.getAttribute(BsonAttributes.ORDINAL.label);
            int ordinal = ordinalAttr == null ? 0 : Integer.parseInt(ordinalAttr);
            timeStamp = new BSONTimestamp(millisToSeconds(date), ordinal);
         }

         return timeStamp;
      });
   }

   public String dateToString(Object bsonObject) {
      BSONTimestamp timestamp = (BSONTimestamp)bsonObject;
      int seconds = timestamp.getTime();
      Date date = new Date((long)seconds * 1000L);
      return DateTimeHelper.toFormattedString(date);
   }

   public String ordinalToString(Object bsonObject) {
      BSONTimestamp timestamp = (BSONTimestamp)bsonObject;
      return String.valueOf(timestamp.getInc());
   }
}
