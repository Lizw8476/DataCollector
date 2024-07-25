package com.streamsets.pipeline.lib.salesforce.bulkapiv2.offset;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;

@OffsetMetadata(
   version = "1",
   handler = Bulk2SourceOffsetHandlerVersion1.class
)
public class Bulk2SourceOffsetVersion1 extends Offset {
   @JsonIncluded
   private String offset;

   public boolean isEmpty() {
      return this.offset == null;
   }

   public String getOffset() {
      return this.offset;
   }

   public Bulk2SourceOffsetVersion1 setOffset(String offset) {
      this.offset = offset;
      return this;
   }

   public String toString() {
      return super.toString() + "offset" + '=' + '\'' + this.offset + '\'';
   }
}
