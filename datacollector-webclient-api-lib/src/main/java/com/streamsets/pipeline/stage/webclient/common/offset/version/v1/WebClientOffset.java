package com.streamsets.pipeline.stage.webclient.common.offset.version.v1;

import com.streamsets.pipeline.api.ext.json.JsonIncluded;
import com.streamsets.pipeline.lib.offset.Offset;
import com.streamsets.pipeline.lib.offset.OffsetMetadata;
import com.streamsets.pipeline.stage.webclient.common.offset.domain.OffsetPosition;
import org.apache.commons.lang3.builder.ToStringBuilder;
import org.apache.commons.lang3.builder.ToStringStyle;

@OffsetMetadata(
   version = "1",
   handler = WebClientOffsetHandler.class
)
public class WebClientOffset extends Offset {
   @JsonIncluded
   private OffsetPosition position;
   @JsonIncluded
   private long value;

   public void from(WebClientOffset offset) {
      this.position = offset.getPosition();
      this.value = offset.value;
   }

   public boolean isEmpty() {
      return false;
   }

   public OffsetPosition getPosition() {
      return this.position;
   }

   public long getValue() {
      return this.value;
   }

   public void setPosition(OffsetPosition position) {
      this.position = position;
   }

   public void setValue(long value) {
      this.value = value;
   }

   public long incValue(long delta) {
      this.value += delta;
      return this.value;
   }

   public String toString() {
      return (new ToStringBuilder(this, ToStringStyle.JSON_STYLE)).append("position", this.position).append("value", this.value).toString();
   }
}
