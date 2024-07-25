package com.streamsets.pipeline.stage.destination.cassandra;

import com.datastax.driver.core.LocalDate;
import com.datastax.driver.core.TypeCodec;
import com.datastax.driver.extras.codecs.MappingCodec;
import java.util.Date;

public class LocalDateAsDateCodec extends MappingCodec {
   public LocalDateAsDateCodec() {
      super(TypeCodec.date(), Date.class);
   }

   protected Date deserialize(LocalDate localDate) {
      return new Date(localDate.getMillisSinceEpoch());
   }

   protected LocalDate serialize(Date d) {
      return LocalDate.fromMillisSinceEpoch(d.getTime());
   }
}
