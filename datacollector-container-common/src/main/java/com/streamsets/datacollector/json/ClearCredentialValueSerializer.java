package com.streamsets.datacollector.json;

import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.SerializerProvider;
import com.fasterxml.jackson.databind.ser.std.StdSerializer;
import com.streamsets.datacollector.credential.ClearCredentialValue;
import java.io.IOException;

class ClearCredentialValueSerializer extends StdSerializer<ClearCredentialValue> {
   public ClearCredentialValueSerializer() {
      this(null);
   }

   public ClearCredentialValueSerializer(Class<ClearCredentialValue> t) {
      super(t);
   }

   public void serialize(ClearCredentialValue clearCredentialValue, JsonGenerator jsonGenerator, SerializerProvider serializerProvider) throws IOException {
      jsonGenerator.writeString(clearCredentialValue.get());
   }
}
