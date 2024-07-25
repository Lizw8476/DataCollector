package com.streamsets.pipeline.lib.dirspooler.client.offset;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.lib.dirspooler.client.ObjectOrdering;
import com.streamsets.pipeline.lib.dirspooler.client.SpoolerClientObject;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import java.util.HashMap;
import java.util.Map;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;
import org.jetbrains.annotations.NotNull;

@OffsetMetadata(
   version = "1",
   handler = SpoolerOffsetHandlerV1.class
)
public class SpoolerOffsetV1 extends Offset implements Comparable<SpoolerOffsetV1> {
   @JsonIncluded
   private boolean processed = false;
   @JsonIncluded
   private boolean postProcessed = false;
   @JsonIncluded
   private String parserOffset = "0";
   @JsonIncluded
   private ObjectOrdering ordering;
   @JsonIncluded
   private String key;
   @JsonIncluded
   private String eTag;
   @JsonIncluded
   private long lastModifiedTimestamp;
   @JsonIncluded
   private Map metadata = new HashMap();

   public boolean isValid() {
      return this.getKey() != null && !this.getKey().equals("");
   }

   public boolean isEmpty() {
      return this.key == null && this.eTag == null && this.lastModifiedTimestamp == 0L;
   }

   public void fromOffset(SpoolerOffsetV1 offset) {
      this.setProcessed(offset.isProcessed()).setPostProcessed(offset.isPostProcessed()).setParserOffset(offset.getParserOffset()).setOrdering(offset.getOrdering()).setKey(offset.getKey()).setETag(offset.getETag()).setLastModifiedTimestamp(offset.getLastModifiedTimestamp()).setMetadata(offset.getMetadata());
   }

   public void fromObject(SpoolerClientObject object, ObjectOrdering ordering) {
      this.setOrdering(ordering).setKey(object.getKey()).setETag(object.getETag()).setLastModifiedTimestamp(object.getLastModified().getTime()).setMetadata(object.getCustomMetadata());
   }

   public SpoolerOffsetV1 setProcessed(boolean processed) {
      this.processed = processed;
      return this;
   }

   public SpoolerOffsetV1 setPostProcessed(boolean postProcessed) {
      this.postProcessed = postProcessed;
      return this;
   }

   public SpoolerOffsetV1 setParserOffset(String offset) {
      this.parserOffset = offset;
      return this;
   }

   public SpoolerOffsetV1 setOrdering(ObjectOrdering ordering) {
      this.ordering = ordering;
      return this;
   }

   public SpoolerOffsetV1 setKey(String key) {
      this.key = key;
      return this;
   }

   public SpoolerOffsetV1 setETag(String eTag) {
      this.eTag = eTag;
      return this;
   }

   public SpoolerOffsetV1 setLastModifiedTimestamp(long lastModifiedTimestamp) {
      this.lastModifiedTimestamp = lastModifiedTimestamp;
      return this;
   }

   public SpoolerOffsetV1 setMetadata(Map metadata) {
      this.metadata = metadata;
      return this;
   }

   public SpoolerOffsetV1 addMetadata(Map metadata) {
      this.metadata.putAll(metadata);
      return this;
   }

   public SpoolerOffsetV1 addMetadata(String key, Object value) {
      this.metadata.put(key, value);
      return this;
   }

   public boolean isProcessed() {
      return this.processed;
   }

   public boolean isPostProcessed() {
      return this.postProcessed;
   }

   public String getParserOffset() {
      return this.parserOffset;
   }

   public ObjectOrdering getOrdering() {
      return this.ordering;
   }

   public String getKey() {
      return this.key;
   }

   public String getETag() {
      return this.eTag;
   }

   public long getLastModifiedTimestamp() {
      return this.lastModifiedTimestamp;
   }

   public Map getMetadata() {
      return this.metadata;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("processed", this.processed).append("postProcessed", this.postProcessed).append("parserOffset", this.parserOffset).append("ordering", this.ordering).append("key", this.key).append("eTag", this.eTag).append("lastModifiedTimestamp", this.lastModifiedTimestamp).append("metadata", this.metadata).toString();
   }

   public boolean isAfter(@NotNull SpoolerOffsetV1 offset) {
      return this.compareTo(offset) > 0;
   }

   public boolean isBefore(@NotNull SpoolerOffsetV1 offset) {
      return this.compareTo(offset) < 0;
   }

   public int compareTo(@NotNull SpoolerOffsetV1 offset) {
      int compare;
      switch (this.ordering) {
         case LEXICOGRAPHICAL:
            compare = this.compareLexicographically(offset);
            compare = compare == 0 ? this.compareTimestamp(offset) : compare;
            compare = compare == 0 ? this.compareProcessed(offset) : compare;
            return compare == 0 ? this.compareParserOffset(offset) : compare;
         case TIMESTAMP:
            compare = this.compareTimestamp(offset);
            compare = compare == 0 ? this.compareLexicographically(offset) : compare;
            compare = compare == 0 ? this.compareProcessed(offset) : compare;
            return compare == 0 ? this.compareParserOffset(offset) : compare;
         default:
            throw new IllegalArgumentException("Unknown ordering: " + this.ordering.getLabel());
      }
   }

   public int compareLexicographically(@NotNull SpoolerOffsetV1 offset) {
      int compare;
      if (this.getKey() == null && offset.getKey() == null) {
         compare = 0;
      } else if (this.getKey() == null) {
         compare = -1;
      } else if (offset.getKey() == null) {
         compare = 1;
      } else {
         compare = this.getKey().compareTo(offset.getKey());
      }

      return compare;
   }

   public int compareTimestamp(@NotNull SpoolerOffsetV1 offset) {
      return Long.compare(this.getLastModifiedTimestamp(), offset.getLastModifiedTimestamp());
   }

   public int compareParserOffset(@NotNull SpoolerOffsetV1 offset) {
      return Long.compare(Long.parseLong(this.getParserOffset()), Long.parseLong(offset.getParserOffset()));
   }

   public int compareProcessed(@NotNull SpoolerOffsetV1 offset) {
      return Boolean.compare(this.isProcessed(), offset.isProcessed());
   }

   public boolean equals(Object obj) {
      if (obj == null) {
         return false;
      } else if (obj.getClass() != this.getClass()) {
         return false;
      } else {
         SpoolerOffsetV1 offset = (SpoolerOffsetV1)obj;
         return this.isProcessed() == offset.isProcessed() && this.isPostProcessed() == offset.isPostProcessed() && this.getParserOffset().equals(offset.getParserOffset()) && this.getOrdering().equals(offset.getOrdering()) && this.getKey().equals(offset.getKey()) && this.getETag().equals(offset.getETag()) && this.getLastModifiedTimestamp() == offset.getLastModifiedTimestamp() && this.getMetadata().equals(offset.getMetadata());
      }
   }

   public int hashCode() {
      return this.toString().hashCode();
   }
}
