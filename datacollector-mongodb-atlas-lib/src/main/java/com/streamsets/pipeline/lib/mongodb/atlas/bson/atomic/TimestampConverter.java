package com.streamsets.pipeline.lib.mongodb.atlas.bson.atomic;

import java.util.Date;
import org.bson.BsonTimestamp;
import org.bson.types.BSONTimestamp;

public abstract class TimestampConverter extends AtomicConverter implements BsonTimestampOperations {
   public TimestampConverter(Class myClass, String myTypeEnum) {
      super(myClass, myTypeEnum);
   }

   protected Date timestampToDate(Object timestamp) {
      return new Date(secondsToMillis(timestamp));
   }

   protected static long secondsToMillis(Object timestamp) {
      int seconds = 0;
      if (timestamp instanceof BSONTimestamp) {
         seconds = ((BSONTimestamp)timestamp).getTime();
      } else if (timestamp instanceof BsonTimestamp) {
         seconds = ((BsonTimestamp)timestamp).getTime();
      }

      return (long)seconds * 1000L;
   }

   protected static int millisToSeconds(Date timestamp) {
      return (int)(timestamp.getTime() / 1000L);
   }
}
