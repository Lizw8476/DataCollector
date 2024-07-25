package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.streamsets.pipeline.api.impl.Utils;
import java.io.IOException;
import java.time.ZonedDateTime;

class ZonedDateTimeSerializer extends StdSerializer<ZonedDateTime> {
   public ZonedDateTimeSerializer() {
      this(null);
   }

   public ZonedDateTimeSerializer(Class<ZonedDateTime> t) {
      super(t);
   }

   public void serialize(ZonedDateTime zonedDateTime, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
      jsonGenerator.writeString(Utils.format(zonedDateTime));
   }
}
