package com.streamsets.pipeline.lib.mongodb.atlas.bson;

public enum ConversionType {
   HIERARCHICAL_BSON,
   DOT_NOTATION_BSON,
   SDC_RECORD,
   SDC_RECORD_FLAT,
   SDC_ATTRIBUTE_MAP,
   ENCODED_OFFSET,
   DECODED_OFFSET;

   // $FF: synthetic method
   private static ConversionType[] $values() {
      return new ConversionType[]{HIERARCHICAL_BSON, DOT_NOTATION_BSON, SDC_RECORD, SDC_RECORD_FLAT, SDC_ATTRIBUTE_MAP, ENCODED_OFFSET, DECODED_OFFSET};
   }
}
