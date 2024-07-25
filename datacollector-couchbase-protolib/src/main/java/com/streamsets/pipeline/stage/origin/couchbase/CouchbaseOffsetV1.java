package com.streamsets.pipeline.stage.origin.couchbase;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@OffsetMetadata(
   version = "1",
   handler = CouchbaseOffsetHandlerV1.class
)
public class CouchbaseOffsetV1 extends Offset {
   @JsonIncluded
   private List offset;

   public boolean isEmpty() {
      return this.offset == null || this.offset.isEmpty();
   }

   public CouchbaseOffsetV1 setOffset(List offset) {
      this.offset = offset;
      return this;
   }

   public List getOffset() {
      return this.offset;
   }

   public void fromOffset(CouchbaseOffset offset) {
      if (offset.getOffset() == null) {
         this.setOffset(new ArrayList());
      } else {
         offset.getOffset().forEach((o) -> {
            o.fromOffset(o);
         });
         this.setOffset(offset.getOffset());
      }

   }

   public void fromMap(Map offsets) {
      this.offset = new ArrayList();
      this.offset.addAll(offsets.values());
   }

   public CouchbaseSimpleOffset get(CouchbaseLocationSelect location) {
      List offsetList = (List)this.offset.stream().filter((o) -> {
         return o.getLocation().equalsLocation(location);
      }).collect(Collectors.toList());
      return offsetList.isEmpty() ? null : (CouchbaseSimpleOffset)offsetList.get(0);
   }
}
