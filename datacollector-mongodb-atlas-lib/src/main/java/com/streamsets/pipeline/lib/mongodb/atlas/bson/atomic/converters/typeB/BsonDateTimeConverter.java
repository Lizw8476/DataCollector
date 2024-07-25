package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.converters.typeB;

import com.streamsets.pipeline.api.Field;
import com.streamsets.pipeline.api.Field.Type;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.DateTimeHelper;
import com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic.TimestampConverter;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;
import org.bson.BsonDateTime;
import org.bson.types.ObjectId;

public class BsonDateTimeConverter extends TimestampConverter {
   public BsonDateTimeConverter(String myTypeEnum) {
      super(ObjectId.class, myTypeEnum);
      this.mapFieldToBsonConversion();
   }

   public Field toField(Object bsonObject) {
      Map attr = this.initFieldHeader();
      return Field.create(Type.DATETIME, new Date(((BsonDateTime)bsonObject).getValue()), attr);
   }

   public String toString(Object bsonObject) {
      BsonDateTime dateTime = (BsonDateTime)bsonObject;
      Date date = new Date(dateTime.getValue());
      return DateTimeHelper.toFormattedString(date);
   }

   public String encodeOffset(Object bsonObject) {
      return String.valueOf(((BsonDateTime)bsonObject).getValue());
   }

   public BsonDateTime decodeOffset(String offset) {
      return new BsonDateTime(Long.parseLong(offset));
   }

   protected void mapFieldToBsonConversion() {
      Function fromDateType = (field) -> {
         return new BsonDateTime(field.getValueAsDate().getTime());
      };
      this.registerBsonConverter(Type.DATE, fromDateType);
      this.registerBsonConverter(Type.DATETIME, fromDateType);
      this.registerBsonConverter(Type.TIME, fromDateType);
      this.registerBsonConverter(Type.ZONED_DATETIME, (field) -> {
         ZonedDateTime zonedDateTime = field.getValueAsZonedDateTime().withZoneSameInstant(ZoneOffset.UTC);
         Date date = DateTimeHelper.toDate(field.getValueAsZonedDateTime());
         return new BsonDateTime(date.getTime());
      });
      this.registerBsonConverter(Type.STRING, (field) -> {
         BsonDateTime timeStamp = null;
         Date date = DateTimeHelper.toDate(field.getValueAsString());
         if (date != null) {
            timeStamp = new BsonDateTime(date.getTime());
         }

         return timeStamp;
      });
   }

   public String dateToString(Object bsonObject) {
      Date date = new Date(((BsonDateTime)bsonObject).getValue());
      return DateTimeHelper.toFormattedString(date);
   }

   public String ordinalToString(Object bsonObject) {
      return null;
   }
}
