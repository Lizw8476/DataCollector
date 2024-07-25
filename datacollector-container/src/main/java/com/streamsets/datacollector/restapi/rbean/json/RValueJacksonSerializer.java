package com.streamsets.datacollector.restapi.rbean.json;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.core.JsonStreamContext;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.google.common.collect.ImmutableList;
import com.streamsets.datacollector.restapi.rbean.lang.RString;
import com.streamsets.datacollector.restapi.rbean.lang.RValue;
import java.io.IOException;
import java.util.List;

public class RValueJacksonSerializer extends StdSerializer<RValue> {
   public static final String SCRUBBED_ELEMENT = "********";
   public static final List SCRUBBED = ImmutableList.of("********");

   public RValueJacksonSerializer() {
      super(RValue.class);
   }

   String getPropertyName(JsonStreamContext context) {
      String name;
      if (context.inObject()) {
         name = context.getCurrentName();
      } else if (context.inArray()) {
         name = context.getParent().getCurrentName() + String.format("[%d]", context.getEntryCount());
      } else {
         name = "<root>";
      }

      return name;
   }

   public void serialize(RValue value, JsonGenerator gen, SerializerProvider provider) throws IOException {
      if (!value.getMessages().isEmpty()) {
         FlatRBeanSerializerModifier.addContextData("#messages#" + this.getPropertyName(gen.getOutputContext()), value.getMessages());
      }

      if (value instanceof RString) {
         RString rString = (RString)value;
         if (rString.getAlt() != null) {
            FlatRBeanSerializerModifier.addContextData("#alt#" + this.getPropertyName(gen.getOutputContext()), rString.getAlt());
         }
      }

      if (value.isScrubbed()) {
         gen.writeObject(SCRUBBED);
      } else {
         gen.writeObject(value.getValue());
      }

   }
}
