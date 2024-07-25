package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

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
import org.bson.BsonTimestamp;
import org.bson.types.ObjectId;

public class BsonTimestampConverter extends TimestampConverter {
   public BsonTimestampConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      attr.put(BsonAttributes.SECONDS.label, Integer.toString(((BsonTimestamp)bsonObject).getTime()));
      attr.put(BsonAttributes.ORDINAL.label, Integer.toString(((BsonTimestamp)bsonObject).getInc()));
      return Field.create(Type.DATETIME, new Date(secondsToMillis(bsonObject)), attr);
   }

   public String toString(Object bsonObject) {
      return String.join(",", this.dateToString(bsonObject), this.ordinalToString(bsonObject));
   }

   public String encodeOffset(Object bsonObject) {
      BsonTimestamp bsonTimestamp = (BsonTimestamp)bsonObject;
      return String.join(",", Integer.toString(bsonTimestamp.getTime()), Integer.toString(bsonTimestamp.getInc()));
   }

   public Object decodeOffset(String offset) {
      String[] timestamp = offset.contains(",") ? offset.split(",") : new String[]{offset, "0"};

      BsonTimestamp bsonTimestamp;
      try {
         Date date = DateTimeHelper.toDate(timestamp[0]);
         bsonTimestamp = new BsonTimestamp(millisToSeconds(date), Integer.parseInt(timestamp[1]));
      } catch (IllegalArgumentException var5) {
         bsonTimestamp = new BsonTimestamp(Integer.parseInt(timestamp[0]), Integer.parseInt(timestamp[1]));
      }

      return bsonTimestamp;
   }

   protected void mapFieldToBsonConversion() {
      Function fromDateType = (field) -> {
         return new BsonTimestamp((int)(field.getValueAsDate().getTime() / 1000L), this.headerGetOrdinal(field));
      };
      this.registerBsonConverter(Type.DATE, fromDateType);
      this.registerBsonConverter(Type.DATETIME, fromDateType);
      this.registerBsonConverter(Type.TIME, fromDateType);
      this.registerBsonConverter(Type.ZONED_DATETIME, (field) -> {
         ZonedDateTime zonedDateTime = field.getValueAsZonedDateTime().withZoneSameInstant(ZoneOffset.UTC);
         Date date = DateTimeHelper.toDate(field.getValueAsZonedDateTime());
         return new BsonTimestamp(millisToSeconds(date), this.headerGetOrdinal(field));
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         BsonTimestamp timeStamp = null;
         Date date = DateTimeHelper.toDate(field.getValueAsString());
         if (date != null) {
            String ordinalAttr = field.getAttribute(BsonAttributes.ORDINAL.label);
            int ordinal = ordinalAttr == null ? 0 : Integer.parseInt(ordinalAttr);
            timeStamp = new BsonTimestamp(millisToSeconds(date), ordinal);
         }

         return timeStamp;
      });
   }

   public String dateToString(Object bsonObject) {
      BsonTimestamp timestamp = (BsonTimestamp)bsonObject;
      int seconds = timestamp.getTime();
      Date date = new Date((long)seconds * 1000L);
      return DateTimeHelper.toFormattedString(date);
   }

   public String ordinalToString(Object bsonObject) {
      BsonTimestamp timestamp = (BsonTimestamp)bsonObject;
      return String.valueOf(timestamp.getInc());
   }
}
