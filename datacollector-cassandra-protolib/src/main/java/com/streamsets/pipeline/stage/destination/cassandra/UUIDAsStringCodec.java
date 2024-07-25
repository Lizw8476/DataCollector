package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.TypeCodec;
import com.datastax.driver.extras.codecs.MappingCodec;
import java.util.UUID;

public class UUIDAsStringCodec extends MappingCodec {
   public UUIDAsStringCodec() {
      super(TypeCodec.uuid(), String.class);
   }

   protected String deserialize(UUID uuid) {
      return uuid.toString();
   }

   protected UUID serialize(String o) {
      return UUID.fromString(o);
   }
}
